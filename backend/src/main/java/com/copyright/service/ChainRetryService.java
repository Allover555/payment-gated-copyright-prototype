package com.copyright.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.copyright.entity.Work;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 链上存证补偿服务 —— 定时重试链上失败的存证记录
 * 解决 DB 事务与链上交易的最终一致性问题
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChainRetryService {

    private final WorkService workService;
    private final BlockchainService blockchainService;

    private static final int MAX_RETRY = 5;

    /**
     * 每5分钟扫描未上链的作品记录，进行补偿重试
     */
    @Scheduled(fixedDelay = 300_000, initialDelay = 60_000)
    public void retryPendingChainTasks() {
        // 查询 status=0（待确权）且创建时间超过1分钟的记录
        List<Work> pendingWorks = workService.list(
                new LambdaQueryWrapper<Work>()
                        .eq(Work::getStatus, 0)
                        .isNull(Work::getTxHash)
                        .lt(Work::getCreatedAt, LocalDateTime.now().minusMinutes(1))
                        .last("LIMIT 20"));

        if (pendingWorks.isEmpty()) return;

        log.info("链上补偿：发现 {} 条待重试记录", pendingWorks.size());

        for (Work work : pendingWorks) {
            int retryCount = work.getRetryCount() != null ? work.getRetryCount() : 0;
            if (retryCount >= MAX_RETRY) {
                // 超过最大重试次数，标记为失败
                work.setStatus(-1);
                workService.updateById(work);
                log.warn("链上补偿：作品ID={} 超过最大重试次数，标记失败", work.getId());
                continue;
            }

            try {
                String authorDid = "did:weid:" + work.getUserId();
                BlockchainService.ChainResult result = blockchainService.registerCopyright(
                        work.getFileHash(), authorDid,
                        work.getIpfsCid() != null ? work.getIpfsCid() : "",
                        work.getTitle(), work.getWorkType());

                if (result != null && result.getTransactionHash() != null) {
                    work.setTxHash(result.getTransactionHash());
                    work.setBlockNumber(result.getBlockNumber());
                    work.setChainTime(LocalDateTime.now());
                    work.setStatus(1);
                    work.setRetryCount(retryCount + 1);
                    workService.updateById(work);
                    log.info("链上补偿成功：作品ID={}, txHash={}", work.getId(), result.getTransactionHash());
                } else {
                    work.setRetryCount(retryCount + 1);
                    workService.updateById(work);
                    log.warn("链上补偿失败（无交易哈希）：作品ID={}, 重试次数={}", work.getId(), retryCount + 1);
                }
            } catch (Exception e) {
                work.setRetryCount(retryCount + 1);
                workService.updateById(work);
                log.error("链上补偿异常：作品ID={}, 重试次数={}", work.getId(), retryCount + 1, e);
            }
        }
    }

    /**
     * 手动触发补偿（管理员接口可用）
     */
    public int manualRetry() {
        retryPendingChainTasks();
        return (int) workService.count(
                new LambdaQueryWrapper<Work>()
                        .eq(Work::getStatus, 0)
                        .isNull(Work::getTxHash));
    }
}
