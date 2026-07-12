package com.copyright.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.copyright.entity.Work;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 定时侵权扫描服务 —— 基础爬虫
 * 定期扫描指定目标网站，抓取图片并与已注册作品的哈希/pHash 比对
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InfringementScanService {

    private final WorkService workService;
    private final PHashService pHashService;

    /**
     * 每天凌晨2点执行一次侵权扫描
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void scheduledScan() {
        log.info("=== 定时侵权扫描开始 ===");
        try {
            List<ScanResult> results = scanAllWorks();
            log.info("=== 定时侵权扫描完成，发现 {} 条可疑记录 ===", results.size());
        } catch (Exception e) {
            log.error("定时侵权扫描异常", e);
        }
    }

    /**
     * 手动触发扫描（管理员接口可用）
     */
    public List<ScanResult> manualScan() {
        return scanAllWorks();
    }

    /**
     * 扫描指定 URL 页面中的图片，与所有已确权图片作品进行比对
     */
    public List<ScanResult> scanUrl(String targetUrl) {
        List<ScanResult> results = new ArrayList<>();
        try {
            List<String> imageUrls = extractImageUrls(targetUrl);
            if (imageUrls.isEmpty()) {
                log.info("扫描 {} 未发现图片", targetUrl);
                return results;
            }

            // 获取所有已确权的图片作品
            List<Work> imageWorks = workService.list(
                    new LambdaQueryWrapper<Work>()
                            .eq(Work::getStatus, 1)
                            .eq(Work::getWorkType, 1)
                            .isNotNull(Work::getFileHash));

            for (String imgUrl : imageUrls) {
                try {
                    byte[] imgData = downloadImage(imgUrl);
                    if (imgData == null) continue;

                    String imgHash = computeHash(imgData);
                    BufferedImage img = ImageIO.read(new java.io.ByteArrayInputStream(imgData));
                    String imgPHash = img != null ? pHashService.computePHash(img) : null;

                    for (Work work : imageWorks) {
                        boolean hashMatch = work.getFileHash().equalsIgnoreCase(imgHash);

                        int similarity = 0;
                        if (imgPHash != null && work.getAudioFingerprint() != null) {
                            similarity = pHashService.similarity(imgPHash, work.getAudioFingerprint());
                        }

                        if (hashMatch || similarity >= 90) {
                            ScanResult r = new ScanResult();
                            r.setWorkId(work.getId());
                            r.setWorkTitle(work.getTitle());
                            r.setSuspectUrl(imgUrl);
                            r.setSourcePage(targetUrl);
                            r.setHashMatch(hashMatch);
                            r.setSimilarity(similarity);
                            r.setScanTime(LocalDateTime.now());
                            results.add(r);
                            log.warn("发现可疑侵权: 作品[{}] {} -> {} (相似度={})",
                                    work.getId(), work.getTitle(), imgUrl, similarity);
                        }
                    }
                } catch (Exception e) {
                    log.debug("处理图片失败: {} => {}", imgUrl, e.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("扫描 URL 失败: {} => {}", targetUrl, e.getMessage());
        }
        return results;
    }

    // ============ 内部方法 ============

    private List<ScanResult> scanAllWorks() {
        // 扫描一组示例目标 URL（实际可从配置或数据库读取）
        List<String> targetUrls = Arrays.asList(
                "https://www.pexels.com/",
                "https://unsplash.com/",
                "https://pixabay.com/"
        );

        List<ScanResult> allResults = new ArrayList<>();
        for (String url : targetUrls) {
            try {
                allResults.addAll(scanUrl(url));
            } catch (Exception e) {
                log.warn("扫描目标 {} 失败: {}", url, e.getMessage());
            }
        }
        return allResults;
    }

    /**
     * 从页面 HTML 中提取图片 URL（基础正则提取）
     */
    private List<String> extractImageUrls(String pageUrl) {
        List<String> urls = new ArrayList<>();
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(pageUrl).openConnection();
            conn.setRequestProperty("User-Agent",
                    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(15000);

            if (conn.getResponseCode() != 200) return urls;

            InputStream is = conn.getInputStream();
            String html = new String(is.readAllBytes(), "UTF-8");
            is.close();

            // 简单正则提取 img src
            java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(
                    "<img[^>]+src=[\"']([^\"']+\\.(jpg|jpeg|png|gif|webp))[\"']",
                    java.util.regex.Pattern.CASE_INSENSITIVE);
            java.util.regex.Matcher matcher = pattern.matcher(html);

            int count = 0;
            while (matcher.find() && count < 20) { // 每页最多检查20张图
                String imgSrc = matcher.group(1);
                if (!imgSrc.startsWith("http")) {
                    if (imgSrc.startsWith("//")) {
                        imgSrc = "https:" + imgSrc;
                    } else {
                        imgSrc = pageUrl.replaceAll("/[^/]*$", "/") + imgSrc;
                    }
                }
                urls.add(imgSrc);
                count++;
            }
        } catch (Exception e) {
            log.debug("提取图片URL失败: {} => {}", pageUrl, e.getMessage());
        }
        return urls;
    }

    private byte[] downloadImage(String imageUrl) {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(imageUrl).openConnection();
            conn.setRequestProperty("User-Agent",
                    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(10000);

            if (conn.getResponseCode() != 200) return null;
            if (conn.getContentLength() > 10 * 1024 * 1024) return null; // 跳过>10MB

            return conn.getInputStream().readAllBytes();
        } catch (Exception e) {
            return null;
        }
    }

    private String computeHash(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(data);
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    // ============ 扫描结果 DTO ============

    @lombok.Data
    public static class ScanResult {
        private Long workId;
        private String workTitle;
        private String suspectUrl;
        private String sourcePage;
        private boolean hashMatch;
        private int similarity;
        private LocalDateTime scanTime;
    }
}
