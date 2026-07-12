package com.copyright.controller;

import com.copyright.common.R;
import com.copyright.service.BlockchainService;
import com.copyright.service.ChainEventService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Api(tags = "链上查询")
@RestController
@RequestMapping("/api/chain")
@RequiredArgsConstructor
public class ChainController {

    private final ChainEventService chainEventService;
    private final BlockchainService blockchainService;

    @ApiOperation("链概览（区块高度、节点数等）")
    @GetMapping("/overview")
    public R<Map<String, Object>> getOverview() {
        Map<String, Object> overview = chainEventService.getChainOverview();
        overview.put("mode", blockchainService.getCurrentMode());
        return R.ok(overview);
    }

    @ApiOperation("查询交易回执")
    @GetMapping("/tx/{txHash}")
    public R<Map<String, Object>> getTransactionReceipt(@PathVariable String txHash) {
        Map<String, Object> receipt = chainEventService.getTransactionReceipt(txHash);
        if (receipt == null) return R.fail("交易回执不存在");
        return R.ok(receipt);
    }

    @ApiOperation("查询交易详情")
    @GetMapping("/tx/{txHash}/info")
    public R<Map<String, Object>> getTransactionInfo(@PathVariable String txHash) {
        Map<String, Object> info = chainEventService.getTransactionInfo(txHash);
        if (info == null) return R.fail("交易信息不存在");
        return R.ok(info);
    }

    @ApiOperation("查询区块信息")
    @GetMapping("/block/{blockNumber}")
    public R<Map<String, Object>> getBlockInfo(@PathVariable Long blockNumber) {
        Map<String, Object> block = chainEventService.getBlockInfo(blockNumber);
        if (block == null) return R.fail("区块不存在");
        return R.ok(block);
    }

    @ApiOperation("获取当前区块高度")
    @GetMapping("/block-number")
    public R<Long> getBlockNumber() {
        Long bn = chainEventService.getBlockNumber();
        return R.ok(bn);
    }

    @ApiOperation("最近N笔交易")
    @GetMapping("/recent-tx")
    public R<List<Map<String, Object>>> getRecentTransactions(
            @RequestParam(defaultValue = "10") int count) {
        return R.ok(chainEventService.getRecentTransactions(Math.min(count, 50)));
    }

    @ApiOperation("节点列表")
    @GetMapping("/nodes")
    public R<List<Map<String, Object>>> getNodeList() {
        return R.ok(chainEventService.getNodeList());
    }
}
