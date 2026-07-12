package com.copyright.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("license")
public class License {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long workId;

    private Long licensorId;

    private Long licenseeId;

    /** 1-独占 2-非独占 3-按次 4-按期 */
    private Integer licenseType;

    private Integer maxUses;

    private Integer usedCount;

    private LocalDate startDate;

    private LocalDate endDate;

    private BigDecimal price;

    private String txHash;

    /** 0-待审批 1-生效 2-已过期 3-已撤销 */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
