-- ==========================================================
-- V1__init_schema.sql — 初始化全部表结构
-- 有数 (YouShu) Phase 1 MVP
-- ==========================================================

-- -----------------------------------------------------------
-- 1. 用户表
-- -----------------------------------------------------------
CREATE TABLE `user` (
    `id`            BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `username`      VARCHAR(50)     NOT NULL                 COMMENT '用户名，唯一',
    `password_hash` VARCHAR(255)    NOT NULL                 COMMENT '密码哈希（bcrypt）',
    `role`          VARCHAR(20)     NOT NULL DEFAULT 'USER'  COMMENT '角色：ADMIN / USER',
    `avatar`        VARCHAR(255)    DEFAULT NULL             COMMENT '头像 URL',
    `is_active`     TINYINT(1)      NOT NULL DEFAULT 1       COMMENT '是否启用',
    `last_login_at` DATETIME        DEFAULT NULL             COMMENT '最后登录时间',
    `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户';

-- -----------------------------------------------------------
-- 2. 邀请链接表
-- -----------------------------------------------------------
CREATE TABLE `invite_link` (
    `id`            BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `code`          VARCHAR(32)     NOT NULL                 COMMENT '唯一邀请码',
    `created_by`    BIGINT          NOT NULL                 COMMENT '创建者（管理员）ID',
    `is_used`       TINYINT(1)      NOT NULL DEFAULT 0       COMMENT '是否已被使用',
    `used_by`       BIGINT          DEFAULT NULL             COMMENT '使用者 ID',
    `expires_at`    DATETIME        DEFAULT NULL             COMMENT '过期时间，NULL 表示永不过期',
    `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_invite_link_code` (`code`),
    KEY `idx_invite_link_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='邀请链接';

-- -----------------------------------------------------------
-- 3. 课程表
-- -----------------------------------------------------------
CREATE TABLE `course` (
    `id`            BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `user_id`       BIGINT          NOT NULL                 COMMENT '所属用户',
    `name`          VARCHAR(100)    NOT NULL                 COMMENT '课程名称',
    `teacher`       VARCHAR(50)     DEFAULT NULL             COMMENT '教师',
    `location`      VARCHAR(100)    DEFAULT NULL             COMMENT '上课地点',
    `day_of_week`   JSON            NOT NULL                 COMMENT '上课周几，如 [1,3,5] 表示周一三五',
    `period_start`  INT             NOT NULL                 COMMENT '起始节次',
    `period_end`    INT             NOT NULL                 COMMENT '结束节次',
    `week_start`    INT             NOT NULL                 COMMENT '起始周',
    `week_end`      INT             NOT NULL                 COMMENT '结束周',
    `week_type`     VARCHAR(10)     NOT NULL DEFAULT 'ALL'   COMMENT '每周/单周/双周：ALL/ODD/EVEN',
    `color`         VARCHAR(7)      NOT NULL DEFAULT '#4A90D9' COMMENT '颜色标签',
    `course_type`   VARCHAR(20)     DEFAULT NULL             COMMENT '课程类型：REQUIRED/ELECTIVE/PUBLIC',
    `semester`      VARCHAR(20)     NOT NULL                 COMMENT '学期，如 2026-2027-1',
    `remark`        VARCHAR(200)    DEFAULT NULL             COMMENT '备注',
    `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at`    DATETIME        DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_course_user_id` (`user_id`),
    KEY `idx_course_semester` (`semester`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='课程';

-- -----------------------------------------------------------
-- 4. 节次设置表
-- -----------------------------------------------------------
CREATE TABLE `period_setting` (
    `id`            BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `user_id`       BIGINT          NOT NULL                 COMMENT '所属用户',
    `semester`      VARCHAR(20)     NOT NULL                 COMMENT '学期',
    `period_number` INT             NOT NULL                 COMMENT '节次编号',
    `start_time`    TIME            NOT NULL                 COMMENT '开始时间',
    `end_time`      TIME            NOT NULL                 COMMENT '结束时间',
    `label`         VARCHAR(20)     DEFAULT NULL             COMMENT '标签，如"第1节"',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_period_setting_user_semester_period` (`user_id`, `semester`, `period_number`),
    KEY `idx_period_setting_user_semester` (`user_id`, `semester`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='节次设置';

-- -----------------------------------------------------------
-- 5. 计划表
-- -----------------------------------------------------------
CREATE TABLE `plan` (
    `id`              BIGINT        NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `user_id`         BIGINT        NOT NULL                 COMMENT '所属用户',
    `title`           VARCHAR(200)  NOT NULL                 COMMENT '标题',
    `description`     TEXT          DEFAULT NULL             COMMENT '描述（支持 Markdown）',
    `deadline`        DATETIME      NOT NULL                 COMMENT '截止日期',
    `importance`      VARCHAR(20)   NOT NULL DEFAULT 'NORMAL' COMMENT '重要性：URGENT/IMPORTANT/NORMAL',
    `status`          VARCHAR(20)   NOT NULL DEFAULT 'TODO'  COMMENT '状态：TODO/IN_PROGRESS/DONE',
    `course_id`       BIGINT        DEFAULT NULL             COMMENT '关联课程 ID',
    `relation_type`   VARCHAR(20)   DEFAULT NULL             COMMENT '关联类型：HOMEWORK/EXAM/PROJECT/OTHER',
    `estimated_hours` FLOAT         DEFAULT NULL             COMMENT '预计耗时（小时）',
    `created_at`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `completed_at`    DATETIME      DEFAULT NULL             COMMENT '完成时间',
    PRIMARY KEY (`id`),
    KEY `idx_plan_user_id` (`user_id`),
    KEY `idx_plan_deadline` (`deadline`),
    KEY `idx_plan_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='计划';

-- -----------------------------------------------------------
-- 6. 子任务表
-- -----------------------------------------------------------
CREATE TABLE `sub_task` (
    `id`            BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `plan_id`       BIGINT          NOT NULL                 COMMENT '所属计划',
    `title`         VARCHAR(200)    NOT NULL                 COMMENT '子任务标题',
    `is_completed`  TINYINT(1)      NOT NULL DEFAULT 0       COMMENT '是否完成',
    `sort_order`    INT             NOT NULL DEFAULT 0       COMMENT '排序序号',
    `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_sub_task_plan_id` (`plan_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='子任务';

-- -----------------------------------------------------------
-- 7. 账单记录表
-- -----------------------------------------------------------
CREATE TABLE `bill` (
    `id`              BIGINT        NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `user_id`         BIGINT        NOT NULL                 COMMENT '所属用户',
    `amount`          DECIMAL(10,2) NOT NULL                 COMMENT '金额',
    `category_id`     BIGINT        NOT NULL                 COMMENT '分类 ID',
    `date`            DATE          NOT NULL                 COMMENT '日期',
    `remark`          VARCHAR(200)  DEFAULT NULL             COMMENT '备注',
    `bill_type`       VARCHAR(10)   NOT NULL DEFAULT 'EXPENSE' COMMENT '类型：EXPENSE（支出）/ INCOME（收入）',
    `tags`            JSON          DEFAULT NULL             COMMENT '自定义标签',
    `source`          VARCHAR(10)   NOT NULL DEFAULT 'MANUAL' COMMENT '来源：MANUAL（手动）/ AUTO（自动生成）',
    `fixed_expense_id` BIGINT       DEFAULT NULL             COMMENT '关联的固定支出 ID',
    `created_at`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_bill_user_id` (`user_id`),
    KEY `idx_bill_date` (`date`),
    KEY `idx_bill_category_id` (`category_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='账单记录';

-- -----------------------------------------------------------
-- 8. 分类表
-- -----------------------------------------------------------
CREATE TABLE `category` (
    `id`            BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `user_id`       BIGINT          DEFAULT NULL             COMMENT '所属用户（NULL = 系统预设）',
    `name`          VARCHAR(50)     NOT NULL                 COMMENT '分类名称',
    `icon`          VARCHAR(50)     DEFAULT NULL             COMMENT '图标',
    `color`         VARCHAR(7)      DEFAULT NULL             COMMENT '颜色',
    `sort_order`    INT             NOT NULL DEFAULT 0       COMMENT '排序',
    `is_system`     TINYINT(1)      NOT NULL DEFAULT 0       COMMENT '是否为系统预设',
    PRIMARY KEY (`id`),
    KEY `idx_category_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='分类';

-- -----------------------------------------------------------
-- 9. 固定支出表
-- -----------------------------------------------------------
CREATE TABLE `fixed_expense` (
    `id`            BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `user_id`       BIGINT          NOT NULL                 COMMENT '所属用户',
    `amount`        DECIMAL(10,2)   NOT NULL                 COMMENT '金额',
    `category_id`   BIGINT          NOT NULL                 COMMENT '分类 ID',
    `name`          VARCHAR(100)    NOT NULL                 COMMENT '名称，如"话费"',
    `day_of_month`  INT             NOT NULL DEFAULT 1       COMMENT '每月几号生成',
    `is_active`     TINYINT(1)      NOT NULL DEFAULT 1       COMMENT '是否启用',
    `remark`        VARCHAR(200)    DEFAULT NULL             COMMENT '备注',
    `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_fixed_expense_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='固定支出';

-- ==========================================================
-- 初始数据：系统预设分类
-- ==========================================================
INSERT INTO `category` (`user_id`, `name`, `icon`, `color`, `sort_order`, `is_system`) VALUES
    (NULL, '餐饮', '🍜', '#E74C3C', 1, 1),
    (NULL, '交通', '🚌', '#3498DB', 2, 1),
    (NULL, '购物', '🛒', '#E91E63', 3, 1),
    (NULL, '娱乐', '🎮', '#9B59B6', 4, 1),
    (NULL, '学习', '📚', '#2ECC71', 5, 1),
    (NULL, '其他', '📦', '#95A5A6', 6, 1);

-- ==========================================================
-- 初始数据：默认管理员通过 DataInitializer 在应用启动时创建
-- （使用 BCrypt 正确加密，不是在 SQL 中写死 hash）
-- 默认账号：admin / youshu123
-- ==========================================================
