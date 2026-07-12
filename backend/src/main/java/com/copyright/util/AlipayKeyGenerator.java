package com.copyright.util;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;

/**
 * 支付宝密钥对生成工具
 * 运行此 main 方法生成全新 RSA2048 密钥对
 * 1. 将 privateKey 写入 application.yml 的 merchant-private-key
 * 2. 将 publicKey 上传到支付宝沙箱控制台的「接口加签方式」→「自定义密钥」→「填写应用公钥」
 */
public class AlipayKeyGenerator {

    public static void main(String[] args) throws Exception {
        KeyPairGenerator keyPairGen = KeyPairGenerator.getInstance("RSA");
        keyPairGen.initialize(2048);
        KeyPair keyPair = keyPairGen.generateKeyPair();

        RSAPrivateKey privateKey = (RSAPrivateKey) keyPair.getPrivate();
        RSAPublicKey publicKey = (RSAPublicKey) keyPair.getPublic();

        // PKCS8 格式私钥（支付宝 SDK 需要的格式）
        String privateKeyBase64 = Base64.getEncoder().encodeToString(privateKey.getEncoded());
        // X509 格式公钥（上传到支付宝控制台的格式）
        String publicKeyBase64 = Base64.getEncoder().encodeToString(publicKey.getEncoded());

        System.out.println("=".repeat(80));
        System.out.println("支付宝 RSA2 密钥对生成成功");
        System.out.println("=".repeat(80));

        System.out.println("\n【1】应用私钥（放入 application.yml 的 merchant-private-key）:");
        System.out.println(privateKeyBase64);

        System.out.println("\n【2】应用公钥（上传到支付宝沙箱控制台）:");
        System.out.println(publicKeyBase64);

        System.out.println("\n" + "=".repeat(80));
        System.out.println("操作步骤:");
        System.out.println("1. 复制【应用私钥】替换 application.yml 中的 merchant-private-key");
        System.out.println("2. 登录 https://open.alipay.com/develop/sandbox/app");
        System.out.println("3. 找到「接口加签方式」→ 点击「设置/查看」");
        System.out.println("4. 选择「公钥」模式（非证书模式！）");
        System.out.println("5. 粘贴【应用公钥】保存");
        System.out.println("6. 保存后页面会显示「支付宝公钥」，复制它替换 yml 中的 alipay-public-key");
        System.out.println("=".repeat(80));
    }
}
