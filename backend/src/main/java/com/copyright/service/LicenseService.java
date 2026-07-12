package com.copyright.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.copyright.common.BusinessException;
import com.copyright.entity.License;
import com.copyright.entity.SysUser;
import com.copyright.entity.Work;
import com.copyright.mapper.LicenseMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class LicenseService extends ServiceImpl<LicenseMapper, License> {

    private final WorkService workService;
    private final BlockchainService blockchainService;
    private final UserService userService;

    /**
     * 创建授权（创作者主动发起）
     */
    public License createLicense(Long workId, Long licensorId, Long licenseeId,
                                  Integer licenseType, Integer maxUses,
                                  String startDate, String endDate, java.math.BigDecimal price) {
        Work work = workService.getById(workId);
        if (work == null) throw new BusinessException("作品不存在");
        if (work.getStatus() != 1) throw new BusinessException("作品未确权，无法授权");
        if (!work.getUserId().equals(licensorId)) throw new BusinessException("只有版权人才能授权");

        License license = new License();
        license.setWorkId(workId);
        license.setLicensorId(licensorId);
        license.setLicenseeId(licenseeId);
        license.setLicenseType(licenseType);
        license.setMaxUses(maxUses);
        if (startDate != null) license.setStartDate(java.time.LocalDate.parse(startDate));
        if (endDate != null) license.setEndDate(java.time.LocalDate.parse(endDate));
        license.setPrice(price);
        license.setStatus(0); // 待审批
        save(license);

        // 链上创建授权记录
        recordLicenseOnChain(license, work);

        return license;
    }

    /**
     * 审批通过
     */
    public void approve(Long id, Long licensorId) {
        License license = getById(id);
        if (license == null) throw new BusinessException("授权记录不存在");
        if (!license.getLicensorId().equals(licensorId)) throw new BusinessException("无权操作");
        if (license.getStatus() != 0) throw new BusinessException("当前状态不可审批");
        license.setStatus(1);

        // 链上审批 + 回写txHash
        try {
            BlockchainService.ChainResult result = blockchainService.approveLicenseOnChain(id);
            if (result != null && result.getTransactionHash() != null) {
                license.setTxHash(result.getTransactionHash());
            }
        } catch (Exception e) {
            log.warn("链上审批授权失败: {}", e.getMessage());
        }
        updateById(license);
    }

    /**
     * 撤销授权
     */
    public void revoke(Long id, Long licensorId) {
        License license = getById(id);
        if (license == null) throw new BusinessException("授权记录不存在");
        if (!license.getLicensorId().equals(licensorId)) throw new BusinessException("无权操作");
        if (license.getStatus() != 1) throw new BusinessException("当前状态不可撤销");
        license.setStatus(3);

        // 链上撤销 + 回写txHash
        try {
            BlockchainService.ChainResult result = blockchainService.revokeLicenseOnChain(id);
            if (result != null && result.getTransactionHash() != null) {
                license.setTxHash(result.getTransactionHash());
            }
        } catch (Exception e) {
            log.warn("链上撤销授权失败: {}", e.getMessage());
        }
        updateById(license);
    }

    /**
     * 我发出的授权
     */
    public Page<License> getMyGranted(Long userId, int page, int size) {
        return page(new Page<>(page, size),
                new LambdaQueryWrapper<License>()
                        .eq(License::getLicensorId, userId)
                        .orderByDesc(License::getCreatedAt));
    }

    /**
     * 我获得的授权
     */
    public Page<License> getMyReceived(Long userId, int page, int size) {
        return page(new Page<>(page, size),
                new LambdaQueryWrapper<License>()
                        .eq(License::getLicenseeId, userId)
                        .orderByDesc(License::getCreatedAt));
    }

    public License getLicenseDetail(Long id, Long userId, boolean admin) {
        License license = getById(id);
        if (license == null) {
            return null;
        }
        if (!admin && !license.getLicensorId().equals(userId) && !license.getLicenseeId().equals(userId)) {
            throw new BusinessException("无权查看该授权记录");
        }
        return license;
    }

    /**
     * 使用者主动申请授权（付费/免费）
     */
    public License applyLicense(Long workId, Long applicantId, Integer licenseType) {
        Work work = workService.getById(workId);
        if (work == null) throw new BusinessException("作品不存在");
        if (work.getStatus() != 1) throw new BusinessException("作品未确权，无法授权");
        if (work.getUserId().equals(applicantId)) throw new BusinessException("不能对自己的作品申请授权");

        License license = new License();
        license.setWorkId(workId);
        license.setLicensorId(work.getUserId());
        license.setLicenseeId(applicantId);
        license.setLicenseType(licenseType != null ? licenseType : 2); // 默认非独占
        license.setStartDate(java.time.LocalDate.now());

        BigDecimal price = work.getLicensePrice();
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            // 免费授权，直接生效
            license.setPrice(BigDecimal.ZERO);
            license.setStatus(1); // 生效
        } else {
            // 付费授权，待支付
            license.setPrice(price);
            license.setStatus(4); // 4-待支付
        }
        save(license);

        // 链上创建授权记录
        recordLicenseOnChain(license, work);

        // 免费授权直接审批生效
        if (license.getStatus() == 1) {
            try {
                BlockchainService.ChainResult approveResult = blockchainService.approveLicenseOnChain(license.getId());
                if (approveResult != null && approveResult.getTransactionHash() != null) {
                    license.setTxHash(approveResult.getTransactionHash());
                    updateById(license);
                }
            } catch (Exception e) {
                log.warn("链上审批免费授权失败: {}", e.getMessage());
            }
        }
        return license;
    }

    /**
     * 授权支付成功回调
     */
    public void markLicensePaid(Long licenseId, String tradeNo) {
        License license = getById(licenseId);
        if (license == null) return;
        if (license.getStatus() == 1) return; // 已生效
        license.setStatus(1); // 生效
        updateById(license);

        // 链上审批 + 回写txHash
        try {
            BlockchainService.ChainResult result = blockchainService.approveLicenseOnChain(licenseId);
            if (result != null && result.getTransactionHash() != null) {
                license.setTxHash(result.getTransactionHash());
                updateById(license);
            }
        } catch (Exception e) {
            log.warn("链上审批付费授权失败: {}", e.getMessage());
        }
    }

    /**
     * 沙箱演示兜底：支付宝沙箱已显示付款但无法回跳/通知时，由被授权方手动确认本地授权。
     */
    public void confirmSandboxPaid(Long licenseId, Long licenseeId) {
        License license = getById(licenseId);
        if (license == null) throw new BusinessException("授权记录不存在");
        if (!license.getLicenseeId().equals(licenseeId)) throw new BusinessException("只有被授权方可以确认支付");
        if (license.getStatus() == 1) return;
        if (license.getStatus() != 4) throw new BusinessException("当前授权状态不可支付");

        markLicensePaid(licenseId, "SANDBOX_MANUAL_" + licenseId + "_" + System.currentTimeMillis());
    }

    /**
     * 链上创建授权记录（createLicense）并回写txHash
     */
    private void recordLicenseOnChain(License license, Work work) {
        try {
            String fileHash = work.getFileHash();
            String licensorDid = buildDid(license.getLicensorId());
            String licenseeDid = buildDid(license.getLicenseeId());
            int licenseType = license.getLicenseType() != null ? license.getLicenseType() : 2;
            long maxUses = license.getMaxUses() != null ? license.getMaxUses() : 0;
            long startTs = license.getStartDate() != null
                    ? license.getStartDate().atStartOfDay().toEpochSecond(java.time.ZoneOffset.UTC) : 0;
            long endTs = license.getEndDate() != null
                    ? license.getEndDate().atStartOfDay().toEpochSecond(java.time.ZoneOffset.UTC) : 0;

            BlockchainService.ChainResult result = blockchainService.createLicenseOnChain(
                    fileHash, licensorDid, licenseeDid, licenseType, maxUses, startTs, endTs);

            if (result != null && result.getTransactionHash() != null) {
                license.setTxHash(result.getTransactionHash());
                updateById(license);
                log.info("授权上链成功: licenseId={}, txHash={}", license.getId(), result.getTransactionHash());
            }
        } catch (Exception e) {
            log.warn("授权上链失败: licenseId={}, error={}", license.getId(), e.getMessage());
        }
    }

    /**
     * 补链：对已生效但未上链的旧授权记录进行上链
     */
    public int repairOnChain() {
        java.util.List<License> needRepair = list(new LambdaQueryWrapper<License>()
                .isNull(License::getTxHash)
                .in(License::getStatus, 1, 3)); // 生效或已撤销的
        int fixed = 0;
        for (License license : needRepair) {
            Work work = workService.getById(license.getWorkId());
            if (work == null || work.getFileHash() == null) continue;
            recordLicenseOnChain(license, work);
            // 如果是已生效状态，再调 approve
            if (license.getStatus() == 1 && license.getTxHash() != null) {
                try {
                    BlockchainService.ChainResult approveResult = blockchainService.approveLicenseOnChain(license.getId());
                    if (approveResult != null && approveResult.getTransactionHash() != null) {
                        license.setTxHash(approveResult.getTransactionHash());
                        updateById(license);
                    }
                } catch (Exception e) {
                    log.warn("补链approve失败: licenseId={}", license.getId());
                }
            }
            if (license.getTxHash() != null) fixed++;
        }
        log.info("授权补链完成: 共{}条，成功{}条", needRepair.size(), fixed);
        return fixed;
    }

    /**
     * 构建DID字符串
     */
    private String buildDid(Long userId) {
        if (userId == null) return "did:weid:unknown";
        try {
            SysUser user = userService.getById(userId);
            if (user != null && user.getDid() != null && !user.getDid().isEmpty()) {
                return user.getDid();
            }
        } catch (Exception ignored) {}
        return "did:weid:" + userId;
    }
}
