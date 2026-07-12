package com.copyright.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.copyright.entity.AuditLog;
import com.copyright.mapper.AuditLogMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.time.LocalDateTime;

/**
 * 审计日志服务 —— 链式哈希结构
 * 每条日志包含前一条日志的哈希，形成不可篡改的审计链
 */
@Slf4j
@Service
public class AuditLogService extends ServiceImpl<AuditLogMapper, AuditLog> {

    private static final String GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000";

    /**
     * 记录一条审计日志（链式哈希）
     */
    public void record(Long userId, String username, String action, String target, String detail, String ip) {
        AuditLog auditLog = new AuditLog();
        auditLog.setUserId(userId);
        auditLog.setUsername(username != null ? username : "system");
        auditLog.setAction(action);
        auditLog.setTarget(target);
        auditLog.setDetail(detail != null && detail.length() > 500 ? detail.substring(0, 500) : detail);
        auditLog.setIp(ip);
        auditLog.setCreatedAt(LocalDateTime.now());

        // 获取前一条日志的哈希
        String prevHash = getLatestHash();
        auditLog.setPrevHash(prevHash);

        // 计算当前日志的哈希
        String content = userId + "|" + action + "|" + target + "|" + detail + "|" + auditLog.getCreatedAt() + "|" + prevHash;
        auditLog.setLogHash(sha256(content));

        save(auditLog);
        log.debug("审计日志: [{}] {} -> {} ({})", action, username, target, auditLog.getLogHash().substring(0, 8));
    }

    /**
     * 简化记录（无IP）
     */
    public void record(Long userId, String username, String action, String target, String detail) {
        record(userId, username, action, target, detail, null);
    }

    /**
     * 验证审计链完整性
     * 从最新日志向前回溯，检查每条日志的 prevHash 是否与前一条的 logHash 匹配
     */
    public boolean verifyChainIntegrity() {
        java.util.List<AuditLog> logs = list(
                new LambdaQueryWrapper<AuditLog>().orderByDesc(AuditLog::getId));

        if (logs.isEmpty()) return true;

        for (int i = 0; i < logs.size() - 1; i++) {
            AuditLog current = logs.get(i);
            AuditLog prev = logs.get(i + 1);
            if (!current.getPrevHash().equals(prev.getLogHash())) {
                log.error("审计链断裂！日志ID={}, 期望prevHash={}, 实际={}",
                        current.getId(), prev.getLogHash(), current.getPrevHash());
                return false;
            }
        }

        // 检查最早的日志 prevHash 应为 GENESIS
        AuditLog oldest = logs.get(logs.size() - 1);
        if (!GENESIS_HASH.equals(oldest.getPrevHash())) {
            log.error("审计链创世区块异常！日志ID={}", oldest.getId());
            return false;
        }

        log.info("审计链验证通过，共 {} 条日志", logs.size());
        return true;
    }

    private String getLatestHash() {
        AuditLog latest = getOne(
                new LambdaQueryWrapper<AuditLog>()
                        .orderByDesc(AuditLog::getId)
                        .last("LIMIT 1"));
        return latest != null ? latest.getLogHash() : GENESIS_HASH;
    }

    private String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            log.error("SHA-256 计算失败", e);
            return "";
        }
    }
}
