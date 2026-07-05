-- V3__add_bill_template.sql
-- 快速记账模板表

CREATE TABLE `bill_template` (
    `id`            BIGINT          NOT NULL AUTO_INCREMENT  COMMENT '主键',
    `user_id`       BIGINT          NOT NULL                 COMMENT '所属用户',
    `name`          VARCHAR(50)     NOT NULL                 COMMENT '模板名称',
    `amount`        DECIMAL(10,2)   NOT NULL                 COMMENT '默认金额',
    `category_id`   BIGINT          NOT NULL                 COMMENT '分类 ID',
    `sort_order`    INT             NOT NULL DEFAULT 0       COMMENT '排序序号',
    `created_at`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_bill_template_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='快速记账模板';
