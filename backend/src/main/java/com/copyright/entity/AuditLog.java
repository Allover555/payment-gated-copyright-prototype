package com.copyright.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("audit_log")
public class AuditLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 操作用户ID */
    private Long userId;

    /** 操作用户名 */
    private String username;

    /** 操作类型：UPLOAD / REGISTER / LICENSE / TRANSFER / DELETE / LOGIN 等 */
    private String action;

    /** 操作目标（如作品ID、授权ID等） */
    private String target;

    /** 操作详情 */
    private String detail;

    /** 请求IP */
    private String ip;

    /** 日志哈希（SHA-256，含前一条日志哈希形成链式结构） */
    private String logHash;

    /** 前一条日志的哈希 */
    private String prevHash;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
