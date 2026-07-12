package com.copyright.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.copyright.common.BusinessException;
import com.copyright.entity.License;
import com.copyright.entity.Transfer;
import com.copyright.entity.Work;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WorkAccessService {

    private final WorkService workService;
    private final LicenseService licenseService;
    private final TransferService transferService;

    public Work requireWork(Long workId) {
        Work work = workService.getById(workId);
        if (work == null) {
            throw new BusinessException("作品不存在");
        }
        return work;
    }

    public boolean canDownloadProtectedArtifacts(Long workId, Long userId, boolean admin) {
        Work work = requireWork(workId);
        return admin
                || isCurrentOwner(work, userId)
                || hasActiveLicense(workId, userId)
                || hasLatestCompletedReceivedTransfer(workId, userId);
    }

    public Work enrichDownloadAccess(Work work, Long userId, boolean admin) {
        boolean owner = isCurrentOwner(work, userId);
        boolean activeLicense = hasActiveLicense(work.getId(), userId);
        boolean receivedTransfer = hasLatestCompletedReceivedTransfer(work.getId(), userId);
        boolean canDownload = admin || owner || activeLicense || receivedTransfer;

        work.setCurrentOwner(owner);
        work.setHasActiveLicense(activeLicense);
        work.setHasReceivedTransfer(receivedTransfer);
        work.setCanDownloadSource(canDownload);
        work.setCanDownloadCertificate(canDownload);
        work.setCanDownloadEvidencePackage(canDownload);
        work.setCanDownloadArtifacts(canDownload);
        return work;
    }

    private boolean isCurrentOwner(Work work, Long userId) {
        return work != null && userId != null && work.getUserId() != null && work.getUserId().equals(userId);
    }

    private boolean hasActiveLicense(Long workId, Long userId) {
        if (workId == null || userId == null) {
            return false;
        }
        return licenseService.count(new LambdaQueryWrapper<License>()
                .eq(License::getWorkId, workId)
                .eq(License::getLicenseeId, userId)
                .eq(License::getStatus, 1)) > 0;
    }

    private boolean hasLatestCompletedReceivedTransfer(Long workId, Long userId) {
        if (workId == null || userId == null) {
            return false;
        }
        Transfer latestCompletedTransfer = transferService.getOne(new LambdaQueryWrapper<Transfer>()
                .eq(Transfer::getWorkId, workId)
                .eq(Transfer::getStatus, 2)
                .orderByDesc(Transfer::getId)
                .last("LIMIT 1"));
        return latestCompletedTransfer != null && userId.equals(latestCompletedTransfer.getBuyerId());
    }
}
