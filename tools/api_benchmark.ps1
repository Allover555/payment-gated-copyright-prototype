<#
.SYNOPSIS
    Benchmarks selected HTTP endpoints at configurable concurrency levels.

.NOTES
    Run only against a disposable local test deployment. Credentials are
    accepted as parameters or environment variables and are never embedded.
#>
param(
    $Levels = @(1, 5, 20),
    [int]$RoundsPerLevel = 30,
    [string]$BaseUrl = "http://127.0.0.1:8088",
    [string]$AdminUser = $env:JISA_TEST_ADMIN_USER,
    [string]$AdminPassword = $env:JISA_TEST_ADMIN_PASSWORD,
    [string]$CreatorUser = $env:JISA_TEST_CREATOR_USER,
    [string]$CreatorPassword = $env:JISA_TEST_CREATOR_PASSWORD
)

$ErrorActionPreference = "Stop"

if ($Levels -is [string]) {
    $Levels = $Levels -split ',' | ForEach-Object { [int]$_.Trim() }
}
if ([string]::IsNullOrWhiteSpace($AdminUser) -or
    [string]::IsNullOrWhiteSpace($AdminPassword) -or
    [string]::IsNullOrWhiteSpace($CreatorUser) -or
    [string]::IsNullOrWhiteSpace($CreatorPassword)) {
    throw "Provide disposable test credentials through parameters or JISA_TEST_* environment variables."
}

function Get-Token([string]$Username, [string]$Password) {
    $body = @{ username = $Username; password = $Password } | ConvertTo-Json
    $response = Invoke-RestMethod -Uri "$BaseUrl/api/auth/login" -Method POST `
        -ContentType "application/json" -Body $body
    return $response.data.token
}

$adminToken = Get-Token $AdminUser $AdminPassword
$creatorToken = Get-Token $CreatorUser $CreatorPassword

$endpoints = @(
    @{ Name = "login"; Method = "POST"; Path = "/api/auth/login"; Body = @{ username = $AdminUser; password = $AdminPassword }; Token = $null },
    @{ Name = "public_work_list"; Method = "GET"; Path = "/api/work/public?page=1&size=12"; Body = $null; Token = $null },
    @{ Name = "my_work_list"; Method = "GET"; Path = "/api/work/my?page=1&size=10"; Body = $null; Token = $creatorToken },
    @{ Name = "dashboard_statistics"; Method = "GET"; Path = "/api/dashboard/stats"; Body = $null; Token = $creatorToken },
    @{ Name = "administrator_user_list"; Method = "GET"; Path = "/api/admin/users?page=1&size=10"; Body = $null; Token = $adminToken }
)

foreach ($endpoint in $endpoints) {
    foreach ($concurrency in $Levels) {
        $samples = @()
        $wallClock = [System.Diagnostics.Stopwatch]::StartNew()
        for ($offset = 0; $offset -lt $RoundsPerLevel; $offset += $concurrency) {
            $batchSize = [Math]::Min($concurrency, $RoundsPerLevel - $offset)
            $jobs = 1..$batchSize | ForEach-Object {
                Start-Job -ScriptBlock {
                    param($Base, $Endpoint)
                    $timer = [System.Diagnostics.Stopwatch]::StartNew()
                    try {
                        $headers = @{}
                        if ($Endpoint.Token) { $headers.Authorization = "Bearer $($Endpoint.Token)" }
                        $arguments = @{
                            Uri = "$Base$($Endpoint.Path)"
                            Method = $Endpoint.Method
                            Headers = $headers
                            TimeoutSec = 30
                        }
                        if ($Endpoint.Body) {
                            $arguments.ContentType = "application/json"
                            $arguments.Body = $Endpoint.Body | ConvertTo-Json
                        }
                        Invoke-RestMethod @arguments | Out-Null
                        [pscustomobject]@{ Success = $true; Milliseconds = $timer.ElapsedMilliseconds }
                    } catch {
                        [pscustomobject]@{ Success = $false; Milliseconds = $timer.ElapsedMilliseconds }
                    }
                } -ArgumentList $BaseUrl, $endpoint
            }
            $samples += $jobs | Wait-Job | Receive-Job
            $jobs | Remove-Job -Force
        }
        $wallClock.Stop()
        $ordered = @($samples.Milliseconds | Sort-Object)
        $success = @($samples | Where-Object Success).Count
        $p95Index = [Math]::Min($ordered.Count - 1, [Math]::Ceiling($ordered.Count * 0.95) - 1)
        [pscustomobject]@{
            endpoint = $endpoint.Name
            concurrency = $concurrency
            total_requests = $samples.Count
            successful_requests = $success
            failed_requests = $samples.Count - $success
            total_time_ms = $wallClock.ElapsedMilliseconds
            qps = [Math]::Round($samples.Count / ($wallClock.ElapsedMilliseconds / 1000), 2)
            mean_ms = [Math]::Round(($samples.Milliseconds | Measure-Object -Average).Average, 1)
            p95_ms = $ordered[$p95Index]
        }
    }
}

