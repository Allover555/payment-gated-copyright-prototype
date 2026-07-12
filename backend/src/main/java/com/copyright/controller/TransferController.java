package com.copyright.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.copyright.common.R;
import com.copyright.entity.Transfer;
import com.copyright.service.TransferService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

@Api(tags = "版权转让")
@RestController
@RequestMapping("/api/transfer")
@RequiredArgsConstructor
public class TransferController {

    private final TransferService transferService;

    @Data
    public static class CreateDTO {
        @NotNull(message = "作品ID不能为空")
        private Long workId;
        @NotNull(message = "买方ID不能为空")
        private Long buyerId;
        @NotNull(message = "价格不能为空")
        private BigDecimal price;
    }

    @ApiOperation("发起转让")
    @PostMapping
    public R<Transfer> create(@Valid @RequestBody CreateDTO dto, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        Transfer transfer = transferService.createTransfer(dto.getWorkId(), userId,
                dto.getBuyerId(), dto.getPrice());
        return R.ok(transfer);
    }

    @ApiOperation("确认转让（支付完成后）")
    @PutMapping("/{id}/confirm")
    public R<Void> confirm(@PathVariable Long id, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        transferService.confirm(id, userId);
        return R.ok();
    }

    @ApiOperation("沙箱确认已支付")
    @PutMapping("/{id}/sandbox-paid")
    public R<Void> sandboxPaid(@PathVariable Long id, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        transferService.confirmSandboxPaid(id, userId);
        return R.ok();
    }

    @ApiOperation("取消转让")
    @PutMapping("/{id}/cancel")
    public R<Void> cancel(@PathVariable Long id, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        transferService.cancel(id, userId);
        return R.ok();
    }

    @ApiOperation("我的转让记录")
    @GetMapping("/my")
    public R<Page<Transfer>> myTransfers(@RequestParam(defaultValue = "1") int page,
                                          @RequestParam(defaultValue = "10") int size,
                                          Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return R.ok(transferService.getMyTransfers(userId, page, size));
    }

    @ApiOperation("转让详情")
    @GetMapping("/{id}")
    public R<Transfer> detail(@PathVariable Long id, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return R.ok(transferService.getTransferDetail(id, userId, isAdmin(auth)));
    }

    private boolean isAdmin(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
