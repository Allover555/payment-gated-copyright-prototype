package com.copyright.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.copyright.common.R;
import com.copyright.entity.AuditLog;
import com.copyright.service.AuditLogService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Api(tags = "审计日志")
@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditLogService auditLogService;

    @ApiOperation("分页查询审计日志")
    @GetMapping("/logs")
    public R<Page<AuditLog>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String action) {
        LambdaQueryWrapper<AuditLog> wrapper = new LambdaQueryWrapper<AuditLog>()
                .orderByDesc(AuditLog::getId);
        if (action != null && !action.isEmpty()) {
            wrapper.eq(AuditLog::getAction, action);
        }
        return R.ok(auditLogService.page(new Page<>(page, size), wrapper));
    }

    @ApiOperation("验证审计链完整性")
    @GetMapping("/verify-chain")
    public R<Map<String, Object>> verifyChain() {
        boolean intact = auditLogService.verifyChainIntegrity();
        long total = auditLogService.count();
        return R.ok(Map.of("intact", intact, "totalLogs", total));
    }
}
