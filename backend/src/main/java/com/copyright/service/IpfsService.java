package com.copyright.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * IPFS 文件服务 —— 通过 Kubo HTTP API
 * 支持多节点上传、Pin 策略、文件获取
 */
@Slf4j
@Service
public class IpfsService {

    @Value("${ipfs.api-url}")
    private String ipfsApiUrl;

    @Value("${ipfs.backup-urls:}")
    private String[] backupUrls;

    @Value("${ipfs.auto-pin:true}")
    private boolean autoPin;

    private final RestTemplate restTemplate = new RestTemplate();

    private List<String> allNodes;

    @PostConstruct
    public void init() {
        allNodes = new ArrayList<>();
        allNodes.add(ipfsApiUrl);
        if (backupUrls != null) {
            for (String url : backupUrls) {
                if (url != null && !url.trim().isEmpty()) {
                    allNodes.add(url.trim());
                }
            }
        }
        log.info("IPFS服务初始化，节点数={}, 自动Pin={}", allNodes.size(), autoPin);
    }

    /**
     * 上传文件到 IPFS，返回 CID
     */
    public String uploadFile(MultipartFile file) {
        try {
            String cid = doUpload(ipfsApiUrl, file.getBytes(), file.getOriginalFilename());
            if (cid != null && autoPin) {
                pinCid(cid);
                replicateToBackupNodes(cid, file.getBytes(), file.getOriginalFilename());
            }
            return cid;
        } catch (Exception e) {
            log.error("IPFS上传失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 上传字节数组到 IPFS（截图等场景使用）
     */
    public String uploadBytes(byte[] data, String filename) {
        try {
            String cid = doUpload(ipfsApiUrl, data, filename);
            if (cid != null && autoPin) {
                pinCid(cid);
                replicateToBackupNodes(cid, data, filename);
            }
            return cid;
        } catch (Exception e) {
            log.error("IPFS字节上传失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Pin 文件到本地节点，防止 GC 回收
     */
    public boolean pinCid(String cid) {
        try {
            String url = ipfsApiUrl + "/api/v0/pin/add?arg=" + cid;
            restTemplate.postForEntity(url, null, Map.class);
            log.info("IPFS Pin成功: {}", cid);
            return true;
        } catch (Exception e) {
            log.warn("IPFS Pin失败: {} => {}", cid, e.getMessage());
            return false;
        }
    }

    /**
     * Unpin 文件
     */
    public boolean unpinCid(String cid) {
        try {
            String url = ipfsApiUrl + "/api/v0/pin/rm?arg=" + cid;
            restTemplate.postForEntity(url, null, Map.class);
            log.info("IPFS Unpin成功: {}", cid);
            return true;
        } catch (Exception e) {
            log.warn("IPFS Unpin失败: {} => {}", cid, e.getMessage());
            return false;
        }
    }

    /**
     * 从 IPFS 获取文件内容
     */
    public byte[] catFile(String cid) {
        try {
            String url = ipfsApiUrl + "/api/v0/cat?arg=" + cid;
            ResponseEntity<byte[]> resp = restTemplate.postForEntity(url, null, byte[].class);
            return resp.getBody();
        } catch (Exception e) {
            log.error("IPFS获取文件失败: {} => {}", cid, e.getMessage());
            return null;
        }
    }

    /**
     * 查询 Pin 列表中是否包含指定 CID
     */
    public boolean isPinned(String cid) {
        try {
            String url = ipfsApiUrl + "/api/v0/pin/ls?arg=" + cid;
            ResponseEntity<Map> resp = restTemplate.postForEntity(url, null, Map.class);
            return resp.getBody() != null && resp.getBody().containsKey("Keys");
        } catch (Exception e) {
            return false;
        }
    }

    // ============ 内部方法 ============

    private String doUpload(String nodeUrl, byte[] data, String filename) {
        try {
            String url = nodeUrl + "/api/v0/add";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            ByteArrayResource resource = new ByteArrayResource(data) {
                @Override
                public String getFilename() {
                    return filename;
                }
            };

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", resource);

            HttpEntity<MultiValueMap<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<Map> resp = restTemplate.postForEntity(url, entity, Map.class);

            if (resp.getBody() != null && resp.getBody().containsKey("Hash")) {
                String cid = (String) resp.getBody().get("Hash");
                log.info("IPFS上传成功[{}]: {} => {}", nodeUrl, filename, cid);
                return cid;
            }
            log.warn("IPFS上传返回异常[{}]: {}", nodeUrl, resp.getBody());
            return null;
        } catch (Exception e) {
            log.error("IPFS上传失败[{}]: {}", nodeUrl, e.getMessage());
            return null;
        }
    }

    /**
     * 向备份节点复制文件（异步容错）
     */
    private void replicateToBackupNodes(String cid, byte[] data, String filename) {
        for (int i = 1; i < allNodes.size(); i++) {
            String backupUrl = allNodes.get(i);
            try {
                doUpload(backupUrl, data, filename);
                // Pin 到备份节点
                String pinUrl = backupUrl + "/api/v0/pin/add?arg=" + cid;
                restTemplate.postForEntity(pinUrl, null, Map.class);
                log.info("IPFS备份节点复制成功: {} -> {}", cid, backupUrl);
            } catch (Exception e) {
                log.warn("IPFS备份节点复制失败: {} -> {} => {}", cid, backupUrl, e.getMessage());
            }
        }
    }
}
