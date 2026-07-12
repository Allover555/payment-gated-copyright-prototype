<#
.SYNOPSIS
    Measures read-only CopyrightRegistry.getCount query throughput through WeBASE-Front.

.NOTES
    This script measures HTTP query throughput, not consensus write TPS.
#>
param(
    [Parameter(Mandatory = $true)][string]$WebaseUrl,
    [Parameter(Mandatory = $true)][string]$RegistryAddress,
    [Parameter(Mandatory = $true)][string]$WeBaseUserAddress,
    [int]$GroupId = 1,
    [int]$Rounds = 30,
    [int]$Concurrency = 5,
    [int]$WarmupRounds = 3,
    [int]$TimeoutSec = 30
)

$ErrorActionPreference = "Stop"
$requestBody = @{
    groupId = $GroupId
    user = $WeBaseUserAddress
    contractName = "CopyrightRegistry"
    contractAddress = $RegistryAddress
    funcName = "getCount"
    contractAbi = @(
        @{
            name = "getCount"
            type = "function"
            constant = $true
            inputs = @()
            outputs = @(@{ name = ""; type = "uint256" })
        }
    )
    funcParam = @()
} | ConvertTo-Json -Depth 5

for ($i = 0; $i -lt $WarmupRounds; $i++) {
    Invoke-RestMethod -Uri "$WebaseUrl/trans/handle" -Method POST `
        -ContentType "application/json" -Body $requestBody -TimeoutSec $TimeoutSec | Out-Null
}

$samples = @()
$wallClock = [System.Diagnostics.Stopwatch]::StartNew()
for ($offset = 0; $offset -lt $Rounds; $offset += $Concurrency) {
    $batchSize = [Math]::Min($Concurrency, $Rounds - $offset)
    $jobs = 1..$batchSize | ForEach-Object {
        Start-Job -ScriptBlock {
            param($Url, $Body, $Timeout)
            $timer = [System.Diagnostics.Stopwatch]::StartNew()
            try {
                Invoke-RestMethod -Uri "$Url/trans/handle" -Method POST `
                    -ContentType "application/json" -Body $Body -TimeoutSec $Timeout | Out-Null
                [pscustomobject]@{ Success = $true; Milliseconds = $timer.ElapsedMilliseconds }
            } catch {
                [pscustomobject]@{ Success = $false; Milliseconds = $timer.ElapsedMilliseconds }
            }
        } -ArgumentList $WebaseUrl, $requestBody, $TimeoutSec
    }
    $samples += $jobs | Wait-Job | Receive-Job
    $jobs | Remove-Job -Force
}
$wallClock.Stop()

$ordered = @($samples.Milliseconds | Sort-Object)
$success = @($samples | Where-Object Success).Count
$p95Index = [Math]::Min($ordered.Count - 1, [Math]::Ceiling($ordered.Count * 0.95) - 1)
[pscustomobject]@{
    method = "CopyrightRegistry.getCount"
    transport = "WeBASE-Front HTTP"
    concurrency = $Concurrency
    total_requests = $samples.Count
    successful_requests = $success
    failed_requests = $samples.Count - $success
    total_time_ms = $wallClock.ElapsedMilliseconds
    qps = [Math]::Round($samples.Count / ($wallClock.ElapsedMilliseconds / 1000), 2)
    mean_ms = [Math]::Round(($samples.Milliseconds | Measure-Object -Average).Average, 1)
    p95_ms = $ordered[$p95Index]
}

