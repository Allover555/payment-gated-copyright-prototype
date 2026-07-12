package com.copyright.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.copyright.common.BusinessException;
import com.copyright.entity.Infringement;
import com.copyright.entity.Work;
import com.copyright.mapper.InfringementMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InfringementService extends ServiceImpl<InfringementMapper, Infringement> {

    private final WorkService workService;
    private final PHashService pHashService;
    private final AudioFingerprintService audioFingerprintService;
    private static final Pattern SHA_256_PATTERN = Pattern.compile("^[a-f0-9]{64}$");
    private static final int SIMILARITY_THRESHOLD = 60; // 相似度阈值

    /**
     * 提交侵权举报（哈希比对）
     */
    public Infringement report(Long reporterId, String suspectHash) {
        String normalizedHash = normalizeHash(suspectHash);

        Infringement inf = new Infringement();
        inf.setReporterId(reporterId);
        inf.setSuspectHash(normalizedHash);
        inf.setStatus(0);

        Work match = findConfirmedWorkByHash(normalizedHash);

        if (match != null) {
            inf.setWorkId(match.getId());
            inf.setMatchResult(1); // 匹配
            fillMatchInfo(inf, match);
        } else {
            inf.setMatchResult(2); // 不匹配
            inf.setSimilarity(0);
        }

        save(inf);
        return inf;
    }

    /**
     * 管理员处理侵权
     */
    public void handle(Long id, Integer status) {
        Infringement inf = getById(id);
        if (inf == null) {
            throw new BusinessException("举报记录不存在");
        }
        if (status == null || status < 1 || status > 3) {
            throw new BusinessException("处理状态不合法");
        }
        inf.setStatus(status);
        updateById(inf);
    }

    /**
     * 我的举报记录
     */
    public Page<Infringement> getMyReports(Long userId, int page, int size) {
        Page<Infringement> result = page(new Page<>(page, size),
                new LambdaQueryWrapper<Infringement>()
                        .eq(Infringement::getReporterId, userId)
                        .orderByDesc(Infringement::getCreatedAt));
        enrichReports(result.getRecords());
        return result;
    }

    /**
     * 全部举报（管理员用）
     */
    public Page<Infringement> getAll(int page, int size) {
        Page<Infringement> result = page(new Page<>(page, size),
                new LambdaQueryWrapper<Infringement>()
                        .orderByDesc(Infringement::getCreatedAt));
        enrichReports(result.getRecords());
        return result;
    }

    /**
     * 举报详情
     */
    public Infringement getDetail(Long id) {
        Infringement inf = getById(id);
        if (inf == null) {
            throw new BusinessException("举报记录不存在");
        }
        enrichReport(inf);
        return inf;
    }

    private String normalizeHash(String hash) {
        String normalized = hash == null ? "" : hash.trim().toLowerCase();
        if (!SHA_256_PATTERN.matcher(normalized).matches()) {
            throw new BusinessException("请输入 64 位十六进制 SHA-256 哈希值");
        }
        return normalized;
    }

    private Work findConfirmedWorkByHash(String hash) {
        return workService.getOne(new LambdaQueryWrapper<Work>()
                .eq(Work::getFileHash, hash)
                .eq(Work::getStatus, 1)
                .last("LIMIT 1"));
    }

    private void enrichReports(List<Infringement> reports) {
        if (reports == null || reports.isEmpty()) {
            return;
        }
        reports.forEach(this::enrichReport);
    }

    private void enrichReport(Infringement inf) {
        if (inf.getWorkId() == null) {
            inf.setSimilarity(0);
            return;
        }
        Work work = workService.getById(inf.getWorkId());
        fillMatchInfo(inf, work);
    }

    private void fillMatchInfo(Infringement inf, Work work) {
        if (work == null) {
            inf.setSimilarity(0);
            return;
        }
        inf.setMatchedWorkId(work.getId());
        inf.setMatchedTitle(work.getTitle());
        inf.setSimilarity(100);
    }

    /**
     * 上传图片进行感知哈希(pHash)相似度检测
     * 返回相似度超过阈值的已确权作品列表
     */
    public List<Map<String, Object>> detectByImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请上传图片文件");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new BusinessException("仅支持图片文件进行相似度检测");
        }

        // 计算上传图片的pHash
        String uploadPHash = pHashService.computePHash(file);
        if (uploadPHash == null) {
            throw new BusinessException("图片解析失败，请确保文件格式正确");
        }

        // 同时计算SHA-256检查精确匹配
        String sha256 = workService.calculateHash(file);

        // 查询所有已确权的图片作品
        List<Work> imageWorks = workService.list(
                new LambdaQueryWrapper<Work>()
                        .eq(Work::getStatus, 1)
                        .eq(Work::getWorkType, 1)
                        .isNotNull(Work::getPHash));

        List<Map<String, Object>> results = new ArrayList<>();

        // 检查精确匹配
        Work exactMatch = workService.getOne(
                new LambdaQueryWrapper<Work>()
                        .eq(Work::getFileHash, sha256)
                        .eq(Work::getStatus, 1)
                        .last("LIMIT 1"));
        if (exactMatch != null) {
            Map<String, Object> item = new HashMap<>();
            item.put("workId", exactMatch.getId());
            item.put("title", exactMatch.getTitle());
            item.put("similarity", 100);
            item.put("matchType", "精确匹配(SHA-256)");
            item.put("fileHash", exactMatch.getFileHash());
            results.add(item);
        }

        // pHash相似度比对
        for (Work w : imageWorks) {
            if (exactMatch != null && w.getId().equals(exactMatch.getId())) continue;

            int sim = pHashService.similarity(uploadPHash, w.getPHash());
            if (sim >= SIMILARITY_THRESHOLD) {
                Map<String, Object> item = new HashMap<>();
                item.put("workId", w.getId());
                item.put("title", w.getTitle());
                item.put("similarity", sim);
                item.put("matchType", "感知哈希(pHash)");
                item.put("fileHash", w.getFileHash());
                results.add(item);
            }
        }

        // 按相似度降序
        results.sort((a, b) -> (int) b.get("similarity") - (int) a.get("similarity"));

        return results;
    }

    /**
     * 上传音频进行指纹相似度检测
     */
    public List<Map<String, Object>> detectByAudio(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请上传音频文件");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("audio/")) {
            throw new BusinessException("仅支持音频文件进行相似度检测");
        }

        // 计算上传音频的指纹
        String uploadFingerprint = audioFingerprintService.computeFingerprint(file);
        if (uploadFingerprint == null) {
            throw new BusinessException("音频解析失败，请确保文件格式正确（支持WAV格式）");
        }

        // 同时计算SHA-256检查精确匹配
        String sha256 = workService.calculateHash(file);

        // 查询所有已确权的音频作品
        List<Work> audioWorks = workService.list(
                new LambdaQueryWrapper<Work>()
                        .eq(Work::getStatus, 1)
                        .eq(Work::getWorkType, 2)
                        .isNotNull(Work::getAudioFingerprint));

        List<Map<String, Object>> results = new ArrayList<>();

        // 检查精确匹配
        Work exactMatch = workService.getOne(
                new LambdaQueryWrapper<Work>()
                        .eq(Work::getFileHash, sha256)
                        .eq(Work::getStatus, 1)
                        .last("LIMIT 1"));
        if (exactMatch != null) {
            Map<String, Object> item = new HashMap<>();
            item.put("workId", exactMatch.getId());
            item.put("title", exactMatch.getTitle());
            item.put("similarity", 100);
            item.put("matchType", "精确匹配(SHA-256)");
            item.put("fileHash", exactMatch.getFileHash());
            results.add(item);
        }

        // 音频指纹相似度比对
        for (Work w : audioWorks) {
            if (exactMatch != null && w.getId().equals(exactMatch.getId())) continue;

            int sim = audioFingerprintService.similarity(uploadFingerprint, w.getAudioFingerprint());
            if (sim >= SIMILARITY_THRESHOLD) {
                Map<String, Object> item = new HashMap<>();
                item.put("workId", w.getId());
                item.put("title", w.getTitle());
                item.put("similarity", sim);
                item.put("matchType", "音频指纹");
                item.put("fileHash", w.getFileHash());
                results.add(item);
            }
        }

        // 按相似度降序
        results.sort((a, b) -> (int) b.get("similarity") - (int) a.get("similarity"));

        return results;
    }
}
