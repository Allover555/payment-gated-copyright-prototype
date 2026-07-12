package com.copyright.service;

import com.alipay.api.AlipayClient;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.request.AlipayTradePagePayRequest;
import com.copyright.common.BusinessException;
import com.copyright.config.AlipayConfig;
import com.copyright.entity.License;
import com.copyright.entity.Transfer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AlipayService {

    private final AlipayClient alipayClient;
    private final AlipayConfig alipayConfig;
    private final TransferService transferService;
    private final LicenseService licenseService;

    /**
     * 创建支付宝支付页面（PC 网页支付）
     */
    public String createPayPage(Long transferId, Long payerId) {
        Transfer transfer = transferService.getById(transferId);
        if (transfer == null) throw new BusinessException("转让记录不存在");
        if (!transfer.getBuyerId().equals(payerId)) throw new BusinessException("只有买方可以支付该转让订单");
        if (transfer.getStatus() != 0) throw new BusinessException("当前状态不可支付");

        try {
            AlipayTradePagePayRequest request = new AlipayTradePagePayRequest();
            request.setNotifyUrl(alipayConfig.getNotifyUrl());
            request.setReturnUrl(alipayConfig.getReturnUrl());

            String outTradeNo = "COPY" + transferId + "_" + System.currentTimeMillis();

            request.setBizContent("{" +
                    "\"out_trade_no\":\"" + outTradeNo + "\"," +
                    "\"total_amount\":\"" + transfer.getPrice().toPlainString() + "\"," +
                    "\"subject\":\"版权转让 - 作品#" + transfer.getWorkId() + "\"," +
                    "\"product_code\":\"FAST_INSTANT_TRADE_PAY\"" +
                    "}");

            String formHtml = alipayClient.pageExecute(request).getBody();
            return formHtml;
        } catch (Exception e) {
            log.error("支付宝下单失败", e);
            throw new BusinessException("支付下单失败：" + e.getMessage());
        }
    }

    /**
     * 查询支付状态（同步回调后前端调用）
     */
    public Map<String, Object> queryPayStatus(String outTradeNo) {
        Map<String, Object> result = new HashMap<>();
        try {
            boolean isLicense = outTradeNo.startsWith("LIC");
            String idStr;
            if (isLicense) {
                idStr = outTradeNo.replace("LIC", "").split("_")[0];
            } else {
                idStr = outTradeNo.replace("COPY", "").split("_")[0];
            }
            Long bizId = Long.parseLong(idStr);

            // 先查数据库是否已标记支付
            if (isLicense) {
                License license = licenseService.getById(bizId);
                if (license != null && license.getStatus() == 1) {
                    result.put("paid", true);
                    result.put("tradeNo", "");
                    result.put("bizId", bizId);
                    result.put("type", "license");
                    return result;
                }
            } else {
                Transfer transfer = transferService.getById(bizId);
                if (transfer != null && transfer.getPayStatus() != null && transfer.getPayStatus() == 1) {
                    result.put("paid", true);
                    result.put("tradeNo", transfer.getPayOrderNo());
                    result.put("transferId", bizId);
                    result.put("type", "transfer");
                    return result;
                }
            }

            // 数据库未标记，主动查询支付宝
            com.alipay.api.request.AlipayTradeQueryRequest queryRequest = new com.alipay.api.request.AlipayTradeQueryRequest();
            queryRequest.setBizContent("{\"out_trade_no\":\"" + outTradeNo + "\"}");
            com.alipay.api.response.AlipayTradeQueryResponse response = alipayClient.execute(queryRequest);

            String tradeStatus = response.getTradeStatus();
            if (response.isSuccess() &&
                    ("TRADE_SUCCESS".equals(tradeStatus) || "TRADE_FINISHED".equals(tradeStatus))) {
                // 异步通知可能还没到，主动标记
                if (isLicense) {
                    licenseService.markLicensePaid(bizId, response.getTradeNo());
                    result.put("type", "license");
                } else {
                    transferService.markPaid(bizId, response.getTradeNo());
                    result.put("type", "transfer");
                    result.put("transferId", bizId);
                }
                result.put("paid", true);
                result.put("tradeNo", response.getTradeNo());
            } else {
                result.put("paid", false);
                result.put("tradeStatus", tradeStatus);
            }
        } catch (Exception e) {
            log.error("查询支付状态失败, outTradeNo={}", outTradeNo, e);
            result.put("paid", false);
        }
        return result;
    }

    /**
     * Confirm the signed Alipay sync return and persist the local business status.
     * This is a fallback for sandbox demos where localhost cannot receive notify_url.
     */
    public Map<String, Object> confirmReturn(Map<String, String> params) {
        Map<String, Object> result = new HashMap<>();
        try {
            if (params == null || params.isEmpty()) {
                throw new BusinessException("Missing Alipay return params");
            }

            String outTradeNo = params.get("out_trade_no");
            String alipayTradeNo = params.get("trade_no");
            if (isBlank(outTradeNo)) {
                throw new BusinessException("Missing out_trade_no");
            }
            if (isBlank(alipayTradeNo)) {
                throw new BusinessException("Missing trade_no");
            }

            verifyReturnSignature(params);
            markPaidFromTrade(outTradeNo, alipayTradeNo, params.get("total_amount"), result);
            result.put("paid", true);
            result.put("tradeNo", alipayTradeNo);
        } catch (Exception e) {
            log.warn("支付宝同步回跳确认失败, params={}", maskReturnParams(params), e);
            result.put("paid", false);
            result.put("error", e.getMessage());
        }
        return result;
    }

    /**
     * 创建授权支付页面
     */
    public String createLicensePayPage(Long licenseId, Long payerId) {
        License license = licenseService.getById(licenseId);
        if (license == null) throw new BusinessException("授权记录不存在");
        if (!license.getLicenseeId().equals(payerId)) throw new BusinessException("只有被授权方可以支付该授权订单");
        if (license.getStatus() != 4) throw new BusinessException("当前状态不可支付");

        try {
            AlipayTradePagePayRequest request = new AlipayTradePagePayRequest();
            request.setNotifyUrl(alipayConfig.getNotifyUrl());
            request.setReturnUrl(alipayConfig.getReturnUrl());

            String outTradeNo = "LIC" + licenseId + "_" + System.currentTimeMillis();

            request.setBizContent("{" +
                    "\"out_trade_no\":\"" + outTradeNo + "\"," +
                    "\"total_amount\":\"" + license.getPrice().toPlainString() + "\"," +
                    "\"subject\":\"版权授权 - 作品#" + license.getWorkId() + "\"," +
                    "\"product_code\":\"FAST_INSTANT_TRADE_PAY\"" +
                    "}");

            return alipayClient.pageExecute(request).getBody();
        } catch (Exception e) {
            log.error("授权支付下单失败", e);
            throw new BusinessException("支付下单失败：" + e.getMessage());
        }
    }

    /**
     * 验证支付宝异步通知签名 & 处理支付结果
     * 安全增强：签名验证 + App ID校验 + 金额校验 + 幂等性保护
     */
    public boolean handleNotify(Map<String, String> params) {
        try {
            // 1. 签名验证
            boolean signVerified = AlipaySignature.rsaCheckV1(
                    params, alipayConfig.getAlipayPublicKey(), "UTF-8", "RSA2");
            if (!signVerified) {
                log.warn("支付宝通知签名验证失败, params={}", params);
                return false;
            }

            // 2. App ID校验 —— 防止伪造其他应用的通知
            String notifyAppId = params.get("app_id");
            if (!alipayConfig.getAppId().equals(notifyAppId)) {
                log.warn("支付宝通知App ID不匹配: expected={}, actual={}", alipayConfig.getAppId(), notifyAppId);
                return false;
            }

            String tradeStatus = params.get("trade_status");
            if (!"TRADE_SUCCESS".equals(tradeStatus) && !"TRADE_FINISHED".equals(tradeStatus)) {
                // 非成功状态直接返回 true（告知支付宝已收到），不做业务处理
                log.info("支付宝通知非成功状态: {}", tradeStatus);
                return true;
            }

            String outTradeNo = params.get("out_trade_no");
            String alipayTradeNo = params.get("trade_no");
            String totalAmountStr = params.get("total_amount");

            if (outTradeNo.startsWith("LIC")) {
                // 授权支付
                String idStr = outTradeNo.replace("LIC", "").split("_")[0];
                Long licenseId = Long.parseLong(idStr);

                // 3. 幂等性检查
                License license = licenseService.getById(licenseId);
                if (license == null) {
                    log.warn("授权记录不存在: licenseId={}", licenseId);
                    return true;
                }
                if (license.getStatus() == 1) {
                    log.info("授权已支付（幂等跳过）: licenseId={}", licenseId);
                    return true;
                }

                // 4. 金额校验
                if (totalAmountStr != null && license.getPrice() != null) {
                    java.math.BigDecimal notifyAmount = new java.math.BigDecimal(totalAmountStr);
                    if (notifyAmount.compareTo(license.getPrice()) != 0) {
                        log.warn("授权支付金额不匹配: expected={}, actual={}", license.getPrice(), notifyAmount);
                        return false;
                    }
                }

                licenseService.markLicensePaid(licenseId, alipayTradeNo);
                log.info("授权支付成功，授权ID={}, 支付宝订单={}", licenseId, alipayTradeNo);
            } else {
                // 转让支付
                String idStr = outTradeNo.replace("COPY", "").split("_")[0];
                Long transferId = Long.parseLong(idStr);

                // 3. 幂等性检查
                Transfer transfer = transferService.getById(transferId);
                if (transfer == null) {
                    log.warn("转让记录不存在: transferId={}", transferId);
                    return true;
                }
                if (transfer.getPayStatus() != null && transfer.getPayStatus() == 1) {
                    log.info("转让已支付（幂等跳过）: transferId={}", transferId);
                    return true;
                }

                // 4. 金额校验
                if (totalAmountStr != null && transfer.getPrice() != null) {
                    java.math.BigDecimal notifyAmount = new java.math.BigDecimal(totalAmountStr);
                    if (notifyAmount.compareTo(transfer.getPrice()) != 0) {
                        log.warn("转让支付金额不匹配: expected={}, actual={}", transfer.getPrice(), notifyAmount);
                        return false;
                    }
                }

                transferService.markPaid(transferId, alipayTradeNo);
                log.info("转让支付成功，转让ID={}, 支付宝订单={}", transferId, alipayTradeNo);
            }
            return true;
        } catch (Exception e) {
            log.error("处理支付宝通知异常", e);
            return false;
        }
    }

    private void verifyReturnSignature(Map<String, String> params) throws Exception {
        String sign = params.get("sign");
        if (isBlank(sign)) {
            throw new BusinessException("Missing Alipay signature");
        }

        String charset = isBlank(params.get("charset")) ? "UTF-8" : params.get("charset");
        String signType = isBlank(params.get("sign_type")) ? "RSA2" : params.get("sign_type");
        boolean signVerified = AlipaySignature.rsaCheckV1(
                params, alipayConfig.getAlipayPublicKey(), charset, signType);
        if (!signVerified) {
            throw new BusinessException("Alipay return signature verification failed");
        }

        String returnAppId = firstNonBlank(params.get("app_id"), params.get("auth_app_id"));
        if (!isBlank(returnAppId) && !alipayConfig.getAppId().equals(returnAppId)) {
            throw new BusinessException("Alipay app id mismatch");
        }
    }

    private void markPaidFromTrade(String outTradeNo, String tradeNo, String totalAmountStr,
                                   Map<String, Object> result) {
        if (outTradeNo.startsWith("LIC")) {
            Long licenseId = parseBizId(outTradeNo, "LIC");
            License license = licenseService.getById(licenseId);
            if (license == null) {
                throw new BusinessException("License order not found");
            }
            if (license.getStatus() != null && license.getStatus() == 1) {
                result.put("type", "license");
                result.put("bizId", licenseId);
                result.put("licenseId", licenseId);
                return;
            }
            if (license.getStatus() != null && license.getStatus() != 4) {
                throw new BusinessException("License order is not payable");
            }
            verifyAmount(totalAmountStr, license.getPrice(), "license", licenseId);
            licenseService.markLicensePaid(licenseId, tradeNo);
            result.put("type", "license");
            result.put("bizId", licenseId);
            result.put("licenseId", licenseId);
            return;
        }

        if (outTradeNo.startsWith("COPY")) {
            Long transferId = parseBizId(outTradeNo, "COPY");
            Transfer transfer = transferService.getById(transferId);
            if (transfer == null) {
                throw new BusinessException("Transfer order not found");
            }
            if (transfer.getPayStatus() != null && transfer.getPayStatus() == 1) {
                result.put("type", "transfer");
                result.put("bizId", transferId);
                result.put("transferId", transferId);
                return;
            }
            if (transfer.getStatus() != null && transfer.getStatus() != 0) {
                throw new BusinessException("Transfer order is not payable");
            }
            verifyAmount(totalAmountStr, transfer.getPrice(), "transfer", transferId);
            transferService.markPaid(transferId, tradeNo);
            result.put("type", "transfer");
            result.put("bizId", transferId);
            result.put("transferId", transferId);
            return;
        }

        throw new BusinessException("Unknown out_trade_no prefix");
    }

    private void verifyAmount(String totalAmountStr, java.math.BigDecimal expectedAmount,
                              String type, Long bizId) {
        if (expectedAmount == null) {
            return;
        }
        if (isBlank(totalAmountStr)) {
            throw new BusinessException("Missing payment amount");
        }
        java.math.BigDecimal returnAmount = new java.math.BigDecimal(totalAmountStr);
        if (returnAmount.compareTo(expectedAmount) != 0) {
            throw new BusinessException("Alipay amount mismatch for " + type + " order " + bizId);
        }
    }

    private Long parseBizId(String outTradeNo, String prefix) {
        String payload = outTradeNo.substring(prefix.length());
        String idPart = payload.split("_")[0];
        return Long.parseLong(idPart);
    }

    private String firstNonBlank(String first, String second) {
        return isBlank(first) ? second : first;
    }

    private Map<String, String> maskReturnParams(Map<String, String> params) {
        if (params == null) {
            return null;
        }
        Map<String, String> masked = new HashMap<>(params);
        if (masked.containsKey("sign")) {
            masked.put("sign", "***");
        }
        return masked;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
