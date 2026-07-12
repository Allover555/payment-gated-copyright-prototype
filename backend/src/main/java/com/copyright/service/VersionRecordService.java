package com.copyright.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.copyright.common.BusinessException;
import com.copyright.entity.VersionRecord;
import com.copyright.entity.Work;
import com.copyright.mapper.VersionRecordMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class VersionRecordService extends ServiceImpl<VersionRecordMapper, VersionRecord> {

    private final WorkService workService;
    private final BlockchainService blockchainService;
    private final IpfsService ipfsService;

    /**
     * 添加版本记录
     *
     * 流程：
     *   1) 本地落库版本记录（version_no 顺序递增）；
     *   2) 调链 VersionRecord.addVersion(workHash, fileHash, ipfsCid, source)；
     *   3) 拿到 {txHash, blockNumber} 后回写并 updateById，让前端/证据包
     *      能在版本演进区呈现完整链上凭证。
     *   4) 链上失败不影响本地结果，仅记录日志，保证插件端体验。
     */
    public VersionRecord addVersion(Long workId, String fileHash, String ipfsCid,
                                     String description, String source, MultipartFile file) {
        Work work = workService.getById(workId);
        if (work == null) throw new BusinessException("作品不存在");

        // 如果携带文件且无 ipfsCid，自动上传 IPFS
        if (file != null && !file.isEmpty() && (ipfsCid == null || ipfsCid.isEmpty())) {
            try {
                ipfsCid = ipfsService.uploadFile(file);
                log.info("版本文件已上传 IPFS: workId={}, cid={}", workId, ipfsCid);
            } catch (Exception e) {
                log.warn("版本文件上传 IPFS 失败 workId={}: {}", workId, e.getMessage());
            }
        }

        // 保存原始作品哈希，用于链上关联（更新 Work 前取值）
        String originalWorkHash = work.getFileHash();

        // 计算版本号
        long versionCount = count(new LambdaQueryWrapper<VersionRecord>()
                .eq(VersionRecord::getWorkId, workId));
        int versionNo = (int) versionCount + 1;

        VersionRecord record = new VersionRecord();
        record.setWorkId(workId);
        record.setVersionNo(versionNo);
        record.setFileHash(fileHash);
        record.setIpfsCid(ipfsCid);
        record.setDescription(description);
        record.setSource(source);
        save(record);

        // 同步更新 Work 的 fileHash / ipfsCid 为最新版本，让前端展示最新文件
        boolean workDirty = false;
        if (fileHash != null && !fileHash.equals(work.getFileHash())) {
            work.setFileHash(fileHash);
            workDirty = true;
        }
        if (ipfsCid != null && !ipfsCid.isEmpty() && !ipfsCid.equals(work.getIpfsCid())) {
            work.setIpfsCid(ipfsCid);
            workDirty = true;
        }
        if (workDirty) {
            workService.updateById(work);
            log.info("Work#{} 已同步最新版本文件: fileHash={}, ipfsCid={}", workId, fileHash, ipfsCid);
        }

        // 链上调用 VersionRecord.addVersion()，并将结果回写本地记录
        try {
            BlockchainService.ChainResult chain = blockchainService.addVersionOnChain(
                    originalWorkHash, fileHash,
                    ipfsCid != null ? ipfsCid : "", source);
            if (chain != null && chain.getTransactionHash() != null) {
                record.setTxHash(chain.getTransactionHash());
                record.setBlockNumber(chain.getBlockNumber());
                updateById(record);

                // 同步更新 Work 的链上信息为最新版本的交易凭证
                work.setTxHash(chain.getTransactionHash());
                work.setBlockNumber(chain.getBlockNumber());
                work.setChainTime(java.time.LocalDateTime.now());
                workService.updateById(work);

                log.info("版本 #{} 上链成功 workId={} txHash={} block={}",
                        versionNo, workId, chain.getTransactionHash(), chain.getBlockNumber());
            } else {
                log.warn("版本 #{} 上链返回空 ChainResult，仅保留本地记录 workId={}",
                        versionNo, workId);
            }
        } catch (Exception e) {
            // 链上调用失败不影响本地记录
            log.warn("版本 #{} 上链失败（本地记录已保留） workId={} reason={}",
                    versionNo, workId, e.getMessage());
        }
        return record;
    }

    /**
     * 获取作品的版本历史
     */
    public List<VersionRecord> getVersionHistory(Long workId) {
        return list(new LambdaQueryWrapper<VersionRecord>()
                .eq(VersionRecord::getWorkId, workId)
                .orderByAsc(VersionRecord::getVersionNo));
    }
}
