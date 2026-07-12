package com.copyright.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("chain_tx_log")
public class ChainTxLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String txHash;

    private Long blockNumber;

    private String contractName;

    private String methodName;

    private String fromAddress;

    private String toAddress;

    /** 输入参数JSON */
    private String inputData;

    /** 输出结果JSON */
    private String outputData;

    /** 1-成功 0-失败 */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
