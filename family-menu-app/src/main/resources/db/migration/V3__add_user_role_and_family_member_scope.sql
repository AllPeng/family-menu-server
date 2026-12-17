-- =====================================================
-- 家宴 Family Menu
-- V2：用户系统角色与家庭成员唯一约束范围调整
-- =====================================================

-- 1. 用户表增加系统角色（后台管理仅 ADMIN 可登录，普通用户仅小程序使用）
ALTER TABLE `sys_user`
    ADD COLUMN `role` VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT '系统角色：ADMIN 管理员，USER 普通用户' AFTER `phone`;

-- 现有 admin 账号设为管理员
UPDATE `sys_user` SET `role` = 'ADMIN' WHERE `username` = 'admin';

-- 2. 家庭成员表：唯一约束由“一个用户全平台只能有一条活跃成员记录”调整为“同一用户在同一家庭内只能有一条活跃成员记录”，
--    以支持管理员创建多个家庭以及一个用户属于多个家庭
ALTER TABLE `biz_family_member`
    DROP INDEX `uk_active_user_id`,
    DROP COLUMN `active_user_id`,
    ADD COLUMN `active_member_key` VARCHAR(64) GENERATED ALWAYS AS (
        CASE
            WHEN `status` = 1 AND `deleted` = 0 THEN CONCAT(`family_id`, '-', `user_id`)
            ELSE NULL
            END
        ) STORED COMMENT '当前有效家庭成员唯一键',
    ADD UNIQUE KEY `uk_active_member` (`active_member_key`);
