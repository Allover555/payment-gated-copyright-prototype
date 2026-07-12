package com.copyright.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.copyright.common.BusinessException;
import com.copyright.entity.Work;
import com.copyright.mapper.WorkMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

@Service
@RequiredArgsConstructor
public class WorkService extends ServiceImpl<WorkMapper, Work> {

    /**
     * 计算文件SHA-256哈希
     */
    public String calculateHash(MultipartFile file) {
        try (InputStream is = file.getInputStream()) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            int read;
            while ((read = is.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
            }
            byte[] hashBytes = digest.digest();
            StringBuilder sb = new StringBuilder();
            for (byte b : hashBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (IOException | NoSuchAlgorithmException e) {
            throw new BusinessException("文件哈希计算失败");
        }
    }

    /**
     * 检查哈希是否已存在（防止重复存证）
     */
    public boolean isHashRegistered(String fileHash) {
        return count(new LambdaQueryWrapper<Work>().eq(Work::getFileHash, fileHash)) > 0;
    }

    /**
     * 分页查询用户作品
     */
    public Page<Work> getUserWorks(Long userId, int page, int size) {
        return page(new Page<>(page, size),
                new LambdaQueryWrapper<Work>()
                        .eq(Work::getUserId, userId)
                        .orderByDesc(Work::getCreatedAt));
    }

    /**
     * 分页查询所有已确权作品（支持关键词+类型筛选）
     */
    public Page<Work> getPublicWorks(int page, int size, String keyword, Integer workType) {
        LambdaQueryWrapper<Work> wrapper = new LambdaQueryWrapper<Work>()
                .eq(Work::getStatus, 1);
        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.and(w -> w.like(Work::getTitle, keyword.trim())
                    .or().like(Work::getDescription, keyword.trim()));
        }
        if (workType != null && workType > 0) {
            wrapper.eq(Work::getWorkType, workType);
        }
        wrapper.orderByDesc(Work::getCreatedAt);
        return page(new Page<>(page, size), wrapper);
    }
}
