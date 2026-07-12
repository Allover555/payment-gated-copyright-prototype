package com.copyright.aspect;

import com.copyright.controller.AuthController;
import com.copyright.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;

/**
 * 审计日志 AOP 切面
 * 自动记录 Controller 层关键操作到审计日志链
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class AuditAspect {

    private final AuditLogService auditLogService;

    @AfterReturning("execution(* com.copyright.controller.WorkController.upload(..))")
    public void afterUpload(JoinPoint jp) {
        record("UPLOAD", "作品上传", jp);
    }

    @AfterReturning("execution(* com.copyright.controller.LicenseController.apply(..))")
    public void afterLicenseApply(JoinPoint jp) {
        record("LICENSE_APPLY", "授权申请", jp);
    }

    @AfterReturning("execution(* com.copyright.controller.TransferController.create*(..))")
    public void afterTransferCreate(JoinPoint jp) {
        record("TRANSFER_CREATE", "转让发起", jp);
    }

    @AfterReturning("execution(* com.copyright.controller.DidController.issueCredential(..))")
    public void afterCredentialIssue(JoinPoint jp) {
        record("CREDENTIAL_ISSUE", "凭证签发", jp);
    }

    @AfterReturning("execution(* com.copyright.controller.EvidenceController.capture(..))")
    public void afterEvidenceCapture(JoinPoint jp) {
        record("EVIDENCE_CAPTURE", "网页取证", jp);
    }

    @AfterReturning("execution(* com.copyright.controller.AuthController.login(..))")
    public void afterLogin(JoinPoint jp) {
        record("LOGIN", "用户登录", extractLoginTarget(jp));
    }

    private void record(String action, String detail, JoinPoint jp) {
        record(action, detail, extractTarget(jp));
    }

    private void record(String action, String detail, String target) {
        try {
            Long userId = null;
            String username = "anonymous";

            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getPrincipal() instanceof Long) {
                userId = (Long) auth.getPrincipal();
                username = "user_" + userId;
            }

            String ip = getClientIp();

            auditLogService.record(userId, username, action, target, detail, ip);
        } catch (Exception e) {
            log.debug("审计日志记录失败: {}", e.getMessage());
        }
    }

    private String extractLoginTarget(JoinPoint jp) {
        Object[] args = jp.getArgs();
        if (args.length > 0 && args[0] instanceof AuthController.LoginDTO) {
            String username = ((AuthController.LoginDTO) args[0]).getUsername();
            if (username == null || username.isBlank()) {
                return "username=<empty>";
            }
            return "username=" + truncate(username, 80);
        }
        return "login";
    }

    private String extractTarget(JoinPoint jp) {
        Object[] args = jp.getArgs();
        if (args.length > 0 && args[0] != null) {
            String str = redactSensitiveFields(args[0].toString());
            return truncate(str, 100);
        }
        return jp.getSignature().getName();
    }

    private String redactSensitiveFields(String value) {
        return value
                .replaceAll("(?i)(password|passwd|pwd|secret|token)=([^,)}\\s]+)", "$1=<redacted>")
                .replaceAll("(?i)(password|passwd|pwd|secret|token)\\s*:\\s*([^,}\\s]+)", "$1:<redacted>");
    }

    private String truncate(String value, int maxLength) {
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }

    private String getClientIp() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) return null;
            HttpServletRequest request = attrs.getRequest();
            String ip = request.getHeader("X-Forwarded-For");
            if (ip == null || ip.isEmpty()) ip = request.getHeader("X-Real-IP");
            if (ip == null || ip.isEmpty()) ip = request.getRemoteAddr();
            return ip;
        } catch (Exception e) {
            return null;
        }
    }
}
