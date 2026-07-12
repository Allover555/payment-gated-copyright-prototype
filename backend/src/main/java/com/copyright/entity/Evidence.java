package com.copyright.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 网页取证记录
 */
@Data
@TableName("evidence")
public class Evidence {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** 取证目标URL */
    private String targetUrl;

    /** 网页标题 */
    private String pageTitle;

    /** 截图文件路径 */
    private String screenshotPath;

    /** 页面源码文件路径 */
    private String sourcePath;

    /** 截图SHA-256哈希 */
    private String screenshotHash;

    /** 源码SHA-256哈希 */
    private String sourceHash;

    /** 综合证据哈希（截图哈希+源码哈希+时间戳拼接后再哈希） */
    private String evidenceHash;

    /** IPFS CID（截图） */
    private String ipfsCid;

    /** 链上交易哈希 */
    private String txHash;

    /** 区块号 */
    private Long blockNumber;

    /** 取证时间（精确到毫秒） */
    private LocalDateTime evidenceTime;

    /** 状态：0-取证中 1-取证成功 2-取证失败 */
    private Integer status;

    /** 失败原因 */
    private String failReason;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
