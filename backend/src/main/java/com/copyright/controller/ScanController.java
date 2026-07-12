package com.copyright.controller;

import com.copyright.common.R;
import com.copyright.service.InfringementScanService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Api(tags = "侵权扫描")
@RestController
@RequestMapping("/api/scan")
@RequiredArgsConstructor
public class ScanController {

    private final InfringementScanService scanService;

    @ApiOperation("手动触发全局扫描")
    @PostMapping("/all")
    public R<List<InfringementScanService.ScanResult>> scanAll() {
        List<InfringementScanService.ScanResult> results = scanService.manualScan();
        return R.ok(results);
    }

    @ApiOperation("扫描指定URL")
    @PostMapping("/url")
    public R<List<InfringementScanService.ScanResult>> scanUrl(@RequestParam String targetUrl) {
        List<InfringementScanService.ScanResult> results = scanService.scanUrl(targetUrl);
        return R.ok(results);
    }
}
