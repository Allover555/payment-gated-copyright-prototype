package com.copyright.service;

import com.copyright.config.FiscoConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * 链上事件与日志查询服务
 * 通过 WeBASE-Front API 查询交易回执和事件日志
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChainEventService {

    private final FiscoConfig fiscoConfig;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Data
    public static class ChainLog {
        private String txHash;
        private Long blockNumber;
        private String blockTimestamp;
        private String contractAddress;
        private String eventName;
        private Map<String, Object> eventData;
    }

    /**
     * 查询交易回执详情
     */
    public Map<String, Object> getTransactionReceipt(String txHash) {
        try {
            String url = web3BaseUrl() + "/transactionReceipt/" + txHash;
            ResponseEntity<String> resp = restTemplate.getForEntity(url, String.class);
            return objectMapper.readValue(resp.getBody(), Map.class);
        } catch (Exception e) {
            log.error("查询交易回执失败: txHash={}, error={}", txHash, e.getMessage());
            return null;
        }
    }

    /**
     * 查询交易信息
     */
    public Map<String, Object> getTransactionInfo(String txHash) {
        try {
            String url = web3BaseUrl() + "/transaction/" + txHash;
            ResponseEntity<String> resp = restTemplate.getForEntity(url, String.class);
            return objectMapper.readValue(resp.getBody(), Map.class);
        } catch (Exception e) {
            log.error("查询交易信息失败: txHash={}, error={}", txHash, e.getMessage());
            return null;
        }
    }

    /**
     * 查询区块信息
     */
    public Map<String, Object> getBlockInfo(Long blockNumber) {
        try {
            String url = web3BaseUrl() + "/blockByNumber/" + blockNumber;
            ResponseEntity<String> resp = restTemplate.getForEntity(url, String.class);
            return objectMapper.readValue(resp.getBody(), Map.class);
        } catch (Exception e) {
            log.error("查询区块信息失败: blockNumber={}, error={}", blockNumber, e.getMessage());
            return null;
        }
    }

    /**
     * 获取当前区块高度
     */
    public Long getBlockNumber() {
        try {
            String url = web3BaseUrl() + "/blockNumber";
            ResponseEntity<String> resp = restTemplate.getForEntity(url, String.class);
            return parseLongValue(resp.getBody());
        } catch (Exception e) {
            log.error("获取区块高度失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 获取节点列表
     */
    public List<Map<String, Object>> getNodeList() {
        try {
            String url = web3BaseUrl() + "/peers";
            ResponseEntity<String> resp = restTemplate.getForEntity(url, String.class);
            return objectMapper.readValue(resp.getBody(), List.class);
        } catch (Exception e) {
            log.error("获取节点列表失败: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * 获取群组链基础统计信息
     */
    public Map<String, Object> getChainOverview() {
        Map<String, Object> overview = new LinkedHashMap<>();
        try {
            // 区块高度
            Long blockNumber = getBlockNumber();
            overview.put("blockNumber", blockNumber);

            // 节点数
            List<Map<String, Object>> nodes = getNodeList();
            overview.put("nodeCount", nodes.size());
            overview.put("nodes", nodes);

            // 最近区块
            if (blockNumber != null && blockNumber > 0) {
                Map<String, Object> latestBlock = getBlockInfo(blockNumber);
                if (latestBlock != null) {
                    overview.put("latestBlockHash", latestBlock.get("hash"));
                    overview.put("latestBlockTxCount",
                            latestBlock.get("transactions") != null
                                    ? ((List) latestBlock.get("transactions")).size() : 0);
                }
            }

            overview.put("groupId", fiscoConfig.getGroupId());
        } catch (Exception e) {
            log.error("获取链概览失败: {}", e.getMessage());
            overview.put("error", e.getMessage());
        }
        return overview;
    }

    /**
     * 查询最近N笔交易
     */
    public List<Map<String, Object>> getRecentTransactions(int count) {
        List<Map<String, Object>> txList = new ArrayList<>();
        try {
            Long blockNumber = getBlockNumber();
            if (blockNumber == null) return txList;

            int collected = 0;
            for (long bn = blockNumber; bn >= 0 && collected < count; bn--) {
                Map<String, Object> block = getBlockInfo(bn);
                if (block == null) continue;

                List<?> txs = (List<?>) block.get("transactions");
                if (txs == null || txs.isEmpty()) continue;

                for (Object tx : txs) {
                    if (collected >= count) break;
                    Map<String, Object> summary = new LinkedHashMap<>();
                    if (tx instanceof Map) {
                        summary.put("txHash", ((Map<?, ?>) tx).get("hash"));
                        summary.put("from", ((Map<?, ?>) tx).get("from"));
                        summary.put("to", ((Map<?, ?>) tx).get("to"));
                    } else {
                        summary.put("txHash", tx);
                    }
                    summary.put("blockNumber", bn);
                    txList.add(summary);
                    collected++;
                }
            }
        } catch (Exception e) {
            log.error("查询最近交易失败: {}", e.getMessage());
        }
        return txList;
    }

    private String web3BaseUrl() {
        return fiscoConfig.getWebaseFrontUrl() + "/" + fiscoConfig.getGroupId() + "/web3";
    }

    private Long parseLongValue(String raw) {
        if (raw == null) return null;
        String value = raw.trim().replace("\"", "");
        if (value.startsWith("0x") || value.startsWith("0X")) {
            return Long.parseLong(value.substring(2), 16);
        }
        return Long.parseLong(value);
    }
}
