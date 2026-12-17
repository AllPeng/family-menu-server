-- =====================================================
-- V7: 采购清单按家庭+日期生成，支持汇总当天全部菜单
-- menu_id 改为预留可空，新增 list_date 与家庭日期唯一索引
-- =====================================================
ALTER TABLE `biz_shopping_list`
    MODIFY COLUMN `menu_id` BIGINT DEFAULT NULL COMMENT '关联菜单ID（预留，可为空）',
    ADD COLUMN `list_date` DATE DEFAULT NULL COMMENT '采购日期' AFTER `menu_id`,
    DROP INDEX `uk_menu_id`,
    ADD UNIQUE KEY `uk_family_date` (`family_id`, `list_date`);
