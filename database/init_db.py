import os

import pymysql

DB_CONFIG = {
    "host": os.getenv("DB_HOST", "127.0.0.1"),
    "port": int(os.getenv("DB_PORT", "3306")),
    "user": os.getenv("DB_USERNAME", "root"),
    "password": os.getenv("DB_PASSWORD", ""),
    "charset": "utf8mb4",
}

DB_NAME = os.getenv("DB_NAME", "copyright_db")

def init():
    conn = pymysql.connect(**DB_CONFIG)
    cur = conn.cursor()

    cur.execute(f"CREATE DATABASE IF NOT EXISTS `{DB_NAME}` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci")
    print(f"[OK] 数据库 {DB_NAME} 已创建/已存在")

    cur.execute(f"USE `{DB_NAME}`")

    # ========== 用户表 ==========
    cur.execute("""
    CREATE TABLE IF NOT EXISTS `sys_user` (
        `id`            BIGINT       NOT NULL AUTO_INCREMENT,
        `username`      VARCHAR(64)  NOT NULL COMMENT '用户名',
        `password`      VARCHAR(128) NOT NULL COMMENT '密码(BCrypt)',
        `nickname`      VARCHAR(64)  DEFAULT NULL COMMENT '昵称',
        `email`         VARCHAR(128) DEFAULT NULL,
        `phone`         VARCHAR(20)  DEFAULT NULL,
        `avatar`        VARCHAR(256) DEFAULT NULL COMMENT '头像URL',
        `role`          TINYINT      NOT NULL DEFAULT 0 COMMENT '0-创作者 1-使用者 2-管理员',
        `did`           VARCHAR(128) DEFAULT NULL COMMENT 'WeIdentity DID',
        `did_doc`       TEXT         DEFAULT NULL COMMENT 'DID Document JSON',
        `status`        TINYINT      NOT NULL DEFAULT 1 COMMENT '0-禁用 1-正常',
        `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
        `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
        PRIMARY KEY (`id`),
        UNIQUE KEY `uk_username` (`username`),
        KEY `idx_did` (`did`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';
    """)
    print("[OK] sys_user")

    # ========== 作品表 ==========
    cur.execute("""
    CREATE TABLE IF NOT EXISTS `work` (
        `id`            BIGINT       NOT NULL AUTO_INCREMENT,
        `user_id`       BIGINT       NOT NULL COMMENT '创作者ID',
        `title`         VARCHAR(256) NOT NULL COMMENT '作品标题',
        `description`   TEXT         DEFAULT NULL COMMENT '作品描述',
        `work_type`     TINYINT      NOT NULL COMMENT '1-图片 2-音频 3-视频',
        `file_url`      VARCHAR(512) DEFAULT NULL COMMENT '原文件URL',
        `file_hash`     VARCHAR(128) NOT NULL COMMENT '文件SHA-256哈希',
        `ipfs_cid`      VARCHAR(128) DEFAULT NULL COMMENT 'IPFS CID',
        `file_size`     BIGINT       DEFAULT 0 COMMENT '文件大小(字节)',
        `tx_hash`       VARCHAR(128) DEFAULT NULL COMMENT '链上交易哈希',
        `block_number`  BIGINT       DEFAULT NULL COMMENT '区块号',
        `chain_time`    DATETIME     DEFAULT NULL COMMENT '上链时间',
        `credential_id` VARCHAR(128) DEFAULT NULL COMMENT 'VC凭证ID',
        `status`        TINYINT      NOT NULL DEFAULT 0 COMMENT '0-待确权 1-已确权 2-已下架',
        `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
        `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
        PRIMARY KEY (`id`),
        KEY `idx_user_id` (`user_id`),
        KEY `idx_file_hash` (`file_hash`),
        KEY `idx_ipfs_cid` (`ipfs_cid`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='作品表';
    """)
    print("[OK] work")

    # ========== 授权许可表 ==========
    cur.execute("""
    CREATE TABLE IF NOT EXISTS `license` (
        `id`            BIGINT       NOT NULL AUTO_INCREMENT,
        `work_id`       BIGINT       NOT NULL COMMENT '作品ID',
        `licensor_id`   BIGINT       NOT NULL COMMENT '授权方(版权人)ID',
        `licensee_id`   BIGINT       NOT NULL COMMENT '被授权方ID',
        `license_type`  TINYINT      NOT NULL COMMENT '1-独占 2-非独占 3-按次 4-按期',
        `max_uses`      INT          DEFAULT NULL COMMENT '按次-最大使用次数',
        `used_count`    INT          DEFAULT 0 COMMENT '已使用次数',
        `start_date`    DATE         DEFAULT NULL COMMENT '授权开始日期',
        `end_date`      DATE         DEFAULT NULL COMMENT '授权结束日期',
        `price`         DECIMAL(12,2) DEFAULT 0.00 COMMENT '授权费用',
        `tx_hash`       VARCHAR(128) DEFAULT NULL COMMENT '链上交易哈希',
        `status`        TINYINT      NOT NULL DEFAULT 0 COMMENT '0-待审批 1-生效 2-已过期 3-已撤销',
        `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
        `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
        PRIMARY KEY (`id`),
        KEY `idx_work_id` (`work_id`),
        KEY `idx_licensor` (`licensor_id`),
        KEY `idx_licensee` (`licensee_id`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='授权许可表';
    """)
    print("[OK] license")

    # ========== 版权转让表 ==========
    cur.execute("""
    CREATE TABLE IF NOT EXISTS `transfer` (
        `id`            BIGINT       NOT NULL AUTO_INCREMENT,
        `work_id`       BIGINT       NOT NULL COMMENT '作品ID',
        `seller_id`     BIGINT       NOT NULL COMMENT '卖方(原版权人)ID',
        `buyer_id`      BIGINT       NOT NULL COMMENT '买方ID',
        `price`         DECIMAL(12,2) NOT NULL COMMENT '转让价格',
        `pay_order_no`  VARCHAR(128) DEFAULT NULL COMMENT '支付宝订单号',
        `pay_status`    TINYINT      DEFAULT 0 COMMENT '0-未支付 1-已支付 2-已退款',
        `tx_hash`       VARCHAR(128) DEFAULT NULL COMMENT '链上交易哈希',
        `status`        TINYINT      NOT NULL DEFAULT 0 COMMENT '0-待支付 1-已完成 2-已取消',
        `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
        `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
        PRIMARY KEY (`id`),
        KEY `idx_work_id` (`work_id`),
        KEY `idx_seller` (`seller_id`),
        KEY `idx_buyer` (`buyer_id`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='版权转让表';
    """)
    print("[OK] transfer")

    # ========== 版本记录表 ==========
    cur.execute("""
    CREATE TABLE IF NOT EXISTS `version_record` (
        `id`            BIGINT       NOT NULL AUTO_INCREMENT,
        `work_id`       BIGINT       NOT NULL COMMENT '作品ID',
        `version_no`    INT          NOT NULL COMMENT '版本号',
        `file_hash`     VARCHAR(128) NOT NULL COMMENT '该版本文件哈希',
        `ipfs_cid`      VARCHAR(128) DEFAULT NULL COMMENT 'IPFS CID',
        `description`   VARCHAR(512) DEFAULT NULL COMMENT '版本说明',
        `source`        VARCHAR(32)  DEFAULT NULL COMMENT '来源: web/word/ps/pr',
        `tx_hash`       VARCHAR(128) DEFAULT NULL COMMENT '链上交易哈希',
        `block_number`  BIGINT       DEFAULT NULL COMMENT '链上区块号',
        `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
        PRIMARY KEY (`id`),
        KEY `idx_work_id` (`work_id`),
        KEY `idx_file_hash` (`file_hash`),
        KEY `idx_block_number` (`block_number`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='版本记录表';
    """)
    print("[OK] version_record")

    # ========== 侵权取证表 ==========
    cur.execute("""
    CREATE TABLE IF NOT EXISTS `infringement` (
        `id`            BIGINT       NOT NULL AUTO_INCREMENT,
        `reporter_id`   BIGINT       NOT NULL COMMENT '举报人ID',
        `work_id`       BIGINT       DEFAULT NULL COMMENT '关联原作品ID',
        `suspect_hash`  VARCHAR(128) NOT NULL COMMENT '疑似侵权文件哈希',
        `match_result`  TINYINT      DEFAULT 0 COMMENT '0-未比对 1-匹配 2-不匹配',
        `evidence_url`  VARCHAR(512) DEFAULT NULL COMMENT '存证证书PDF URL',
        `tx_hash`       VARCHAR(128) DEFAULT NULL COMMENT '取证链上交易哈希',
        `status`        TINYINT      NOT NULL DEFAULT 0 COMMENT '0-待处理 1-已确认侵权 2-不构成侵权',
        `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
        `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
        PRIMARY KEY (`id`),
        KEY `idx_reporter` (`reporter_id`),
        KEY `idx_work_id` (`work_id`),
        KEY `idx_suspect_hash` (`suspect_hash`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='侵权取证表';
    """)
    print("[OK] infringement")

    # ========== 链上交易日志表 ==========
    cur.execute("""
    CREATE TABLE IF NOT EXISTS `chain_tx_log` (
        `id`            BIGINT       NOT NULL AUTO_INCREMENT,
        `tx_hash`       VARCHAR(128) NOT NULL COMMENT '交易哈希',
        `block_number`  BIGINT       DEFAULT NULL,
        `contract_name` VARCHAR(64)  DEFAULT NULL COMMENT '合约名称',
        `method_name`   VARCHAR(64)  DEFAULT NULL COMMENT '方法名称',
        `from_address`  VARCHAR(64)  DEFAULT NULL,
        `to_address`    VARCHAR(64)  DEFAULT NULL,
        `input_data`    TEXT         DEFAULT NULL COMMENT '输入参数JSON',
        `output_data`   TEXT         DEFAULT NULL COMMENT '输出结果JSON',
        `status`        TINYINT      DEFAULT 1 COMMENT '1-成功 0-失败',
        `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
        PRIMARY KEY (`id`),
        UNIQUE KEY `uk_tx_hash` (`tx_hash`),
        KEY `idx_contract` (`contract_name`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='链上交易日志表';
    """)
    print("[OK] chain_tx_log")

    conn.commit()
    cur.close()
    conn.close()
    print(f"\n✅ 数据库 {DB_NAME} 初始化完成，共 7 张表")


if __name__ == "__main__":
    init()
