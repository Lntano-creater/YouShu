-- ==========================================================
-- H2 兼容的建表脚本（用于集成测试）
-- 基于 V1__init_schema.sql，调整为 H2 语法
-- ==========================================================

-- 1. 用户表
CREATE TABLE IF NOT EXISTS `user` (
    `id`            BIGINT          AUTO_INCREMENT PRIMARY KEY,
    `username`      VARCHAR(50)     NOT NULL,
    `password_hash` VARCHAR(255)    NOT NULL,
    `role`          VARCHAR(20)     NOT NULL DEFAULT 'USER',
    `avatar`        VARCHAR(255)    DEFAULT NULL,
    `is_active`     BOOLEAN         NOT NULL DEFAULT TRUE,
    `last_login_at` TIMESTAMP       DEFAULT NULL,
    `created_at`    TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (`username`)
);

-- 2. 邀请链接表
CREATE TABLE IF NOT EXISTS `invite_link` (
    `id`            BIGINT          AUTO_INCREMENT PRIMARY KEY,
    `code`          VARCHAR(32)     NOT NULL,
    `created_by`    BIGINT          NOT NULL,
    `is_used`       BOOLEAN         NOT NULL DEFAULT FALSE,
    `used_by`       BIGINT          DEFAULT NULL,
    `expires_at`    TIMESTAMP       DEFAULT NULL,
    `created_at`    TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (`code`)
);

-- 3. 课程表
CREATE TABLE IF NOT EXISTS `course` (
    `id`            BIGINT          AUTO_INCREMENT PRIMARY KEY,
    `user_id`       BIGINT          NOT NULL,
    `name`          VARCHAR(100)    NOT NULL,
    `teacher`       VARCHAR(50)     DEFAULT NULL,
    `location`      VARCHAR(100)    DEFAULT NULL,
    `day_of_week`   VARCHAR(50)     NOT NULL DEFAULT '[]',
    `period_start`  INT             NOT NULL,
    `period_end`    INT             NOT NULL,
    `week_start`    INT             NOT NULL,
    `week_end`      INT             NOT NULL,
    `week_type`     VARCHAR(10)     NOT NULL DEFAULT 'ALL',
    `color`         VARCHAR(7)      NOT NULL DEFAULT '#4A90D9',
    `course_type`   VARCHAR(20)     DEFAULT NULL,
    `semester`      VARCHAR(20)     NOT NULL,
    `remark`        VARCHAR(200)    DEFAULT NULL,
    `created_at`    TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`    TIMESTAMP       DEFAULT NULL
);

-- 4. 节次设置表
CREATE TABLE IF NOT EXISTS `period_setting` (
    `id`            BIGINT          AUTO_INCREMENT PRIMARY KEY,
    `user_id`       BIGINT          NOT NULL,
    `semester`      VARCHAR(20)     NOT NULL,
    `period_number` INT             NOT NULL,
    `start_time`    TIME            NOT NULL,
    `end_time`      TIME            NOT NULL,
    `label`         VARCHAR(20)     DEFAULT NULL,
    UNIQUE (`user_id`, `semester`, `period_number`)
);

-- 5. 计划表
CREATE TABLE IF NOT EXISTS `plan` (
    `id`              BIGINT        AUTO_INCREMENT PRIMARY KEY,
    `user_id`         BIGINT        NOT NULL,
    `title`           VARCHAR(200)  NOT NULL,
    `description`     TEXT          DEFAULT NULL,
    `deadline`        TIMESTAMP     NOT NULL,
    `importance`      VARCHAR(20)   NOT NULL DEFAULT 'NORMAL',
    `status`          VARCHAR(20)   NOT NULL DEFAULT 'TODO',
    `course_id`       BIGINT        DEFAULT NULL,
    `relation_type`   VARCHAR(20)   DEFAULT NULL,
    `estimated_hours` DOUBLE        DEFAULT NULL,
    `is_archived`     BOOLEAN       NOT NULL DEFAULT FALSE,
    `created_at`      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `completed_at`    TIMESTAMP     DEFAULT NULL
);

-- 6. 子任务表
CREATE TABLE IF NOT EXISTS `sub_task` (
    `id`            BIGINT          AUTO_INCREMENT PRIMARY KEY,
    `plan_id`       BIGINT          NOT NULL,
    `title`         VARCHAR(200)    NOT NULL,
    `is_completed`  BOOLEAN         NOT NULL DEFAULT FALSE,
    `sort_order`    INT             NOT NULL DEFAULT 0,
    `created_at`    TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 7. 账单记录表
CREATE TABLE IF NOT EXISTS `bill` (
    `id`              BIGINT        AUTO_INCREMENT PRIMARY KEY,
    `user_id`         BIGINT        NOT NULL,
    `amount`          DECIMAL(10,2) NOT NULL,
    `category_id`     BIGINT        NOT NULL,
    `date`            DATE          NOT NULL,
    `remark`          VARCHAR(200)  DEFAULT NULL,
    `bill_type`       VARCHAR(10)   NOT NULL DEFAULT 'EXPENSE',
    `tags`            VARCHAR(500)  DEFAULT NULL,
    `source`          VARCHAR(10)   NOT NULL DEFAULT 'MANUAL',
    `fixed_expense_id` BIGINT       DEFAULT NULL,
    `created_at`      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 8. 分类表
CREATE TABLE IF NOT EXISTS `category` (
    `id`            BIGINT          AUTO_INCREMENT PRIMARY KEY,
    `user_id`       BIGINT          DEFAULT NULL,
    `name`          VARCHAR(50)     NOT NULL,
    `icon`          VARCHAR(50)     DEFAULT NULL,
    `color`         VARCHAR(7)      DEFAULT NULL,
    `sort_order`    INT             NOT NULL DEFAULT 0,
    `is_system`     BOOLEAN         NOT NULL DEFAULT FALSE
);

-- 9. 固定支出表
CREATE TABLE IF NOT EXISTS `fixed_expense` (
    `id`            BIGINT          AUTO_INCREMENT PRIMARY KEY,
    `user_id`       BIGINT          NOT NULL,
    `amount`        DECIMAL(10,2)   NOT NULL,
    `category_id`   BIGINT          NOT NULL,
    `name`          VARCHAR(100)    NOT NULL,
    `day_of_month`  INT             NOT NULL DEFAULT 1,
    `is_active`     BOOLEAN         NOT NULL DEFAULT TRUE,
    `remark`        VARCHAR(200)    DEFAULT NULL,
    `created_at`    TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 10. 快速记账模板表
CREATE TABLE IF NOT EXISTS `bill_template` (
    `id`            BIGINT          AUTO_INCREMENT PRIMARY KEY,
    `user_id`       BIGINT          NOT NULL,
    `name`          VARCHAR(50)     NOT NULL,
    `amount`        DECIMAL(10,2)   NOT NULL,
    `category_id`   BIGINT          NOT NULL,
    `sort_order`    INT             NOT NULL DEFAULT 0,
    `created_at`    TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP
);
