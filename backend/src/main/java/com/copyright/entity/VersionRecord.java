package com.copyright.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("version_record")
public class VersionRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long workId;

    private Integer versionNo;

    private String fileHash;

    private String ipfsCid;

    private String description;

    /** 来源: web/word/ps/pr */
    private String source;

    private String txHash;

    /** 链上区块号（V7 迁移新增，与 txHash 配对，构成完整链上凭证） */
    private Long blockNumber;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
