-- 家庭任务支持先发布后领取：解除菜单与负责人必填约束，补充菜谱关联与取消时间
ALTER TABLE `biz_family_task`
    MODIFY COLUMN `menu_id` BIGINT DEFAULT NULL COMMENT '关联菜单ID（预留，可为空）',
    MODIFY COLUMN `assignee_id` BIGINT DEFAULT NULL COMMENT '领取人用户ID（待领取时为空）',
    MODIFY COLUMN `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0待领取，1已领取，2已完成，3已取消',
    ADD COLUMN `recipe_id` BIGINT DEFAULT NULL COMMENT '关联菜谱ID（做菜任务可为空）' AFTER `shopping_list_id`,
    ADD COLUMN `cancelled_at` DATETIME DEFAULT NULL COMMENT '取消时间' AFTER `completed_at`,
    ADD KEY `idx_family_status` (`family_id`, `status`);
