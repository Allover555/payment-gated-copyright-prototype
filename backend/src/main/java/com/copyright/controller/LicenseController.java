package com.copyright.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.copyright.common.R;
import com.copyright.entity.License;
import com.copyright.service.LicenseService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

@Api(tags = "授权许可")
@RestController
@RequestMapping("/api/license")
@RequiredArgsConstructor
public class LicenseController {

    private final LicenseService licenseService;

    @Data
    public static class CreateDTO {
        @NotNull(message = "作品ID不能为空")
        private Long workId;
        @NotNull(message = "被授权方ID不能为空")
        private Long licenseeId;
        @NotNull(message = "授权类型不能为空")
        private Integer licenseType;
        private Integer maxUses;
        private String startDate;
        private String endDate;
        private BigDecimal price;
    }

    @ApiOperation("创建授权")
    @PostMapping
    public R<License> create(@Valid @RequestBody CreateDTO dto, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        License license = licenseService.createLicense(dto.getWorkId(), userId, dto.getLicenseeId(),
                dto.getLicenseType(), dto.getMaxUses(), dto.getStartDate(), dto.getEndDate(), dto.getPrice());
        return R.ok(license);
    }

    @Data
    public static class ApplyDTO {
        @NotNull(message = "作品ID不能为空")
        private Long workId;
        private Integer licenseType; // 可选，默认2(非独占)
    }

    @ApiOperation("申请授权（使用者）")
    @PostMapping("/apply")
    public R<License> apply(@Valid @RequestBody ApplyDTO dto, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        License license = licenseService.applyLicense(dto.getWorkId(), userId, dto.getLicenseType());
        return R.ok(license);
    }

    @ApiOperation("审批通过")
    @PutMapping("/{id}/approve")
    public R<Void> approve(@PathVariable Long id, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        licenseService.approve(id, userId);
        return R.ok();
    }

    @ApiOperation("撤销授权")
    @PutMapping("/{id}/revoke")
    public R<Void> revoke(@PathVariable Long id, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        licenseService.revoke(id, userId);
        return R.ok();
    }

    @ApiOperation("沙箱确认授权已支付")
    @PutMapping("/{id}/sandbox-paid")
    public R<Void> sandboxPaid(@PathVariable Long id, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        licenseService.confirmSandboxPaid(id, userId);
        return R.ok();
    }

    @ApiOperation("我发出的授权")
    @GetMapping("/granted")
    public R<Page<License>> granted(@RequestParam(defaultValue = "1") int page,
                                     @RequestParam(defaultValue = "10") int size,
                                     Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return R.ok(licenseService.getMyGranted(userId, page, size));
    }

    @ApiOperation("我获得的授权")
    @GetMapping("/received")
    public R<Page<License>> received(@RequestParam(defaultValue = "1") int page,
                                      @RequestParam(defaultValue = "10") int size,
                                      Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return R.ok(licenseService.getMyReceived(userId, page, size));
    }

    @ApiOperation("授权详情")
    @GetMapping("/{id}")
    public R<License> detail(@PathVariable Long id, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return R.ok(licenseService.getLicenseDetail(id, userId, isAdmin(auth)));
    }

    private boolean isAdmin(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
