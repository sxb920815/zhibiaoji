-- LabEdit 数据库表结构
-- 注意：生产环境清先创建数据库 CREATE DATABASE labedit DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 微信小程序用户
CREATE TABLE IF NOT EXISTS `user` (
    `id`          BIGINT       AUTO_INCREMENT PRIMARY KEY,
    `open_id`     VARCHAR(64)  NOT NULL UNIQUE COMMENT '微信OpenID',
    `nickname`    VARCHAR(100) NULL     COMMENT '微信昵称',
    `avatar_url`  VARCHAR(500) NULL     COMMENT '头像URL',
    `phone`       VARCHAR(20)  NULL     COMMENT '手机号',
    `last_active_time` DATETIME NULL     COMMENT '最后活跃时间',
    `session_version` INT        NOT NULL DEFAULT 0 COMMENT '会话版本(每次登录+1)',
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_open_id` (`open_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='微信用户';

-- 项目
CREATE TABLE IF NOT EXISTS `project` (
    `id`          BIGINT       AUTO_INCREMENT PRIMARY KEY,
    `user_id`     BIGINT       NOT NULL COMMENT '所属用户',
    `name`        VARCHAR(200) NOT NULL COMMENT '项目名称',
    `sort_order`  INT          NOT NULL DEFAULT 0 COMMENT '排序',
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_user_id` (`user_id`),
    FOREIGN KEY (`user_id`) REFERENCES `user`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='项目';

-- 标签
CREATE TABLE IF NOT EXISTS `tag` (
    `id`          BIGINT       AUTO_INCREMENT PRIMARY KEY,
    `project_id`  BIGINT       NOT NULL COMMENT '所属项目',
    `name`        VARCHAR(100) NOT NULL COMMENT '标签名',
    `icon`        VARCHAR(500) NULL     COMMENT '图标URL',
    `sort_order`  INT          NOT NULL DEFAULT 0 COMMENT '排序',
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_project_id` (`project_id`),
    FOREIGN KEY (`project_id`) REFERENCES `project`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='标签';

-- 记录
CREATE TABLE IF NOT EXISTS `record` (
    `id`          BIGINT   AUTO_INCREMENT PRIMARY KEY,
    `project_id`  BIGINT   NOT NULL COMMENT '所属项目',
    `user_id`     BIGINT   NOT NULL COMMENT '记录人',
    `created_at`  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_project_id` (`project_id`),
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_created_at` (`created_at`),
    FOREIGN KEY (`project_id`) REFERENCES `project`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`user_id`)    REFERENCES `user`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='记录';

-- 记录值（每个记录每个标签的值）
CREATE TABLE IF NOT EXISTS `record_value` (
    `id`          BIGINT       AUTO_INCREMENT PRIMARY KEY,
    `record_id`   BIGINT       NOT NULL COMMENT '所属记录',
    `tag_id`      BIGINT       NOT NULL COMMENT '所属标签',
    `value`       TEXT         NOT NULL COMMENT '标签值',
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_record_id` (`record_id`),
    INDEX `idx_tag_id` (`tag_id`),
    FOREIGN KEY (`record_id`) REFERENCES `record`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`tag_id`)    REFERENCES `tag`(`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='记录值';

-- 图片记录
CREATE TABLE IF NOT EXISTS `image` (
    `id`                 BIGINT       AUTO_INCREMENT PRIMARY KEY,
    `user_id`            BIGINT       NOT NULL COMMENT '上传用户',
    `record_id`          BIGINT       NULL     COMMENT '关联记录（上传时尚未创建记录则为NULL）',
    `url`                VARCHAR(500) NOT NULL COMMENT '图片存储URL',
    `ai_analysis_result` TEXT         NULL     COMMENT 'AI识别结果（JSON格式）',
    `created_at`         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX `idx_user_id`   (`user_id`),
    INDEX `idx_record_id` (`record_id`),
    FOREIGN KEY (`user_id`)   REFERENCES `user`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`record_id`) REFERENCES `record`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='图片';

-- 后台管理员
CREATE TABLE IF NOT EXISTS `admin_user` (
    `id`          BIGINT       AUTO_INCREMENT PRIMARY KEY,
    `username`    VARCHAR(50)  NOT NULL UNIQUE COMMENT '登录名',
    `password`    VARCHAR(200) NOT NULL COMMENT '加密密码',
    `nickname`    VARCHAR(100) NULL     COMMENT '显示名',
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='管理员';

-- 系统配置（MinIO / 阿里云短信 / AI模型）
CREATE TABLE IF NOT EXISTS `system_config` (
    `id`             BIGINT       AUTO_INCREMENT PRIMARY KEY,
    `type`           VARCHAR(20)  NOT NULL COMMENT '配置类型: MINIO / ALIYUN_SMS / AI_MODEL',
    `config_name`    VARCHAR(100) NOT NULL COMMENT '配置名称',
    `enabled`        TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否启用',
    `config_content` JSON         NOT NULL COMMENT '配置内容JSON',
    `created_at`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_type_enabled` (`type`, `enabled`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统配置';
