package com.copyright.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("transfer")
public class Transfer {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long workId;

    private Long sellerId;

    private Long buyerId;

    @TableField(exist = false)
    private String sellerName;

    @TableField(exist = false)
    private String buyerName;

    @TableField(exist = false)
    private String fromUserName;

    @TableField(exist = false)
    private String toUserName;

    @TableField(exist = false)
    private String workTitle;

    private BigDecimal price;

    /** 支付宝订单号 */
    private String payOrderNo;

    /** 0-未支付 1-已支付 2-已退款 */
    private Integer payStatus;

    private String txHash;

    /** 0-待支付 1-已支付(待确认) 2-已完成(所有权转移) 3-已取消 */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    public Long getFromUserId() {
        return sellerId;
    }

    public Long getToUserId() {
        return buyerId;
    }

    public LocalDateTime getCreateTime() {
        return createdAt;
    }
}
