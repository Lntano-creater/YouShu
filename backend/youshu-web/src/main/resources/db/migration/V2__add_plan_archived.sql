-- V2__add_plan_archived.sql
ALTER TABLE `plan`
    ADD COLUMN `is_archived` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否已归档'
    AFTER `status`;
