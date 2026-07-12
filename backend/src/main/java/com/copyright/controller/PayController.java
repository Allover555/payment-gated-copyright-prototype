package com.copyright.controller;

import com.copyright.common.R;
import com.copyright.config.AlipayConfig;
import com.copyright.service.AlipayService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.*;

@Api(tags = "支付")
@RestController
@RequestMapping("/api/pay")
@RequiredArgsConstructor
public class PayController {

    private final AlipayService alipayService;
    private final AlipayConfig alipayConfig;

    @ApiOperation("创建支付宝支付页面")
    @PostMapping("/create/{transferId}")
    public R<String> createPay(@PathVariable Long transferId, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        String formHtml = alipayService.createPayPage(transferId, userId);
        return R.ok(formHtml);
    }

    @ApiOperation("创建授权支付页面")
    @PostMapping("/license/{licenseId}")
    public R<String> createLicensePay(@PathVariable Long licenseId, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        String formHtml = alipayService.createLicensePayPage(licenseId, userId);
        return R.ok(formHtml);
    }

    @ApiOperation("支付状态查询（同步回调后前端调用）")
    @GetMapping("/query")
    public R<Map<String, Object>> query(@RequestParam String outTradeNo) {
        Map<String, Object> result = alipayService.queryPayStatus(outTradeNo);
        return R.ok(result);
    }

    @ApiOperation("支付宝同步返回确认")
    @PostMapping("/return")
    public R<Map<String, Object>> syncReturn(@RequestBody(required = false) Map<String, String> params) {
        Map<String, Object> result = alipayService.confirmReturn(params);
        return R.ok(result);
    }

    @ApiOperation("支付宝同步返回确认")
    @GetMapping("/return")
    public R<Map<String, Object>> syncReturnGet(@RequestParam Map<String, String> params) {
        Map<String, Object> result = alipayService.confirmReturn(params);
        return R.ok(result);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @ApiOperation("签名测试-直接调用支付宝API")
    @GetMapping("/debug-sign-test")
    public R<Map<String, Object>> debugSignTest() {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            // 用sdkExecute获取签名后的query string，不实际发送
            com.alipay.api.request.AlipayTradeQueryRequest queryReq = new com.alipay.api.request.AlipayTradeQueryRequest();
            queryReq.setBizContent("{\"out_trade_no\":\"TEST_SIGN_CHECK\"}");
            com.alipay.api.response.AlipayTradeQueryResponse sdkResp = alipayConfig.alipayClient().sdkExecute(queryReq);
            String queryString = sdkResp.getBody();
            result.put("sdkQueryString", queryString);

            // 手动发送请求到支付宝网关
            String fullUrl = alipayConfig.getGatewayUrl() + "?" + queryString;
            java.net.URL url = new java.net.URL(fullUrl);
            java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            int code = conn.getResponseCode();
            result.put("httpStatus", code);

            java.io.InputStream is = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
            String rawBody = new String(is.readAllBytes(), "UTF-8");
            result.put("rawResponse", rawBody.length() > 1000 ? rawBody.substring(0, 1000) : rawBody);
        } catch (Exception e) {
            result.put("error", e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        return R.ok(result);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @ApiOperation("密钥诊断")
    @GetMapping("/debug-keys")
    public R<Map<String, Object>> debugKeys() {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            String privKeyStr = alipayConfig.getMerchantPrivateKey();
            result.put("privateKeyConfigured", privKeyStr != null && !privKeyStr.isBlank());
            if (privKeyStr == null || privKeyStr.isBlank()) {
                result.put("privateKeyValid", false);
                result.put("error", "merchant private key is not configured");
                return R.ok(result);
            }
            result.put("privateKeyLength", privKeyStr.length());

            byte[] privKeyBytes = Base64.getDecoder().decode(privKeyStr);
            PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(privKeyBytes);
            PrivateKey privKey = KeyFactory.getInstance("RSA").generatePrivate(spec);
            result.put("privateKeyValid", true);

            RSAPrivateCrtKey crtKey = (RSAPrivateCrtKey) privKey;
            RSAPublicKeySpec pubSpec = new RSAPublicKeySpec(crtKey.getModulus(), crtKey.getPublicExponent());
            java.security.PublicKey derivedPub = KeyFactory.getInstance("RSA").generatePublic(pubSpec);
            String derivedPubBase64 = Base64.getEncoder().encodeToString(derivedPub.getEncoded());
            result.put("derivedPublicKey", derivedPubBase64);

            // 签名+验签测试
            Signature sig = Signature.getInstance("SHA256withRSA");
            sig.initSign(privKey);
            sig.update("test_data".getBytes("UTF-8"));
            byte[] signed = sig.sign();
            Signature verify = Signature.getInstance("SHA256withRSA");
            verify.initVerify(derivedPub);
            verify.update("test_data".getBytes("UTF-8"));
            result.put("signVerifyOk", verify.verify(signed));

            result.put("alipayPublicKeyHead", alipayConfig.getAlipayPublicKey().substring(0, 30));
            result.put("appId", alipayConfig.getAppId());
            result.put("gateway", alipayConfig.getGatewayUrl());
            result.put("hint", "请确认 derivedPublicKey 已上传到沙箱控制台!");
        } catch (Exception e) {
            result.put("error", e.getMessage());
        }
        return R.ok(result);
    }

    @ApiOperation("支付宝异步通知回调")
    @PostMapping("/notify")
    public String notify(HttpServletRequest request) {
        Map<String, String> params = new HashMap<>();
        Map<String, String[]> requestParams = request.getParameterMap();
        for (Map.Entry<String, String[]> entry : requestParams.entrySet()) {
            params.put(entry.getKey(), String.join(",", entry.getValue()));
        }

        boolean success = alipayService.handleNotify(params);
        return success ? "success" : "failure";
    }
}
