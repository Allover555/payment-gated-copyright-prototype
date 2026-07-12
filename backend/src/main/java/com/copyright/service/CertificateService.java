package com.copyright.service;

import com.copyright.common.BusinessException;
import com.copyright.entity.VersionRecord;
import com.copyright.entity.Work;
import com.copyright.entity.SysUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;

import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfPage;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
@RequiredArgsConstructor
public class CertificateService {

    private final WorkService workService;
    private final UserService userService;
    private final VersionRecordService versionRecordService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 生成版权存证证书 PDF
     */
    public byte[] generateCertificate(Long workId) {
        Work work = workService.getById(workId);
        if (work == null) throw new BusinessException("作品不存在");
        if (work.getStatus() != 1) throw new BusinessException("作品未确权，无法生成证书");

        SysUser user = userService.getById(work.getUserId());
        String ownerName = user != null ? user.getNickname() : "未知用户";

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdf = new PdfDocument(writer);
            Document doc = new Document(pdf, PageSize.A4);
            doc.setMargins(50, 50, 42, 50);

            PdfFont font = PdfFontFactory.createFont("STSong-Light", "UniGB-UCS2-H");
            PdfFont boldFont = font;

            DeviceRgb darkBlue = new DeviceRgb(20, 40, 80);
            DeviceRgb goldDark = new DeviceRgb(160, 120, 40);
            DeviceRgb accentGreen = new DeviceRgb(0, 120, 100);
            DeviceRgb textPrimary = new DeviceRgb(30, 30, 50);
            DeviceRgb textSecondary = new DeviceRgb(90, 100, 120);
            DeviceRgb bgLight = new DeviceRgb(252, 251, 248);
            DeviceRgb borderOuter = new DeviceRgb(160, 130, 60);
            DeviceRgb borderInner = new DeviceRgb(200, 175, 100);

            // === Canvas 装饰 ===
            PdfPage page = pdf.addNewPage();
            PdfCanvas canvas = new PdfCanvas(page);
            float pw = page.getPageSize().getWidth();
            float ph = page.getPageSize().getHeight();

            // 浅色背景
            canvas.setFillColor(bgLight);
            canvas.rectangle(0, 0, pw, ph);
            canvas.fill();

            // 外层金色粗边框
            canvas.setStrokeColor(borderOuter);
            canvas.setLineWidth(2.5f);
            canvas.rectangle(25, 25, pw - 50, ph - 50);
            canvas.stroke();

            // 内层细边框
            canvas.setStrokeColor(borderInner);
            canvas.setLineWidth(0.7f);
            canvas.rectangle(32, 32, pw - 64, ph - 64);
            canvas.stroke();

            // 四角L形装饰
            float cLen = 22;
            float cOff = 32;
            canvas.setStrokeColor(goldDark);
            canvas.setLineWidth(1.5f);
            canvas.moveTo(cOff, ph - cOff); canvas.lineTo(cOff + cLen, ph - cOff);
            canvas.moveTo(cOff, ph - cOff); canvas.lineTo(cOff, ph - cOff - cLen);
            canvas.moveTo(pw - cOff, ph - cOff); canvas.lineTo(pw - cOff - cLen, ph - cOff);
            canvas.moveTo(pw - cOff, ph - cOff); canvas.lineTo(pw - cOff, ph - cOff - cLen);
            canvas.moveTo(cOff, cOff); canvas.lineTo(cOff + cLen, cOff);
            canvas.moveTo(cOff, cOff); canvas.lineTo(cOff, cOff + cLen);
            canvas.moveTo(pw - cOff, cOff); canvas.lineTo(pw - cOff - cLen, cOff);
            canvas.moveTo(pw - cOff, cOff); canvas.lineTo(pw - cOff, cOff + cLen);
            canvas.stroke();

            // 顶部&底部金色短横线
            canvas.setFillColor(goldDark);
            canvas.rectangle(pw / 2 - 60, ph - 42, 120, 2);
            canvas.fill();
            canvas.rectangle(pw / 2 - 60, 40, 120, 2);
            canvas.fill();

            // === 正文 ===
            doc.add(new Paragraph("COPYCHAIN DIGITAL COPYRIGHT PLATFORM")
                    .setFont(font).setFontSize(9)
                    .setFontColor(goldDark)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setCharacterSpacing(3)
                    .setMarginTop(8).setMarginBottom(4));

            doc.add(new Paragraph("数字版权存证证书")
                    .setFont(boldFont).setFontSize(30)
                    .setFontColor(darkBlue)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(3));

            doc.add(new Paragraph("DIGITAL COPYRIGHT CERTIFICATE")
                    .setFont(font).setFontSize(10)
                    .setFontColor(textSecondary)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setCharacterSpacing(2)
                    .setMarginBottom(6));

            // 三段式分割线
            Table divider = new Table(UnitValue.createPercentArray(new float[]{32, 8, 20, 8, 32}))
                    .useAllAvailableWidth().setMarginBottom(6);
            divider.addCell(new Cell().setHeight(1).setBackgroundColor(borderInner).setBorder(Border.NO_BORDER));
            divider.addCell(new Cell().setHeight(1).setBackgroundColor(goldDark).setBorder(Border.NO_BORDER));
            divider.addCell(new Cell().setHeight(2).setBackgroundColor(accentGreen).setBorder(Border.NO_BORDER));
            divider.addCell(new Cell().setHeight(1).setBackgroundColor(goldDark).setBorder(Border.NO_BORDER));
            divider.addCell(new Cell().setHeight(1).setBackgroundColor(borderInner).setBorder(Border.NO_BORDER));
            doc.add(divider);

            doc.add(new Paragraph("基于 FISCO-BCOS 联盟链  |  不可篡改  |  可信存证")
                    .setFont(font).setFontSize(10)
                    .setFontColor(accentGreen)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(14));

            // 证书编号
            String certNo = String.format("CC-%06d-%s", work.getId(),
                    work.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyyMMdd")));
            doc.add(new Paragraph("证书编号: " + certNo)
                    .setFont(font).setFontSize(11)
                    .setFontColor(goldDark)
                    .setTextAlignment(TextAlignment.RIGHT)
                    .setMarginBottom(10));

            // === 信息表格 ===
            Table table = new Table(UnitValue.createPercentArray(new float[]{26, 74}))
                    .useAllAvailableWidth()
                    .setMarginBottom(14);

            addRow(table, font, boldFont, "作品名称", work.getTitle());
            addRow(table, font, boldFont, "作品类型", typeLabel(work.getWorkType()));
            addRow(table, font, boldFont, "版权人", ownerName);
            addRow(table, font, boldFont, "文件大小", formatSize(work.getFileSize()));
            addRow(table, font, boldFont, "文件哈希", work.getFileHash() != null ? work.getFileHash() : "-");
            addRow(table, font, boldFont, "IPFS CID", work.getIpfsCid() != null ? work.getIpfsCid() : "-");
            addRow(table, font, boldFont, "交易哈希", work.getTxHash() != null ? work.getTxHash() : "-");
            addRow(table, font, boldFont, "区块号", work.getBlockNumber() != null ? work.getBlockNumber().toString() : "-");
            addRow(table, font, boldFont, "存证时间", work.getCreatedAt() != null
                    ? work.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : "-");
            addRow(table, font, boldFont, "确权状态", "已确权");

            doc.add(table);

            // === 声明 ===
            Table declareBox = new Table(1).useAllAvailableWidth();
            Cell declareCell = new Cell()
                    .setBorder(new SolidBorder(new DeviceRgb(210, 195, 150), 0.8f))
                    .setBackgroundColor(new DeviceRgb(255, 253, 249))
                    .setPadding(12);
            declareCell.add(new Paragraph("法律声明")
                    .setFont(boldFont).setFontSize(11)
                    .setFontColor(darkBlue)
                    .setMarginBottom(4));
            declareCell.add(new Paragraph(
                    "本证书由 CopyChain 数字版权保护平台自动签发。作品文件经 SHA-256 算法计算唯一指纹，"
                  + "通过 FISCO-BCOS 联盟链存证上链，具备时间戳证明和不可篡改属性。"
                  + "本证书可作为版权确权的初步证明材料。")
                    .setFont(font).setFontSize(9.5f)
                    .setFontColor(textSecondary)
                    .setMultipliedLeading(1.5f));
            declareBox.addCell(declareCell);
            doc.add(declareBox);

            // === 底部签发 ===
            doc.add(new Paragraph("签发机构: CopyChain 数字版权保护平台")
                    .setFont(boldFont).setFontSize(11)
                    .setFontColor(textPrimary)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginTop(12).setMarginBottom(4));
            doc.add(new Paragraph("签发日期: " + java.time.LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy 年 MM 月 dd 日")))
                    .setFont(font).setFontSize(11)
                    .setFontColor(textSecondary)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(4));
            doc.add(new Paragraph("Powered by FISCO-BCOS | IPFS | WeIdentity")
                    .setFont(font).setFontSize(9)
                    .setFontColor(new DeviceRgb(160, 165, 175))
                    .setTextAlignment(TextAlignment.CENTER));

            doc.close();
            return baos.toByteArray();
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("证书生成失败：" + e.getMessage());
        }
    }

    private void addRow(Table table, PdfFont font, PdfFont boldFont, String label, String value) {
        DeviceRgb labelColor = new DeviceRgb(80, 95, 120);
        DeviceRgb valueColor = new DeviceRgb(25, 30, 50);
        DeviceRgb borderColor = new DeviceRgb(228, 222, 205);

        table.addCell(new Cell()
                .add(new Paragraph(label).setFont(font).setFontSize(11).setFontColor(labelColor))
                .setBorderBottom(new SolidBorder(borderColor, 0.6f))
                .setBorderTop(Border.NO_BORDER)
                .setBorderLeft(Border.NO_BORDER)
                .setBorderRight(Border.NO_BORDER)
                .setPaddingTop(7).setPaddingBottom(7));

        table.addCell(new Cell()
                .add(new Paragraph(value != null ? value : "-").setFont(boldFont).setFontSize(11).setFontColor(valueColor))
                .setBorderBottom(new SolidBorder(borderColor, 0.6f))
                .setBorderTop(Border.NO_BORDER)
                .setBorderLeft(Border.NO_BORDER)
                .setBorderRight(Border.NO_BORDER)
                .setPaddingTop(7).setPaddingBottom(7));
    }

    private String typeLabel(Integer t) {
        if (t == null) return "未知";
        switch (t) {
            case 1: return "图片";
            case 2: return "音频";
            case 3: return "视频";
            default: return "其他";
        }
    }

    private String formatSize(Long bytes) {
        if (bytes == null || bytes == 0) return "0 B";
        String[] units = {"B", "KB", "MB", "GB"};
        int i = 0;
        double size = bytes;
        while (size >= 1024 && i < units.length - 1) { size /= 1024; i++; }
        return String.format("%.2f %s", size, units[i]);
    }

    /**
     * 生成证据包ZIP（PDF证书 + 链上记录JSON + 验证说明TXT）
     */
    public byte[] generateEvidencePackage(Long workId) {
        Work work = workService.getById(workId);
        if (work == null) throw new BusinessException("作品不存在");
        if (work.getStatus() != 1) throw new BusinessException("作品未确权，无法生成证据包");

        SysUser user = userService.getById(work.getUserId());
        String ownerName = user != null ? user.getNickname() : "未知用户";
        String certNo = String.format("CC-%06d-%s", work.getId(),
                work.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyyMMdd")));

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             ZipOutputStream zos = new ZipOutputStream(baos)) {

            // 1. PDF证书
            byte[] pdfBytes = generateCertificate(workId);
            zos.putNextEntry(new ZipEntry("存证证书.pdf"));
            zos.write(pdfBytes);
            zos.closeEntry();

            // 2. 链上记录JSON
            ObjectNode chainRecord = objectMapper.createObjectNode();
            chainRecord.put("certificateNo", certNo);
            chainRecord.put("workId", work.getId());
            chainRecord.put("title", work.getTitle());
            chainRecord.put("workType", typeLabel(work.getWorkType()));
            chainRecord.put("owner", ownerName);
            chainRecord.put("fileHash_SHA256", work.getFileHash() != null ? work.getFileHash() : "");
            chainRecord.put("ipfsCid", work.getIpfsCid() != null ? work.getIpfsCid() : "");
            chainRecord.put("txHash", work.getTxHash() != null ? work.getTxHash() : "");
            chainRecord.put("blockNumber", work.getBlockNumber() != null ? work.getBlockNumber() : 0L);
            chainRecord.put("chainTime", work.getChainTime() != null
                    ? work.getChainTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : "");
            chainRecord.put("createdAt", work.getCreatedAt() != null
                    ? work.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : "");
            chainRecord.put("blockchain", "FISCO-BCOS 2.x");
            chainRecord.put("storage", "IPFS");
            chainRecord.put("platform", "CopyChain 数字版权保护平台");

            // ---- 版本演进数组：将插件端（Word/PS/PR）一键存证的每个版本
            //      及其链上凭证（txHash / blockNumber / source / 时间）打包进证据包，
            //      让司法/版权机构可以完整复核作品从首次确权到后续修订的全链路。----
            List<VersionRecord> versions = versionRecordService.getVersionHistory(workId);
            ArrayNode versionArr = chainRecord.putArray("versionHistory");
            for (VersionRecord vr : versions) {
                ObjectNode v = versionArr.addObject();
                v.put("versionNo", vr.getVersionNo());
                v.put("source", vr.getSource() != null ? vr.getSource() : "");
                v.put("fileHash", vr.getFileHash() != null ? vr.getFileHash() : "");
                v.put("ipfsCid", vr.getIpfsCid() != null ? vr.getIpfsCid() : "");
                v.put("txHash", vr.getTxHash() != null ? vr.getTxHash() : "");
                v.put("blockNumber", vr.getBlockNumber() != null ? vr.getBlockNumber() : 0L);
                v.put("description", vr.getDescription() != null ? vr.getDescription() : "");
                v.put("createdAt", vr.getCreatedAt() != null
                        ? vr.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : "");
            }

            byte[] jsonBytes = objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValueAsBytes(chainRecord);
            zos.putNextEntry(new ZipEntry("链上记录.json"));
            zos.write(jsonBytes);
            zos.closeEntry();

            // 3. 验证说明TXT
            StringBuilder readme = new StringBuilder();
            readme.append("==========================================\n");
            readme.append("  CopyChain 数字版权存证 - 证据包说明\n");
            readme.append("==========================================\n\n");
            readme.append("证书编号: ").append(certNo).append("\n");
            readme.append("作品名称: ").append(work.getTitle()).append("\n");
            readme.append("版权人: ").append(ownerName).append("\n\n");
            readme.append("--- 证据包内容 ---\n");
            readme.append("1. 存证证书.pdf    - 版权存证PDF证书\n");
            readme.append("2. 链上记录.json   - 区块链存证详细记录\n");
            readme.append("3. 验证说明.txt    - 本说明文件\n\n");
            readme.append("--- 在线验证方式 ---\n");
            readme.append("访问平台验证页面，输入以下信息进行核验：\n");
            readme.append("  证书编号: ").append(certNo).append("\n");
            readme.append("  文件哈希: ").append(work.getFileHash() != null ? work.getFileHash() : "暂无").append("\n");
            readme.append("  链上交易: ").append(work.getTxHash() != null ? work.getTxHash() : "暂无").append("\n\n");
            // ---- 版本演进概要：以可读文本形式总结各版本上链情况 ----
            if (!versions.isEmpty()) {
                readme.append("--- 版本演进 (共 ").append(versions.size()).append(" 个版本) ---\n");
                for (VersionRecord vr : versions) {
                    readme.append(String.format("  V%d  [%s]  %s\n",
                            vr.getVersionNo(),
                            vr.getSource() != null ? vr.getSource() : "web",
                            vr.getCreatedAt() != null
                                    ? vr.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                                    : "-"));
                    readme.append("    fileHash : ").append(vr.getFileHash() != null ? vr.getFileHash() : "-").append("\n");
                    readme.append("    txHash   : ").append(vr.getTxHash() != null ? vr.getTxHash() : "暂无").append("\n");
                    readme.append("    block#   : ").append(vr.getBlockNumber() != null ? vr.getBlockNumber() : "暂无").append("\n");
                }
                readme.append("\n");
            }

            readme.append("--- 技术说明 ---\n");
            readme.append("• 文件指纹采用 SHA-256 算法计算\n");
            readme.append("• 存证数据写入 FISCO-BCOS 联盟链，具备不可篡改性\n");
            readme.append("• 原文件存储于 IPFS 分布式网络，通过 CID 可验证完整性\n");
            readme.append("• 本证据包可作为数字版权的初步证明材料\n\n");
            readme.append("生成时间: ").append(java.time.LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))).append("\n");

            zos.putNextEntry(new ZipEntry("验证说明.txt"));
            zos.write(readme.toString().getBytes("UTF-8"));
            zos.closeEntry();

            zos.finish();
            return baos.toByteArray();
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("证据包生成失败：" + e.getMessage());
        }
    }

    /**
     * 在线验证证书 - 根据证书编号或文件哈希查询链上记录
     */
    public Map<String, Object> verifyCertificate(String certNo, String fileHash) {
        Map<String, Object> result = new HashMap<>();
        Work work = null;

        // 通过证书编号解析workId
        if (certNo != null && certNo.startsWith("CC-")) {
            try {
                String idPart = certNo.split("-")[1];
                Long workId = Long.parseLong(idPart);
                work = workService.getById(workId);
            } catch (Exception ignored) {}
        }

        // 通过文件哈希查找
        if (work == null && fileHash != null && !fileHash.isBlank()) {
            work = workService.getOne(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Work>()
                            .eq(Work::getFileHash, fileHash)
                            .last("LIMIT 1"));
        }

        if (work == null || work.getStatus() != 1) {
            result.put("verified", false);
            result.put("message", "未找到对应的存证记录，请检查输入信息");
            return result;
        }

        SysUser user = userService.getById(work.getUserId());
        String ownerName = user != null ? user.getNickname() : "未知用户";
        String expectedCertNo = String.format("CC-%06d-%s", work.getId(),
                work.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyyMMdd")));

        result.put("verified", true);
        result.put("message", "验证通过，该作品已在链上完成存证");
        result.put("certificateNo", expectedCertNo);
        result.put("title", work.getTitle());
        result.put("workType", typeLabel(work.getWorkType()));
        result.put("owner", ownerName);
        result.put("fileHash", work.getFileHash());
        result.put("ipfsCid", work.getIpfsCid());
        result.put("txHash", work.getTxHash());
        result.put("blockNumber", work.getBlockNumber());
        result.put("chainTime", work.getChainTime() != null
                ? work.getChainTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : null);
        result.put("createdAt", work.getCreatedAt() != null
                ? work.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : null);

        return result;
    }
}
