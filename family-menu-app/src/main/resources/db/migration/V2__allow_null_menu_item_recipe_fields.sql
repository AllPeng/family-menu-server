-- =====================================================
-- V2: 菜单明细允许选择未关联菜谱的菜品
-- recipe_id、recipe_name_snapshot、recipe_base_servings_snapshot 允许为 NULL
-- =====================================================
ALTER TABLE `biz_menu_item`
    MODIFY COLUMN `recipe_id` BIGINT NULL COMMENT '菜谱ID',
    MODIFY COLUMN `recipe_name_snapshot` VARCHAR(100) NULL COMMENT '菜谱名称快照',
    MODIFY COLUMN `recipe_base_servings_snapshot` INT NULL COMMENT '菜谱标准份数快照';
