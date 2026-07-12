package com.copyright;

import com.copyright.service.PHashService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.security.MessageDigest;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 哈希与感知哈希纯单元测试（不依赖 Spring 上下文 / 数据库 / IPFS / 链）
 *
 * 覆盖：
 * - C12 重复哈希拦截的基础：SHA-256 对同一文件应返回稳定哈希
 * - C22 pHash 相似度检测：相似图汉明距离应低于阈值，不相似图应高于阈值
 *
 * 这两组用例是论文"侵权取证三位一体"章节的关键证据。
 */
class HashAndPHashUnitTest {

    private final PHashService pHashService = new PHashService();

    // ============================================================
    // SHA-256 基础测试（支撑 C12 重复哈希拦截）
    // ============================================================

    @Test
    @DisplayName("UT01-同一字节流计算的 SHA-256 哈希应稳定一致")
    void testSha256IsDeterministic() throws Exception {
        byte[] payload = "copyright-blockchain-platform-test-payload".getBytes("UTF-8");
        String h1 = sha256(payload);
        String h2 = sha256(payload);
        assertEquals(h1, h2, "同一字节流两次计算的 SHA-256 必须一致，否则重复哈希拦截失效");
        assertEquals(64, h1.length(), "SHA-256 哈希应为 64 位十六进制字符串");
    }

    @Test
    @DisplayName("UT02-不同字节流 SHA-256 必须不同（雪崩效应）")
    void testSha256AvalancheEffect() throws Exception {
        String a = sha256("hello-world".getBytes("UTF-8"));
        String b = sha256("hello-worle".getBytes("UTF-8")); // 仅尾字符不同
        assertNotEquals(a, b, "仅 1 个字符差异，SHA-256 必须显著不同");
    }

    @Test
    @DisplayName("UT03-重复哈希识别逻辑：判定字符串相等即可拦截二次存证")
    void testHashCollisionDetection() throws Exception {
        // 模拟两次上传同一文件
        String hashOfFirstUpload = sha256("the-cat-on-the-mat.png".getBytes("UTF-8"));
        String hashOfSecondUpload = sha256("the-cat-on-the-mat.png".getBytes("UTF-8"));
        assertTrue(hashOfFirstUpload.equals(hashOfSecondUpload),
                "WorkService.isHashRegistered 依赖该等价判断 —— 一旦不成立，C12 重复哈希拦截会全面失效");
    }

    // ============================================================
    // pHash 感知哈希测试（支撑 C22 图片相似度检测）
    // ============================================================

    @Test
    @DisplayName("UT04-同一图片 pHash 必须完全一致（稳定性）")
    void testPHashStability() {
        BufferedImage img = buildSolidGradientImage(128, 128, 12345L);
        String h1 = pHashService.computePHash(img);
        String h2 = pHashService.computePHash(img);
        assertNotNull(h1, "pHash 计算结果不应为 null");
        assertEquals(h1, h2, "同一图片 pHash 不一致 —— 感知哈希失去意义");
    }

    @Test
    @DisplayName("UT05-相似图片 pHash 汉明距离应较小、相似度 ≥ 75%")
    void testPHashSimilarImages() {
        // 用同一随机种子生成基础图，然后做轻微扰动（仿照"加水印 / 轻度压缩"场景）
        BufferedImage base = buildSolidGradientImage(128, 128, 7777L);
        BufferedImage tweaked = slightlyTweak(base);

        String hashBase = pHashService.computePHash(base);
        String hashTweaked = pHashService.computePHash(tweaked);

        int distance = pHashService.hammingDistance(hashBase, hashTweaked);
        int similarity = pHashService.similarity(hashBase, hashTweaked);

        System.out.println("[UT05] 相似图: 汉明距离=" + distance + ", 相似度=" + similarity + "%");
        assertTrue(distance <= 16,
                "相似图 pHash 汉明距离应较小，实测 " + distance + " 超出 16 (64 位)");
        assertTrue(similarity >= 75,
                "相似图相似度应 ≥ 75%，实测 " + similarity + "%");
    }

    @Test
    @DisplayName("UT06-完全不同的图片 pHash 应明显不同、相似度 ≤ 65%")
    void testPHashDifferentImages() {
        BufferedImage gradient = buildSolidGradientImage(128, 128, 1L);
        BufferedImage noise = buildRandomNoiseImage(128, 128, 99999L);

        String h1 = pHashService.computePHash(gradient);
        String h2 = pHashService.computePHash(noise);

        int distance = pHashService.hammingDistance(h1, h2);
        int similarity = pHashService.similarity(h1, h2);

        System.out.println("[UT06] 不同图: 汉明距离=" + distance + ", 相似度=" + similarity + "%");
        assertTrue(distance >= 16,
                "不同图 pHash 汉明距离应较大，实测 " + distance);
        assertTrue(similarity <= 65,
                "不同图相似度应 ≤ 65% 才能避免误判，实测 " + similarity + "%");
    }

    @Test
    @DisplayName("UT07-pHash 汉明距离满足对称性 d(a,b) == d(b,a)")
    void testHammingDistanceSymmetry() {
        BufferedImage a = buildSolidGradientImage(64, 64, 42L);
        BufferedImage b = buildRandomNoiseImage(64, 64, 84L);
        String ha = pHashService.computePHash(a);
        String hb = pHashService.computePHash(b);
        assertEquals(pHashService.hammingDistance(ha, hb), pHashService.hammingDistance(hb, ha),
                "汉明距离必须对称，否则比对结果不稳定");
    }

    // ============================================================
    // 辅助方法
    // ============================================================

    private static String sha256(byte[] data) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] hash = md.digest(data);
        StringBuilder sb = new StringBuilder();
        for (byte b : hash) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    /** 生成一张稳定的渐变色图（同一种子结果相同）—— 模拟典型摄影类作品 */
    private static BufferedImage buildSolidGradientImage(int w, int h, long seed) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Random r = new Random(seed);
        int base = r.nextInt(255);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rr = (base + x) & 0xFF;
                int gg = (base + y) & 0xFF;
                int bb = (base + x + y) & 0xFF;
                img.setRGB(x, y, new Color(rr, gg, bb).getRGB());
            }
        }
        return img;
    }

    /** 生成一张高熵噪声图（与渐变图差异极大） */
    private static BufferedImage buildRandomNoiseImage(int w, int h, long seed) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Random r = new Random(seed);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                img.setRGB(x, y, new Color(r.nextInt(256), r.nextInt(256), r.nextInt(256)).getRGB());
            }
        }
        return img;
    }

    /**
     * 对图片做轻微扰动：仅在 3% 区域加上小水印矩形，整体视觉感知几乎不变。
     * 用于模拟"加水印 / 截屏 / 轻度压缩"等盗用场景。
     */
    private static BufferedImage slightlyTweak(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage copy = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = copy.createGraphics();
        g.drawImage(src, 0, 0, null);
        // 在右下角加一个 8x4 像素的小水印，模拟轻微改动
        g.setColor(new Color(255, 255, 255, 90));
        g.fillRect(w - 10, h - 6, 8, 4);
        g.dispose();
        return copy;
    }
}
