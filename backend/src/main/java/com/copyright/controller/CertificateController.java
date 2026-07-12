package com.copyright.controller;

import com.copyright.common.BusinessException;
import com.copyright.service.CertificateService;
import com.copyright.service.DigitalSignatureService;
import com.copyright.service.WorkAccessService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

@Api(tags = "存证证书")
@RestController
@RequestMapping("/api/certificate")
@RequiredArgsConstructor
public class CertificateController {

    private final CertificateService certificateService;
    private final DigitalSignatureService digitalSignatureService;
    private final WorkAccessService workAccessService;

    @ApiOperation("下载版权存证证书PDF")
    @GetMapping("/{workId}")
    public ResponseEntity<byte[]> download(@PathVariable Long workId, Authentication auth) {
        assertCanDownloadCertificate(workId, auth);
        byte[] pdfBytes = certificateService.generateCertificate(workId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=copyright-cert-" + workId + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @ApiOperation("下载证据包ZIP")
    @GetMapping("/{workId}/package")
    public ResponseEntity<byte[]> downloadPackage(@PathVariable Long workId, Authentication auth) {
        assertCanDownloadEvidencePackage(workId, auth);
        byte[] zipBytes = certificateService.generateEvidencePackage(workId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=evidence-package-" + workId + ".zip")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(zipBytes);
    }

    @ApiOperation("在线验证存证证书")
    @GetMapping("/verify")
    public ResponseEntity<Map<String, Object>> verify(
            @RequestParam(required = false) String certNo,
            @RequestParam(required = false) String fileHash) {
        Map<String, Object> result = certificateService.verifyCertificate(certNo, fileHash);
        return ResponseEntity.ok(result);
    }

    @ApiOperation("下载带数字签名的证据包ZIP")
    @GetMapping("/{workId}/signed-package")
    public ResponseEntity<byte[]> downloadSignedPackage(@PathVariable Long workId, Authentication auth) {
        assertCanDownloadEvidencePackage(workId, auth);
        byte[] zipBytes = certificateService.generateEvidencePackage(workId);
        // 对证据包进行数字签名
        String signature = digitalSignatureService.signData(zipBytes);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=evidence-signed-" + workId + ".zip")
                .header("X-Digital-Signature", signature != null ? signature : "")
                .header("X-Public-Key", digitalSignatureService.getPublicKeyBase64())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(zipBytes);
    }

    @ApiOperation("验证证据包数字签名")
    @PostMapping("/verify-signature")
    public ResponseEntity<Map<String, Object>> verifySignature(
            @RequestParam("file") MultipartFile file,
            @RequestParam("signature") String signature) {
        Map<String, Object> result = new HashMap<>();
        try {
            boolean valid = digitalSignatureService.verifyData(file.getBytes(), signature);
            result.put("valid", valid);
            result.put("message", valid ? "签名验证通过，证据包未被篡改" : "签名验证失败，文件可能已被篡改");
        } catch (Exception e) {
            result.put("valid", false);
            result.put("message", "验证失败：" + e.getMessage());
        }
        return ResponseEntity.ok(result);
    }

    @ApiOperation("获取平台公钥（用于外部验证）")
    @GetMapping("/public-key")
    public ResponseEntity<Map<String, Object>> getPublicKey() {
        Map<String, Object> result = new HashMap<>();
        result.put("publicKey", digitalSignatureService.getPublicKeyBase64());
        result.put("algorithm", "SHA256withRSA");
        result.put("keyType", "RSA-2048");
        return ResponseEntity.ok(result);
    }

    private void assertCanDownloadCertificate(Long workId, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        if (!workAccessService.canDownloadProtectedArtifacts(workId, userId, isAdmin(auth))) {
            throw new BusinessException("无权下载该作品证书");
        }
    }

    private void assertCanDownloadEvidencePackage(Long workId, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        if (!workAccessService.canDownloadProtectedArtifacts(workId, userId, isAdmin(auth))) {
            throw new BusinessException("无权下载该作品证据包");
        }
    }

    private boolean isAdmin(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
