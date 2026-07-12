package com.copyright.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.copyright.common.BusinessException;
import com.copyright.common.R;
import com.copyright.entity.*;
import com.copyright.service.*;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Api(tags = "管理员接口")
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;
    private final WorkService workService;
    private final InfringementService infringementService;
    private final LicenseService licenseService;
    private final TransferService transferService;
    private final BlockchainService blockchainService;
    private final DidCredentialService didCredentialService;

    // ========== 用户管理 ==========

    @ApiOperation("用户列表")
    @GetMapping("/users")
    public R<Page<SysUser>> userList(@RequestParam(defaultValue = "1") int page,
                                      @RequestParam(defaultValue = "10") int size) {
        return R.ok(userService.listUsers(page, size));
    }

    @ApiOperation("启用/禁用用户")
    @PutMapping("/users/{id}/toggle")
    public R<Void> toggleUser(@PathVariable Long id) {
        userService.toggleStatus(id);
        return R.ok();
    }

    // ========== 作品管理 ==========

    @ApiOperation("全部作品列表")
    @GetMapping("/works")
    public R<Page<Work>> allWorks(@RequestParam(defaultValue = "1") int page,
                                   @RequestParam(defaultValue = "10") int size) {
        Page<Work> result = workService.page(new Page<>(page, size),
                new LambdaQueryWrapper<Work>().orderByDesc(Work::getCreatedAt));
        return R.ok(result);
    }

    @ApiOperation("审核作品（确权）")
    @PutMapping("/works/{id}/approve")
    public R<Void> approveWork(@PathVariable Long id) {
        Work work = workService.getById(id);
        if (work == null) throw new BusinessException("作品不存在");
        if (work.getStatus() != null && work.getStatus() == 2) {
            throw new BusinessException("已下架作品不可审核");
        }
        if (work.getStatus() != null && work.getStatus() == 1 && work.getTxHash() != null) {
            return R.ok();
        }
        // 链上存证：使用真实 W3C DID（与 WorkController.upload 保持一致）
        try {
            String authorDid = didCredentialService.getOrCreateDid(work.getUserId());
            BlockchainService.ChainResult cr = blockchainService.registerCopyright(
                    work.getFileHash(), authorDid,
                    work.getIpfsCid() != null ? work.getIpfsCid() : "",
                    work.getTitle(), work.getWorkType());
            if (cr != null && cr.getTransactionHash() != null) {
                work.setTxHash(cr.getTransactionHash());
                work.setBlockNumber(cr.getBlockNumber());
                work.setChainTime(java.time.LocalDateTime.now());
            }
        } catch (Exception e) {
            // 链上存证失败不影响本地状态
        }
        work.setStatus(1); // 已确权
        workService.updateById(work);
        return R.ok();
    }

    @ApiOperation("下架作品")
    @PutMapping("/works/{id}/remove")
    public R<Void> removeWork(@PathVariable Long id) {
        Work work = workService.getById(id);
        if (work == null) throw new BusinessException("作品不存在");
        work.setStatus(2); // 已下架
        workService.updateById(work);
        return R.ok();
    }

    // ========== 侵权管理 ==========

    @ApiOperation("全部侵权举报")
    @GetMapping("/infringements")
    public R<Page<Infringement>> allInfringements(@RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "10") int size) {
        return R.ok(infringementService.getAll(page, size));
    }

    @ApiOperation("处理侵权举报")
    @PutMapping("/infringements/{id}/handle")
    public R<Void> handleInfringement(@PathVariable Long id,
                                       @RequestParam Integer status) {
        infringementService.handle(id, status);
        return R.ok();
    }

    // ========== 授权管理 ==========

    @ApiOperation("全部授权记录")
    @GetMapping("/licenses")
    public R<Page<License>> allLicenses(@RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "10") int size) {
        Page<License> result = licenseService.page(new Page<>(page, size),
                new LambdaQueryWrapper<License>().orderByDesc(License::getCreatedAt));
        return R.ok(result);
    }

    @ApiOperation("补链：修复未上链的授权记录")
    @PostMapping("/licenses/repair-chain")
    public R<String> repairLicenseChain() {
        int fixed = licenseService.repairOnChain();
        return R.ok("补链完成，修复 " + fixed + " 条记录");
    }

    // ========== 转让管理 ==========

    @ApiOperation("全部转让记录")
    @GetMapping("/transfers")
    public R<Page<Transfer>> allTransfers(@RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "10") int size) {
        return R.ok(transferService.getAllTransfers(page, size));
    }
}
