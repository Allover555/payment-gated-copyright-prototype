package com.copyright.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.sound.sampled.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * 音频指纹服务 —— 基于频谱特征的音频相似度检测
 * 算法流程：音频→PCM→分帧→FFT→频带能量→二值指纹→相似度比对
 */
@Slf4j
@Service
public class AudioFingerprintService {

    private static final int SAMPLE_RATE = 11025;    // 降采样到11025Hz
    private static final int FRAME_SIZE = 1024;      // 每帧采样点数
    private static final int OVERLAP = 512;          // 帧重叠
    private static final int NUM_BANDS = 8;          // 频带数量
    private static final int FINGERPRINT_FRAMES = 128; // 指纹取前128帧

    /**
     * 计算音频指纹（返回十六进制字符串）
     */
    public String computeFingerprint(MultipartFile file) {
        try {
            byte[] pcmData = convertToPCM(file.getInputStream(), file.getContentType());
            if (pcmData == null || pcmData.length < FRAME_SIZE * 2) {
                log.warn("音频数据过短，无法计算指纹");
                return null;
            }
            return generateFingerprint(pcmData);
        } catch (Exception e) {
            log.warn("音频指纹计算失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 计算两个音频指纹之间的相似度 (0-100)
     */
    public int similarity(String fp1, String fp2) {
        if (fp1 == null || fp2 == null) return 0;
        if (fp1.equals(fp2)) return 100;

        byte[] b1 = hexToBytes(fp1);
        byte[] b2 = hexToBytes(fp2);
        if (b1 == null || b2 == null) return 0;

        int minLen = Math.min(b1.length, b2.length);
        int totalBits = minLen * 8;
        int matchBits = 0;

        for (int i = 0; i < minLen; i++) {
            int xor = (b1[i] ^ b2[i]) & 0xFF;
            matchBits += (8 - Integer.bitCount(xor));
        }

        return (int) ((double) matchBits / totalBits * 100);
    }

    /**
     * 将音频转换为单声道PCM (16bit, 11025Hz)
     */
    private byte[] convertToPCM(InputStream inputStream, String contentType) throws Exception {
        AudioInputStream originalStream;

        if (contentType != null && contentType.contains("wav")) {
            originalStream = AudioSystem.getAudioInputStream(new BufferedInputStream(inputStream));
        } else {
            // 对于非WAV格式，尝试通过AudioSystem自动解码
            try {
                originalStream = AudioSystem.getAudioInputStream(new BufferedInputStream(inputStream));
            } catch (UnsupportedAudioFileException e) {
                log.warn("不支持的音频格式，尝试作为RAW PCM处理: {}", e.getMessage());
                return inputStream.readAllBytes();
            }
        }

        // 目标格式：单声道 16bit 11025Hz PCM
        AudioFormat targetFormat = new AudioFormat(
                AudioFormat.Encoding.PCM_SIGNED,
                SAMPLE_RATE, 16, 1, 2, SAMPLE_RATE, false);

        AudioInputStream convertedStream;
        if (!originalStream.getFormat().matches(targetFormat)) {
            // 先转到PCM
            AudioFormat pcmFormat = new AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED,
                    originalStream.getFormat().getSampleRate(),
                    16,
                    originalStream.getFormat().getChannels(),
                    originalStream.getFormat().getChannels() * 2,
                    originalStream.getFormat().getSampleRate(),
                    false);

            AudioInputStream pcmStream = AudioSystem.getAudioInputStream(pcmFormat, originalStream);
            convertedStream = AudioSystem.getAudioInputStream(targetFormat, pcmStream);
        } else {
            convertedStream = originalStream;
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int read;
        while ((read = convertedStream.read(buffer)) != -1) {
            baos.write(buffer, 0, read);
        }
        convertedStream.close();
        return baos.toByteArray();
    }

    /**
     * 从PCM数据生成指纹
     */
    private String generateFingerprint(byte[] pcmData) {
        // 转换为double采样值
        double[] samples = pcmToDouble(pcmData);

        // 分帧并计算频带能量
        int step = FRAME_SIZE - OVERLAP;
        int numFrames = Math.min(FINGERPRINT_FRAMES, (samples.length - FRAME_SIZE) / step);
        if (numFrames <= 0) return null;

        double[][] bandEnergies = new double[numFrames][NUM_BANDS];

        for (int frame = 0; frame < numFrames; frame++) {
            int offset = frame * step;
            double[] frameData = new double[FRAME_SIZE];
            System.arraycopy(samples, offset, frameData, 0, FRAME_SIZE);

            // 加汉宁窗
            applyHanningWindow(frameData);

            // FFT
            double[] magnitude = computeFFTMagnitude(frameData);

            // 计算各频带能量
            bandEnergies[frame] = computeBandEnergies(magnitude);
        }

        // 生成二值指纹：相邻帧频带能量差异
        StringBuilder fingerprint = new StringBuilder();
        for (int frame = 1; frame < numFrames; frame++) {
            int bits = 0;
            for (int band = 0; band < NUM_BANDS; band++) {
                if (bandEnergies[frame][band] > bandEnergies[frame - 1][band]) {
                    bits |= (1 << band);
                }
            }
            fingerprint.append(String.format("%02x", bits));
        }

        // 如果指纹太短，补齐到标准长度
        while (fingerprint.length() < FINGERPRINT_FRAMES * 2) {
            fingerprint.append("00");
        }

        return fingerprint.substring(0, Math.min(fingerprint.length(), FINGERPRINT_FRAMES * 2));
    }

    private double[] pcmToDouble(byte[] pcmData) {
        int numSamples = pcmData.length / 2;
        double[] samples = new double[numSamples];
        ByteBuffer bb = ByteBuffer.wrap(pcmData).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < numSamples; i++) {
            samples[i] = bb.getShort() / 32768.0;
        }
        return samples;
    }

    private void applyHanningWindow(double[] frame) {
        int N = frame.length;
        for (int i = 0; i < N; i++) {
            frame[i] *= 0.5 * (1 - Math.cos(2 * Math.PI * i / (N - 1)));
        }
    }

    /**
     * 简化FFT - 计算幅度谱
     */
    private double[] computeFFTMagnitude(double[] frame) {
        int N = frame.length;
        double[] magnitude = new double[N / 2];

        for (int k = 0; k < N / 2; k++) {
            double real = 0, imag = 0;
            for (int n = 0; n < N; n++) {
                double angle = 2 * Math.PI * k * n / N;
                real += frame[n] * Math.cos(angle);
                imag -= frame[n] * Math.sin(angle);
            }
            magnitude[k] = Math.sqrt(real * real + imag * imag);
        }
        return magnitude;
    }

    /**
     * 计算对数频带能量
     */
    private double[] computeBandEnergies(double[] magnitude) {
        double[] energies = new double[NUM_BANDS];
        int halfN = magnitude.length;

        // 对数频率划分：低频更细，高频更粗
        double[] bandBounds = new double[NUM_BANDS + 1];
        for (int i = 0; i <= NUM_BANDS; i++) {
            bandBounds[i] = (int) (halfN * Math.pow(2.0, (double) i / NUM_BANDS - 1));
        }

        for (int band = 0; band < NUM_BANDS; band++) {
            int start = (int) bandBounds[band];
            int end = (int) bandBounds[band + 1];
            if (end <= start) end = start + 1;
            if (end > halfN) end = halfN;

            double energy = 0;
            for (int i = start; i < end; i++) {
                energy += magnitude[i] * magnitude[i];
            }
            energies[band] = Math.log1p(energy / (end - start));
        }
        return energies;
    }

    private byte[] hexToBytes(String hex) {
        try {
            int len = hex.length();
            byte[] data = new byte[len / 2];
            for (int i = 0; i < len; i += 2) {
                data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                        + Character.digit(hex.charAt(i + 1), 16));
            }
            return data;
        } catch (Exception e) {
            return null;
        }
    }
}
