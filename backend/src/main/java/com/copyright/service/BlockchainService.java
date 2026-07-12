package com.copyright.service;

import com.copyright.config.FiscoConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fisco.bcos.sdk.BcosSDK;
import org.fisco.bcos.sdk.client.Client;
import org.fisco.bcos.sdk.config.ConfigOption;
import org.fisco.bcos.sdk.config.model.*;
import org.fisco.bcos.sdk.crypto.keypair.CryptoKeyPair;
import org.fisco.bcos.sdk.model.TransactionReceipt;
import org.fisco.bcos.sdk.transaction.manager.AssembleTransactionProcessor;
import org.fisco.bcos.sdk.transaction.manager.TransactionProcessorFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.*;

/**
 * 区块链服务 —— 支持双模式：
 * 1. webase 模式：通过 WeBASE-Front REST API 交互（默认）
 * 2. sdk 模式：通过 FISCO-BCOS Java SDK 直连节点
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BlockchainService implements CommandLineRunner {

    private final FiscoConfig fiscoConfig;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private String signingUser;

    // SDK 直连模式相关
    private BcosSDK bcosSDK;
    private Client sdkClient;
    private AssembleTransactionProcessor txProcessor;

    @lombok.Data
    @lombok.AllArgsConstructor
    @lombok.NoArgsConstructor
    public static class ChainResult {
        private String transactionHash;
        private Long blockNumber;
    }

    @Override
    public void run(String... args) {
        try {
            if (fiscoConfig.isSdkMode()) {
                initSdkMode();
            } else {
                initWebaseMode();
            }
        } catch (Exception e) {
            log.warn("区块链服务初始化失败（链不可用时降级运行）: {}", e.getMessage());
        }
    }

    /**
     * SDK直连模式初始化
     */
    private void initSdkMode() {
        try {
            String certPath = fiscoConfig.getSdk().getCertPath();
            String[] peers = fiscoConfig.getSdk().getPeers();

            // 构建SDK配置
            ConfigProperty configProperty = new ConfigProperty();

            // 网络配置
            Map<String, Object> networkConfig = new HashMap<>();
            networkConfig.put("peers", Arrays.asList(peers));
            configProperty.setNetwork(networkConfig);

            // 密钥配置
            Map<String, Object> cryptoMaterial = new HashMap<>();
            cryptoMaterial.put("certPath", certPath);
            configProperty.setCryptoMaterial(cryptoMaterial);

            // 账户配置
            Map<String, Object> account = new HashMap<>();
            account.put("keyStoreDir", "account");
            account.put("accountAddress", "");
            account.put("accountFileFormat", "pem");
            configProperty.setAccount(account);

            ConfigOption configOption = new ConfigOption(configProperty);
            bcosSDK = new BcosSDK(configOption);
            sdkClient = bcosSDK.getClient(fiscoConfig.getGroupId());

            CryptoKeyPair keyPair = sdkClient.getCryptoSuite().createKeyPair();
            txProcessor = TransactionProcessorFactory.createAssembleTransactionProcessor(
                    sdkClient, keyPair, "", "");

            log.info("SDK直连模式初始化成功, 连接节点: {}", Arrays.toString(peers));
        } catch (Exception e) {
            log.error("SDK直连模式初始化失败，回退到WeBASE模式: {}", e.getMessage());
            initWebaseMode();
        }
    }

    /**
     * WeBASE-Front 模式初始化
     */
    private void initWebaseMode() {
        if (fiscoConfig.getUserAddress() != null && !fiscoConfig.getUserAddress().isEmpty()) {
            signingUser = fiscoConfig.getUserAddress();
            log.info("WeBASE模式初始化完成，签名地址={}", signingUser);
            return;
        }
        String url = fiscoConfig.getWebaseFrontUrl() + "/privateKey/localKeyStores";
        try {
            ResponseEntity<List> resp = restTemplate.getForEntity(url, List.class);
            if (resp.getBody() != null && !resp.getBody().isEmpty()) {
                Map<String, Object> first = (Map<String, Object>) resp.getBody().get(0);
                signingUser = (String) first.get("address");
                log.info("WeBASE模式：自动获取签名用户: {}", signingUser);
            }
        } catch (Exception e) {
            log.warn("获取签名用户失败: {}", e.getMessage());
        }
    }

    // ======================== CopyrightRegistry ========================

    /**
     * 链上注册版权
     */
    public ChainResult registerCopyright(String fileHash, String authorDid, String ipfsCid,
                                     String title, int workType) {
        return sendTransaction("CopyrightRegistry",
                fiscoConfig.getContracts().getCopyrightRegistry(),
                "register",
                buildAbi_CopyrightRegistry_register(),
                Arrays.asList(fileHash, authorDid, ipfsCid, title, workType));
    }

    /**
     * 链上查询版权是否已注册
     */
    public boolean isRegisteredOnChain(String fileHash) {
        try {
            String result = callContract("CopyrightRegistry",
                    fiscoConfig.getContracts().getCopyrightRegistry(),
                    "isRegistered",
                    buildAbi_CopyrightRegistry_isRegistered(),
                    Collections.singletonList(fileHash));
            return result != null && result.contains("true");
        } catch (Exception e) {
            log.warn("链上查询版权注册状态失败: {}", e.getMessage());
            return false;
        }
    }

    // ======================== LicenseManager ========================

    public ChainResult createLicenseOnChain(String fileHash, String licensorDid, String licenseeDid,
                                        int licenseType, long maxUses, long startDate, long endDate) {
        return sendTransaction("LicenseManager",
                fiscoConfig.getContracts().getLicenseManager(),
                "createLicense",
                buildAbi_LicenseManager_createLicense(),
                Arrays.asList(fileHash, licensorDid, licenseeDid, licenseType, maxUses, startDate, endDate));
    }

    public ChainResult approveLicenseOnChain(long licenseId) {
        return sendTransaction("LicenseManager",
                fiscoConfig.getContracts().getLicenseManager(),
                "approve",
                buildAbi_LicenseManager_approve(),
                Collections.singletonList(licenseId));
    }

    public ChainResult revokeLicenseOnChain(long licenseId) {
        return sendTransaction("LicenseManager",
                fiscoConfig.getContracts().getLicenseManager(),
                "revoke",
                buildAbi_LicenseManager_revoke(),
                Collections.singletonList(licenseId));
    }

    // ======================== TransferManager ========================

    public ChainResult createTransferOnChain(String fileHash, String sellerDid, String buyerDid, long price) {
        return sendTransaction("TransferManager",
                fiscoConfig.getContracts().getTransferManager(),
                "createTransfer",
                buildAbi_TransferManager_createTransfer(),
                Arrays.asList(fileHash, sellerDid, buyerDid, price));
    }

    public ChainResult markPaidOnChain(long transferId, String payOrderNo) {
        return sendTransaction("TransferManager",
                fiscoConfig.getContracts().getTransferManager(),
                "markPaid",
                buildAbi_TransferManager_markPaid(),
                Arrays.asList(transferId, payOrderNo));
    }

    public ChainResult confirmTransferOnChain(long transferId) {
        return sendTransaction("TransferManager",
                fiscoConfig.getContracts().getTransferManager(),
                "confirm",
                buildAbi_TransferManager_confirm(),
                Collections.singletonList(transferId));
    }

    // ======================== VersionRecord ========================

    public ChainResult addVersionOnChain(String workHash, String fileHash, String ipfsCid, String source) {
        return sendTransaction("VersionRecord",
                fiscoConfig.getContracts().getVersionRecord(),
                "addVersion",
                buildAbi_VersionRecord_addVersion(),
                Arrays.asList(workHash, fileHash, ipfsCid, source));
    }

    // ======================== 通用交易发送（双模式） ========================

    private ChainResult sendTransaction(String contractName, String contractAddress,
                                    String funcName, List<Object> abi, List<Object> funcParam) {
        if (fiscoConfig.isSdkMode() && txProcessor != null) {
            return sendTransactionBySdk(contractAddress, funcName, abi, funcParam);
        }
        return sendTransactionByWebase(contractName, contractAddress, funcName, abi, funcParam);
    }

    /**
     * SDK直连模式发送交易
     */
    private ChainResult sendTransactionBySdk(String contractAddress, String funcName,
                                              List<Object> abi, List<Object> funcParam) {
        try {
            // 转换ABI为JSON字符串
            String abiStr = objectMapper.writeValueAsString(abi);
            // 转换参数为字符串列表
            List<Object> params = new ArrayList<>();
            for (Object p : funcParam) {
                params.add(p.toString());
            }

            TransactionReceipt receipt = txProcessor.sendTransactionAndGetReceiptByContractLoader(
                    funcName, contractAddress, abiStr, params);

            ChainResult result = new ChainResult();
            if (receipt != null) {
                result.setTransactionHash(receipt.getTransactionHash());
                result.setBlockNumber(Long.parseLong(receipt.getBlockNumber().substring(2), 16));
                log.info("SDK直连交易成功: {}() txHash={}", funcName, receipt.getTransactionHash());
            }
            return result;
        } catch (Exception e) {
            log.error("SDK直连交易失败: {}() => {}", funcName, e.getMessage());
            // 回退到WeBASE模式
            log.info("尝试回退到WeBASE模式...");
            return sendTransactionByWebase(null, contractAddress, funcName, null, funcParam);
        }
    }

    /**
     * WeBASE-Front 模式发送交易
     */
    private ChainResult sendTransactionByWebase(String contractName, String contractAddress,
                                    String funcName, List<Object> abi, List<Object> funcParam) {
        if (signingUser == null || signingUser.isEmpty()) {
            log.error("WeBASE交易跳过: signingUser 为空（WeBASE-Front 初始化可能失败，请检查虚拟机是否启动）");
            return null;
        }
        try {
            String url = fiscoConfig.getWebaseFrontUrl() + "/trans/handle";
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("user", signingUser);
            body.put("contractName", contractName);
            body.put("contractAddress", contractAddress);
            body.put("funcName", funcName);
            body.put("contractAbi", abi);
            body.put("funcParam", funcParam);
            body.put("groupId", fiscoConfig.getGroupId());
            body.put("useCns", false);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

            log.debug("WeBASE请求: url={}, contractName={}, funcName={}, address={}, params={}",
                    url, contractName, funcName, contractAddress, funcParam);

            ResponseEntity<String> resp = restTemplate.postForEntity(url, entity, String.class);
            log.info("WeBASE交易成功: {}.{}() => {}", contractName, funcName, resp.getBody());

            ChainResult result = new ChainResult();
            try {
                JsonNode json = objectMapper.readTree(resp.getBody());
                if (json.has("transactionHash")) {
                    result.setTransactionHash(json.get("transactionHash").asText());
                }
                if (json.has("blockNumber")) {
                    result.setBlockNumber(json.get("blockNumber").asLong());
                }
            } catch (Exception pe) {
                log.warn("解析交易回执失败: {}", pe.getMessage());
            }
            return result;
        } catch (Exception e) {
            log.error("WeBASE交易失败: {}.{}() contractAddress={} => {}", contractName, funcName, contractAddress, e.getMessage());
            return null;
        }
    }

    private String callContract(String contractName, String contractAddress,
                                 String funcName, List<Object> abi, List<Object> funcParam) {
        String url = fiscoConfig.getWebaseFrontUrl() + "/trans/handle";
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("user", signingUser);
        body.put("contractName", contractName);
        body.put("contractAddress", contractAddress);
        body.put("funcName", funcName);
        body.put("contractAbi", abi);
        body.put("funcParam", funcParam);
        body.put("groupId", fiscoConfig.getGroupId());
        body.put("useCns", false);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        ResponseEntity<String> resp = restTemplate.postForEntity(url, entity, String.class);
        return resp.getBody();
    }

    /**
     * 获取当前运行模式
     */
    public String getCurrentMode() {
        if (fiscoConfig.isSdkMode() && txProcessor != null) return "sdk";
        return "webase";
    }

    // ======================== ABI 定义（精简版，仅包含调用的函数） ========================

    private List<Object> buildAbi_CopyrightRegistry_register() {
        Map<String, Object> func = new LinkedHashMap<>();
        func.put("name", "register");
        func.put("type", "function");
        func.put("constant", false);
        func.put("stateMutability", "nonpayable");
        func.put("inputs", Arrays.asList(
                input("_fileHash", "string"), input("_authorDid", "string"),
                input("_ipfsCid", "string"), input("_title", "string"),
                input("_workType", "uint8")));
        func.put("outputs", Collections.emptyList());
        return Collections.singletonList(func);
    }

    private List<Object> buildAbi_CopyrightRegistry_isRegistered() {
        Map<String, Object> func = new LinkedHashMap<>();
        func.put("name", "isRegistered");
        func.put("type", "function");
        func.put("constant", true);
        func.put("stateMutability", "view");
        func.put("inputs", Collections.singletonList(input("_fileHash", "string")));
        func.put("outputs", Collections.singletonList(input("", "bool")));
        return Collections.singletonList(func);
    }

    private List<Object> buildAbi_LicenseManager_createLicense() {
        Map<String, Object> func = new LinkedHashMap<>();
        func.put("name", "createLicense");
        func.put("type", "function");
        func.put("constant", false);
        func.put("stateMutability", "nonpayable");
        func.put("inputs", Arrays.asList(
                input("_fileHash", "string"), input("_licensorDid", "string"),
                input("_licenseeDid", "string"), input("_licenseType", "uint8"),
                input("_maxUses", "uint256"), input("_startDate", "uint256"),
                input("_endDate", "uint256")));
        func.put("outputs", Collections.singletonList(input("", "uint256")));
        return Collections.singletonList(func);
    }

    private List<Object> buildAbi_LicenseManager_approve() {
        Map<String, Object> func = new LinkedHashMap<>();
        func.put("name", "approve");
        func.put("type", "function");
        func.put("constant", false);
        func.put("stateMutability", "nonpayable");
        func.put("inputs", Collections.singletonList(input("_id", "uint256")));
        func.put("outputs", Collections.emptyList());
        return Collections.singletonList(func);
    }

    private List<Object> buildAbi_LicenseManager_revoke() {
        Map<String, Object> func = new LinkedHashMap<>();
        func.put("name", "revoke");
        func.put("type", "function");
        func.put("constant", false);
        func.put("stateMutability", "nonpayable");
        func.put("inputs", Collections.singletonList(input("_id", "uint256")));
        func.put("outputs", Collections.emptyList());
        return Collections.singletonList(func);
    }

    private List<Object> buildAbi_TransferManager_createTransfer() {
        Map<String, Object> func = new LinkedHashMap<>();
        func.put("name", "createTransfer");
        func.put("type", "function");
        func.put("constant", false);
        func.put("stateMutability", "nonpayable");
        func.put("inputs", Arrays.asList(
                input("_fileHash", "string"), input("_sellerDid", "string"),
                input("_buyerDid", "string"), input("_price", "uint256")));
        func.put("outputs", Collections.singletonList(input("", "uint256")));
        return Collections.singletonList(func);
    }

    private List<Object> buildAbi_TransferManager_markPaid() {
        Map<String, Object> func = new LinkedHashMap<>();
        func.put("name", "markPaid");
        func.put("type", "function");
        func.put("constant", false);
        func.put("stateMutability", "nonpayable");
        func.put("inputs", Arrays.asList(input("_id", "uint256"), input("_payOrderNo", "string")));
        func.put("outputs", Collections.emptyList());
        return Collections.singletonList(func);
    }

    private List<Object> buildAbi_TransferManager_confirm() {
        Map<String, Object> func = new LinkedHashMap<>();
        func.put("name", "confirm");
        func.put("type", "function");
        func.put("constant", false);
        func.put("stateMutability", "nonpayable");
        func.put("inputs", Collections.singletonList(input("_id", "uint256")));
        func.put("outputs", Collections.emptyList());
        return Collections.singletonList(func);
    }

    private List<Object> buildAbi_VersionRecord_addVersion() {
        Map<String, Object> func = new LinkedHashMap<>();
        func.put("name", "addVersion");
        func.put("type", "function");
        func.put("constant", false);
        func.put("stateMutability", "nonpayable");
        func.put("inputs", Arrays.asList(
                input("_workHash", "string"), input("_fileHash", "string"),
                input("_ipfsCid", "string"), input("_source", "string")));
        func.put("outputs", Collections.singletonList(input("", "uint256")));
        return Collections.singletonList(func);
    }

    private Map<String, String> input(String name, String type) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("name", name);
        m.put("type", type);
        return m;
    }
}
