package com.copyright.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

/**
 * 感知哈希(pHash)服务
 * 用于图片相似度检测，即使图片被裁剪/缩放/压缩也能识别
 */
@Slf4j
@Service
public class PHashService {

    private static final int HASH_SIZE = 32; // DCT降维后的尺寸
    private static final int RESIZE = 32;    // 缩放目标尺寸

    /**
     * 计算图片的感知哈希值（64位十六进制字符串）
     */
    public String computePHash(MultipartFile file) {
        try (InputStream is = file.getInputStream()) {
            BufferedImage img = ImageIO.read(is);
            if (img == null) return null;
            return computePHash(img);
        } catch (IOException e) {
            log.warn("计算pHash失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 计算图片的感知哈希值
     */
    public String computePHash(BufferedImage original) {
        // 1. 缩放到32x32
        BufferedImage resized = resize(original, RESIZE, RESIZE);

        // 2. 转灰度
        double[][] grayPixels = toGray(resized);

        // 3. 计算DCT
        double[][] dct = applyDCT(grayPixels);

        // 4. 取左上角8x8区域（低频部分），排除[0][0]
        double total = 0;
        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 8; j++) {
                if (i == 0 && j == 0) continue;
                total += dct[i][j];
            }
        }
        double avg = total / 63.0;

        // 5. 生成64位哈希
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            int byteVal = 0;
            for (int j = 0; j < 8; j++) {
                if (dct[i][j] > avg) {
                    byteVal |= (1 << (7 - j));
                }
            }
            sb.append(String.format("%02x", byteVal));
        }
        return sb.toString();
    }

    /**
     * 计算两个pHash之间的汉明距离
     * 返回相似度百分比(0-100)
     */
    public int similarity(String hash1, String hash2) {
        if (hash1 == null || hash2 == null) return 0;
        if (hash1.length() != hash2.length()) return 0;

        int distance = hammingDistance(hash1, hash2);
        int totalBits = hash1.length() * 4; // 每个hex字符4位
        int similarity = (int) ((1.0 - (double) distance / totalBits) * 100);
        return Math.max(0, similarity);
    }

    /**
     * 计算汉明距离
     */
    public int hammingDistance(String hash1, String hash2) {
        if (hash1 == null || hash2 == null) return 64;
        int distance = 0;
        for (int i = 0; i < Math.min(hash1.length(), hash2.length()); i++) {
            int x = Character.digit(hash1.charAt(i), 16);
            int y = Character.digit(hash2.charAt(i), 16);
            int diff = x ^ y;
            while (diff != 0) {
                distance++;
                diff &= diff - 1;
            }
        }
        return distance;
    }

    private BufferedImage resize(BufferedImage src, int w, int h) {
        BufferedImage resized = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = resized.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return resized;
    }

    private double[][] toGray(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        double[][] gray = new double[h][w];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = img.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                gray[y][x] = 0.299 * r + 0.587 * g + 0.114 * b;
            }
        }
        return gray;
    }

    /**
     * 离散余弦变换(DCT)
     */
    private double[][] applyDCT(double[][] input) {
        int N = input.length;
        double[][] output = new double[N][N];
        for (int u = 0; u < N; u++) {
            for (int v = 0; v < N; v++) {
                double sum = 0;
                for (int i = 0; i < N; i++) {
                    for (int j = 0; j < N; j++) {
                        sum += input[i][j]
                                * Math.cos((2 * i + 1) * u * Math.PI / (2.0 * N))
                                * Math.cos((2 * j + 1) * v * Math.PI / (2.0 * N));
                    }
                }
                double cu = (u == 0) ? 1.0 / Math.sqrt(2) : 1.0;
                double cv = (v == 0) ? 1.0 / Math.sqrt(2) : 1.0;
                output[u][v] = 0.25 * cu * cv * sum;
            }
        }
        return output;
    }
}
