package com.copyright.config;

import com.alipay.api.AlipayClient;
import com.alipay.api.DefaultAlipayClient;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.annotation.PostConstruct;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

@Slf4j
@Data
@Configuration
@ConfigurationProperties(prefix = "alipay")
public class AlipayConfig {

    private String appId;
    private String merchantPrivateKey;
    private String alipayPublicKey;
    private String gatewayUrl;
    private String notifyUrl;
    private String returnUrl;

    @PostConstruct
    public void verifyKeys() {
        log.info("===== 支付宝密钥诊断 =====");
        log.info("appId={}, gateway={}", appId, gatewayUrl);
        boolean privateKeyConfigured = merchantPrivateKey != null && !merchantPrivateKey.isBlank();
        boolean publicKeyConfigured = alipayPublicKey != null && !alipayPublicKey.isBlank();
        log.info("merchantPrivateKey configured={}, length={}",
                privateKeyConfigured, privateKeyConfigured ? merchantPrivateKey.length() : 0);
        log.info("alipayPublicKey configured={}, length={}",
                publicKeyConfigured, publicKeyConfigured ? alipayPublicKey.length() : 0);
        if (!privateKeyConfigured || !publicKeyConfigured) {
            log.warn("Alipay key verification skipped because key configuration is incomplete.");
            return;
        }
        try {
            // 1. 从私钥签名
            byte[] privKeyBytes = Base64.getDecoder().decode(merchantPrivateKey);
            PKCS8EncodedKeySpec privSpec = new PKCS8EncodedKeySpec(privKeyBytes);
            PrivateKey privKey = KeyFactory.getInstance("RSA").generatePrivate(privSpec);
            Signature sig = Signature.getInstance("SHA256withRSA");
            sig.initSign(privKey);
            byte[] testData = "alipay_signature_test".getBytes("UTF-8");
            sig.update(testData);
            byte[] signed = sig.sign();
            log.info("merchantPrivateKey signing self-test passed, signatureLength={}", signed.length);

            // 2. 从私钥提取公钥模数
            java.security.interfaces.RSAPrivateKey rsaPriv = (java.security.interfaces.RSAPrivateKey) privKey;
            log.info("merchantPrivateKey modulus bitLength={}", rsaPriv.getModulus().bitLength());

            // 3. 尝试用应用公钥验签（注意：这里用的是支付宝公钥，不是应用公钥）
            // 应用公钥需要单独验证
            log.info("=== 请确认以下应用公钥已上传到沙箱控制台 ===");
            // 从私钥推导出应用公钥
            java.security.interfaces.RSAPrivateCrtKey crtKey = (java.security.interfaces.RSAPrivateCrtKey) privKey;
            java.security.spec.RSAPublicKeySpec pubKeySpec = new java.security.spec.RSAPublicKeySpec(
                    crtKey.getModulus(), crtKey.getPublicExponent());
            PublicKey derivedPubKey = KeyFactory.getInstance("RSA").generatePublic(pubKeySpec);
            String derivedPubKeyBase64 = Base64.getEncoder().encodeToString(derivedPubKey.getEncoded());
            log.info("derived application public key length={}", derivedPubKeyBase64.length());

            // 4. 用推导出的公钥验签
            Signature verifySig = Signature.getInstance("SHA256withRSA");
            verifySig.initVerify(derivedPubKey);
            verifySig.update(testData);
            boolean verified = verifySig.verify(signed);
            log.info("本地签名验证: {}", verified ? "通过" : "失败");

        } catch (Exception e) {
            log.error("密钥诊断失败: {}", e.getMessage(), e);
        }
    }

    @Bean
    public AlipayClient alipayClient() {
        return new DefaultAlipayClient(
                gatewayUrl, appId, merchantPrivateKey,
                "json", "UTF-8", alipayPublicKey, "RSA2");
    }
}
