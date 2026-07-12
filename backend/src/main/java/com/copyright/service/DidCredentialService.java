package com.copyright.service;

import com.copyright.entity.SysUser;
import com.copyright.entity.Work;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.*;

/**
 * DID + Credential 服务
 * 实现 W3C Verifiable Credentials 轻量级版本
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DidCredentialService {

    private final DigitalSignatureService signatureService;
    private final UserService userService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 为用户生成 W3C 兼容的 DID 字符串（不持久化）
     */
    public String generateDid(Long userId) {
        return "did:weid:1:" + String.format("%040x", userId);
    }

    /**
     * 获取用户 DID：优先返回库中已存在的 DID；若缺失则生成、持久化、返回。
     * 用于上链/签发凭证等需要"作者 DID"的场景，避免使用字符串拼接的假 DID。
     */
    public String getOrCreateDid(Long userId) {
        if (userId == null) return generateDid(0L);
        SysUser user = userService.getById(userId);
        if (user == null) return generateDid(userId);
        if (user.getDid() != null && !user.getDid().isEmpty()) {
            return user.getDid();
        }
        String did = generateDid(userId);
        user.setDid(did);
        try {
            user.setDidDoc(objectMapper.writeValueAsString(generateDidDocument(user)));
        } catch (Exception ignored) {
        }
        userService.updateById(user);
        log.info("自动创建并持久化 DID: userId={}, did={}", userId, did);
        return did;
    }

    /**
     * 生成 DID Document
     */
    public Map<String, Object> generateDidDocument(SysUser user) {
        Map<String, Object> doc = new LinkedHashMap<>();
        String did = user.getDid() != null ? user.getDid() : generateDid(user.getId());
        doc.put("@context", "https://www.w3.org/ns/did/v1");
        doc.put("id", did);
        doc.put("created", LocalDateTime.now().toString());

        Map<String, Object> pk = new LinkedHashMap<>();
        pk.put("id", did + "#keys-1");
        pk.put("type", "Secp256k1VerificationKey2018");
        pk.put("controller", did);
        pk.put("publicKeyBase64", signatureService.getPublicKeyBase64());
        doc.put("publicKey", Collections.singletonList(pk));

        Map<String, Object> auth = new LinkedHashMap<>();
        auth.put("type", "Secp256k1SignatureAuthentication2018");
        auth.put("publicKey", did + "#keys-1");
        doc.put("authentication", Collections.singletonList(auth));

        doc.put("service", Collections.singletonList(Map.of(
                "id", did + "#copyright-service",
                "type", "CopyrightProtection",
                "serviceEndpoint", "http://localhost:8088/api"
        )));
        return doc;
    }

    /**
     * 签发版权确权凭证 (Verifiable Credential)
     */
    public Map<String, Object> issueCredential(SysUser user, Work work) {
        Map<String, Object> vc = new LinkedHashMap<>();
        String credId = "urn:uuid:" + UUID.randomUUID();
        String issuerDid = "did:weid:1:platform";
        String holderDid = user.getDid() != null ? user.getDid() : generateDid(user.getId());

        vc.put("@context", Arrays.asList(
                "https://www.w3.org/2018/credentials/v1",
                "https://copyright.example.com/credentials/v1"));
        vc.put("id", credId);
        vc.put("type", Arrays.asList("VerifiableCredential", "CopyrightCredential"));
        vc.put("issuer", issuerDid);
        vc.put("issuanceDate", LocalDateTime.now().toString());

        Map<String, Object> subject = new LinkedHashMap<>();
        subject.put("id", holderDid);
        subject.put("workId", work.getId());
        subject.put("title", work.getTitle());
        subject.put("fileHash", work.getFileHash());
        subject.put("workType", work.getWorkType());
        subject.put("ipfsCid", work.getIpfsCid());
        subject.put("txHash", work.getTxHash());
        subject.put("registrationDate", work.getCreatedAt() != null ? work.getCreatedAt().toString() : "");
        vc.put("credentialSubject", subject);

        // 数字签名证明
        try {
            String payload = objectMapper.writeValueAsString(subject);
            String signature = signatureService.signData(payload.getBytes("UTF-8"));
            Map<String, Object> proof = new LinkedHashMap<>();
            proof.put("type", "RsaSignature2018");
            proof.put("created", LocalDateTime.now().toString());
            proof.put("verificationMethod", issuerDid + "#keys-1");
            proof.put("proofPurpose", "assertionMethod");
            proof.put("signature", signature);
            vc.put("proof", proof);
        } catch (Exception e) {
            log.error("凭证签名失败", e);
        }

        return vc;
    }

    /**
     * 验证凭证签名
     */
    public Map<String, Object> verifyCredential(Map<String, Object> vc) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            Object proofObj = vc.get("proof");
            if (proofObj == null) {
                result.put("valid", false);
                result.put("message", "凭证缺少 proof 字段");
                return result;
            }
            Map<String, Object> proof = (Map<String, Object>) proofObj;
            String signature = (String) proof.get("signature");

            Map<String, Object> subject = (Map<String, Object>) vc.get("credentialSubject");
            String payload = objectMapper.writeValueAsString(subject);
            boolean valid = signatureService.verifyData(payload.getBytes("UTF-8"), signature);

            result.put("valid", valid);
            result.put("message", valid ? "凭证验证通过" : "凭证签名无效");
            result.put("issuer", vc.get("issuer"));
            result.put("issuanceDate", vc.get("issuanceDate"));
            result.put("credentialId", vc.get("id"));
        } catch (Exception e) {
            result.put("valid", false);
            result.put("message", "验证异常: " + e.getMessage());
        }
        return result;
    }

    /**
     * 生成凭证摘要哈希（用于链上存证）
     */
    public String hashCredential(Map<String, Object> vc) {
        try {
            String json = objectMapper.writeValueAsString(vc);
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(json.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            log.error("凭证哈希计算失败", e);
            return null;
        }
    }
}
