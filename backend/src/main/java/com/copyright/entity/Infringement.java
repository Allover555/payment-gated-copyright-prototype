package com.copyright.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("infringement")
public class Infringement {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long reporterId;

    private Long workId;

    private String suspectHash;

    /** 0-未比对 1-匹配 2-不匹配 */
    private Integer matchResult;

    private String evidenceUrl;

    private String txHash;

    /** 0-待处理 1-已受理 2-侵权成立 3-已驳回 */
    private Integer status;

    @TableField(exist = false)
    private Long matchedWorkId;

    @TableField(exist = false)
    private String matchedTitle;

    @TableField(exist = false)
    private Integer similarity;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
