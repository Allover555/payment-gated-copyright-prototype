package com.copyright.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.*;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * 数字签名服务 —— RSA-SHA256 对证据文件/PDF/ZIP 进行签名
 * 用于防伪造，确保证据包未被篡改
 */
@Slf4j
@Service
public class DigitalSignatureService {

    @Value("${app.signature.key-dir:./keys}")
    private String keyDir;

    private PrivateKey privateKey;
    private PublicKey publicKey;

    @PostConstruct
    public void init() {
        try {
            Path keyPath = Paths.get(keyDir);
            Path privKeyFile = keyPath.resolve("platform_private.key");
            Path pubKeyFile = keyPath.resolve("platform_public.key");

            if (Files.exists(privKeyFile) && Files.exists(pubKeyFile)) {
                // 加载已有密钥
                byte[] privBytes = Base64.getDecoder().decode(Files.readString(privKeyFile).trim());
                byte[] pubBytes = Base64.getDecoder().decode(Files.readString(pubKeyFile).trim());
                KeyFactory kf = KeyFactory.getInstance("RSA");
                privateKey = kf.generatePrivate(new PKCS8EncodedKeySpec(privBytes));
                publicKey = kf.generatePublic(new X509EncodedKeySpec(pubBytes));
                log.info("数字签名密钥已加载: {}", keyDir);
            } else {
                // 首次运行自动生成密钥对
                Files.createDirectories(keyPath);
                KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
                kpg.initialize(2048);
                KeyPair kp = kpg.generateKeyPair();
                privateKey = kp.getPrivate();
                publicKey = kp.getPublic();

                Files.writeString(privKeyFile, Base64.getEncoder().encodeToString(privateKey.getEncoded()));
                Files.writeString(pubKeyFile, Base64.getEncoder().encodeToString(publicKey.getEncoded()));
                log.info("数字签名密钥已生成并保存: {}", keyDir);
            }
        } catch (Exception e) {
            log.error("数字签名密钥初始化失败", e);
        }
    }

    /**
     * 对文件签名，返回 Base64 编码的签名值
     */
    public String signFile(File file) {
        try (FileInputStream fis = new FileInputStream(file)) {
            Signature sig = Signature.getInstance("SHA256withRSA");
            sig.initSign(privateKey);

            byte[] buffer = new byte[8192];
            int read;
            while ((read = fis.read(buffer)) != -1) {
                sig.update(buffer, 0, read);
            }

            byte[] signature = sig.sign();
            return Base64.getEncoder().encodeToString(signature);
        } catch (Exception e) {
            log.error("文件签名失败: {}", file.getName(), e);
            return null;
        }
    }

    /**
     * 对字节数组签名
     */
    public String signData(byte[] data) {
        try {
            Signature sig = Signature.getInstance("SHA256withRSA");
            sig.initSign(privateKey);
            sig.update(data);
            return Base64.getEncoder().encodeToString(sig.sign());
        } catch (Exception e) {
            log.error("数据签名失败", e);
            return null;
        }
    }

    /**
     * 验证文件签名
     */
    public boolean verifyFile(File file, String signatureBase64) {
        try (FileInputStream fis = new FileInputStream(file)) {
            Signature sig = Signature.getInstance("SHA256withRSA");
            sig.initVerify(publicKey);

            byte[] buffer = new byte[8192];
            int read;
            while ((read = fis.read(buffer)) != -1) {
                sig.update(buffer, 0, read);
            }

            byte[] signatureBytes = Base64.getDecoder().decode(signatureBase64);
            return sig.verify(signatureBytes);
        } catch (Exception e) {
            log.error("签名验证失败: {}", file.getName(), e);
            return false;
        }
    }

    /**
     * 验证数据签名
     */
    public boolean verifyData(byte[] data, String signatureBase64) {
        try {
            Signature sig = Signature.getInstance("SHA256withRSA");
            sig.initVerify(publicKey);
            sig.update(data);
            byte[] signatureBytes = Base64.getDecoder().decode(signatureBase64);
            return sig.verify(signatureBytes);
        } catch (Exception e) {
            log.error("数据签名验证失败", e);
            return false;
        }
    }

    /**
     * 获取公钥 Base64（供外部验证使用）
     */
    public String getPublicKeyBase64() {
        if (publicKey == null) return null;
        return Base64.getEncoder().encodeToString(publicKey.getEncoded());
    }

    /**
     * 对证据包签名并写入 .sig 文件
     */
    public String signAndSave(File targetFile) {
        String signature = signFile(targetFile);
        if (signature != null) {
            try {
                File sigFile = new File(targetFile.getAbsolutePath() + ".sig");
                try (FileOutputStream fos = new FileOutputStream(sigFile)) {
                    fos.write(signature.getBytes());
                }
                log.info("签名文件已保存: {}", sigFile.getName());
            } catch (Exception e) {
                log.error("签名文件保存失败", e);
            }
        }
        return signature;
    }
}
