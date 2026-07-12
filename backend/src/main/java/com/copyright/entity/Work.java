package com.copyright.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("work")
public class Work {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String title;

    private String description;

    /** 1-图片 2-音频 3-视频 */
    private Integer workType;

    private String fileUrl;

    /** SHA-256 */
    private String fileHash;

    /** 感知哈希(pHash) - 图片相似度检测用 */
    private String pHash;

    /** 音频指纹 - 音频相似度检测用 */
    private String audioFingerprint;

    /** IPFS CID */
    private String ipfsCid;

    private Long fileSize;

    /** 链上交易哈希 */
    private String txHash;

    private Long blockNumber;

    private LocalDateTime chainTime;

    /** VC凭证ID */
    private String credentialId;

    /** 授权价格（元），null或0表示免费/不公开出售（向后兼容） */
    private java.math.BigDecimal licensePrice;

    /** 独享授权价格（元） */
    private java.math.BigDecimal exclusivePrice;

    /** 共享授权价格（元） */
    private java.math.BigDecimal sharedPrice;

    /** 0-待确权 1-已确权 2-已下架 -1-链上失败 */
    private Integer status;

    /** 链上重试次数 */
    private Integer retryCount;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableField(exist = false)
    private Boolean currentOwner;

    @TableField(exist = false)
    private Boolean hasActiveLicense;

    @TableField(exist = false)
    private Boolean hasReceivedTransfer;

    @TableField(exist = false)
    private Boolean canDownloadSource;

    @TableField(exist = false)
    private Boolean canDownloadCertificate;

    @TableField(exist = false)
    private Boolean canDownloadEvidencePackage;

    @TableField(exist = false)
    private Boolean canDownloadArtifacts;
}
