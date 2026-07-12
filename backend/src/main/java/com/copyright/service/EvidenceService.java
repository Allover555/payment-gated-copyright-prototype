package com.copyright.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.copyright.entity.Evidence;
import com.copyright.mapper.EvidenceMapper;
import com.microsoft.playwright.*;
import com.microsoft.playwright.options.ScreenshotType;
import com.microsoft.playwright.options.WaitUntilState;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * 网页取证服务 —— Playwright截图 + 源码保存 + 哈希上链
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EvidenceService {

    private final EvidenceMapper evidenceMapper;
    private final BlockchainService blockchainService;

    @Value("${ipfs.api-url}")
    private String ipfsApiUrl;

    @Value("${file.upload-dir:./uploads}")
    private String uploadDir;

    private final RestTemplate restTemplate = new RestTemplate();

    private Playwright playwright;
    private Browser browser;

    @PostConstruct
    public void init() {
        try {
            playwright = Playwright.create();
            browser = playwright.chromium().launch(new BrowserType.LaunchOptions()
                    .setHeadless(true)
                    .setArgs(List.of("--no-sandbox", "--disable-gpu")));
            log.info("Playwright浏览器初始化成功");
        } catch (Exception e) {
            log.warn("Playwright初始化失败（取证功能不可用）: {}", e.getMessage());
        }
    }

    @PreDestroy
    public void destroy() {
        if (browser != null) browser.close();
        if (playwright != null) playwright.close();
    }

    /**
     * 执行网页取证
     */
    public Evidence captureWebPage(Long userId, String targetUrl) {
        Evidence evidence = new Evidence();
        evidence.setUserId(userId);
        evidence.setTargetUrl(targetUrl);
        evidence.setEvidenceTime(LocalDateTime.now());
        evidence.setStatus(0);
        evidenceMapper.insert(evidence);

        try {
            if (browser == null) {
                throw new RuntimeException("Playwright浏览器未初始化，请先安装Chromium");
            }

            // 1. 打开页面并截图
            BrowserContext context = browser.newContext(new Browser.NewContextOptions()
                    .setViewportSize(1920, 1080)
                    .setLocale("zh-CN"));
            Page page = context.newPage();
            page.navigate(targetUrl, new Page.NavigateOptions()
                    .setTimeout(30000)
                    .setWaitUntil(WaitUntilState.NETWORKIDLE));

            // 获取页面标题
            String pageTitle = page.title();
            evidence.setPageTitle(pageTitle);

            // 2. 全页截图
            byte[] screenshot = page.screenshot(new Page.ScreenshotOptions()
                    .setFullPage(true)
                    .setType(ScreenshotType.PNG));

            // 3. 获取页面源码
            String pageSource = page.content();
            byte[] sourceBytes = pageSource.getBytes(StandardCharsets.UTF_8);

            context.close();

            // 4. 保存到本地
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            Path evidenceDir = Paths.get(uploadDir, "evidence", String.valueOf(evidence.getId()));
            Files.createDirectories(evidenceDir);

            Path screenshotFile = evidenceDir.resolve("screenshot_" + timestamp + ".png");
            Path sourceFile = evidenceDir.resolve("source_" + timestamp + ".html");
            Files.write(screenshotFile, screenshot);
            Files.write(sourceFile, sourceBytes);

            evidence.setScreenshotPath(screenshotFile.toString());
            evidence.setSourcePath(sourceFile.toString());

            // 5. 计算哈希
            String screenshotHash = sha256Hex(screenshot);
            String sourceHash = sha256Hex(sourceBytes);
            String evidenceHash = sha256Hex(
                    (screenshotHash + sourceHash + evidence.getEvidenceTime().toString()).getBytes(StandardCharsets.UTF_8));

            evidence.setScreenshotHash(screenshotHash);
            evidence.setSourceHash(sourceHash);
            evidence.setEvidenceHash(evidenceHash);

            // 6. 上传截图到IPFS
            String ipfsCid = uploadToIpfs(screenshot, "evidence_" + evidence.getId() + ".png");
            evidence.setIpfsCid(ipfsCid);

            // 7. 证据哈希上链（复用CopyrightRegistry的register方法，用特殊标记）
            BlockchainService.ChainResult chainResult = blockchainService.registerCopyright(
                    evidenceHash,
                    "evidence:" + userId,
                    ipfsCid != null ? ipfsCid : "",
                    "WebEvidence:" + targetUrl,
                    0  // workType=0 表示取证记录
            );

            if (chainResult != null) {
                evidence.setTxHash(chainResult.getTransactionHash());
                evidence.setBlockNumber(chainResult.getBlockNumber());
            }

            evidence.setStatus(1);
            log.info("网页取证成功: url={}, hash={}", targetUrl, evidenceHash);

        } catch (Exception e) {
            log.error("网页取证失败: url={}, error={}", targetUrl, e.getMessage());
            evidence.setStatus(2);
            evidence.setFailReason(e.getMessage());
        }

        evidenceMapper.updateById(evidence);
        return evidence;
    }

    /**
     * 查询用户的取证记录
     */
    public List<Evidence> getMyEvidence(Long userId) {
        return evidenceMapper.selectList(
                new LambdaQueryWrapper<Evidence>()
                        .eq(Evidence::getUserId, userId)
                        .orderByDesc(Evidence::getCreatedAt));
    }

    /**
     * 获取取证详情
     */
    public Evidence getDetail(Long id) {
        return evidenceMapper.selectById(id);
    }

    private String uploadToIpfs(byte[] data, String filename) {
        try {
            String url = ipfsApiUrl + "/api/v0/add";
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            ByteArrayResource resource = new ByteArrayResource(data) {
                @Override
                public String getFilename() {
                    return filename;
                }
            };

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", resource);
            HttpEntity<MultiValueMap<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<Map> resp = restTemplate.postForEntity(url, entity, Map.class);

            if (resp.getBody() != null && resp.getBody().containsKey("Hash")) {
                return (String) resp.getBody().get("Hash");
            }
            return null;
        } catch (Exception e) {
            log.warn("IPFS上传失败: {}", e.getMessage());
            return null;
        }
    }

    private String sha256Hex(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(data);
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("SHA-256计算失败", e);
        }
    }
}
