
-- =====================================================
-- 家宴 Family Menu
-- V1 初始化数据库脚本
-- Database: MySQL 8.4
-- Character Set: utf8mb4
-- Total Tables: 14
-- =====================================================


-- =====================================================
-- 1. 用户表
-- =====================================================
CREATE TABLE `sys_user` (
                            `id` BIGINT NOT NULL COMMENT '用户ID',
                            `username` VARCHAR(50) NOT NULL COMMENT '登录账号',
                            `password` VARCHAR(255) NOT NULL COMMENT '密码哈希',
                            `nickname` VARCHAR(50) NOT NULL COMMENT '用户昵称',
                            `avatar` VARCHAR(500) DEFAULT NULL COMMENT '头像地址',
                            `phone` VARCHAR(20) DEFAULT NULL COMMENT '手机号',
                            `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1正常，0禁用',
                            `last_login_at` DATETIME DEFAULT NULL COMMENT '最近登录时间',
                            `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                            `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                            `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1删除',
                            PRIMARY KEY (`id`),
                            UNIQUE KEY `uk_username` (`username`),
                            UNIQUE KEY `uk_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';


-- =====================================================
-- 2. 家庭表
-- =====================================================
CREATE TABLE `biz_family` (
                              `id` BIGINT NOT NULL COMMENT '家庭ID',
                              `family_name` VARCHAR(100) NOT NULL COMMENT '家庭名称',
                              `owner_id` BIGINT NOT NULL COMMENT '家庭创建者用户ID',
                              `invite_code` VARCHAR(32) NOT NULL COMMENT '家庭邀请码',
                              `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1正常，0解散',
                              `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                              `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                              `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1删除',
                              PRIMARY KEY (`id`),
                              UNIQUE KEY `uk_invite_code` (`invite_code`),
                              KEY `idx_owner_id` (`owner_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='家庭表';


-- =====================================================
-- 3. 家庭成员表
-- =====================================================
CREATE TABLE `biz_family_member` (
                                     `id` BIGINT NOT NULL COMMENT '成员关系ID',
                                     `family_id` BIGINT NOT NULL COMMENT '家庭ID',
                                     `user_id` BIGINT NOT NULL COMMENT '用户ID',
                                     `role` VARCHAR(20) NOT NULL DEFAULT 'MEMBER' COMMENT '角色：OWNER/ADMIN/MEMBER',
                                     `status` TINYINT NOT NULL DEFAULT 1 COMMENT '成员状态：1正常，0已退出',
                                     `joined_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
                                     `left_at` DATETIME DEFAULT NULL COMMENT '退出时间',
                                     `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                     `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                                     `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1删除',
                                     `active_user_id` BIGINT GENERATED ALWAYS AS (
                                         CASE
                                             WHEN `status` = 1 AND `deleted` = 0 THEN `user_id`
                                             ELSE NULL
                                             END
                                         ) STORED COMMENT '当前有效用户ID',
                                     PRIMARY KEY (`id`),
                                     UNIQUE KEY `uk_active_user_id` (`active_user_id`),
                                     KEY `idx_family_id` (`family_id`),
                                     KEY `idx_user_id` (`user_id`),
                                     KEY `idx_family_status` (`family_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='家庭成员表';


-- =====================================================
-- 4. 菜品表
-- =====================================================
CREATE TABLE `biz_dish` (
                            `id` BIGINT NOT NULL COMMENT '菜品ID',
                            `name` VARCHAR(100) NOT NULL COMMENT '菜品名称',
                            `category` VARCHAR(50) DEFAULT NULL COMMENT '菜品分类',
                            `description` VARCHAR(500) DEFAULT NULL COMMENT '菜品简介',
                            `cover_url` VARCHAR(500) DEFAULT NULL COMMENT '菜品封面地址',
                            `sort` INT NOT NULL DEFAULT 0 COMMENT '排序值',
                            `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0下架，1上架',
                            `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                            `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                            `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1删除',
                            PRIMARY KEY (`id`),
                            UNIQUE KEY `uk_dish_name` (`name`),
                            KEY `idx_category_status` (`category`, `status`),
                            KEY `idx_status_sort` (`status`, `sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='菜品表';


-- =====================================================
-- 5. 菜谱表
-- =====================================================
CREATE TABLE `biz_recipe` (
                              `id` BIGINT NOT NULL COMMENT '菜谱ID',
                              `dish_id` BIGINT NOT NULL COMMENT '所属菜品ID',
                              `name` VARCHAR(100) NOT NULL COMMENT '菜谱名称',
                              `description` VARCHAR(1000) DEFAULT NULL COMMENT '菜谱简介',
                              `difficulty` TINYINT NOT NULL DEFAULT 1 COMMENT '难度：1简单，2中等，3困难',
                              `prep_time` INT DEFAULT NULL COMMENT '准备时间，分钟',
                              `cook_time` INT DEFAULT NULL COMMENT '烹饪时间，分钟',
                              `base_servings` INT NOT NULL DEFAULT 2 COMMENT '标准份数',
                              `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0草稿，1已发布，2已下架',
                              `sort` INT NOT NULL DEFAULT 0 COMMENT '排序值',
                              `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                              `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                              `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1删除',
                              PRIMARY KEY (`id`),
                              KEY `idx_dish_id` (`dish_id`),
                              KEY `idx_status_sort` (`status`, `sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='菜谱表';


-- =====================================================
-- 6. 菜谱步骤表
-- =====================================================
CREATE TABLE `biz_recipe_step` (
                                   `id` BIGINT NOT NULL COMMENT '步骤ID',
                                   `recipe_id` BIGINT NOT NULL COMMENT '菜谱ID',
                                   `step_no` INT NOT NULL COMMENT '步骤序号',
                                   `title` VARCHAR(100) DEFAULT NULL COMMENT '步骤标题',
                                   `content` TEXT NOT NULL COMMENT '步骤说明',
                                   `duration` INT DEFAULT NULL COMMENT '预计耗时，分钟',
                                   `image_url` VARCHAR(500) DEFAULT NULL COMMENT '步骤图片地址',
                                   `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                   `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                                   PRIMARY KEY (`id`),
                                   UNIQUE KEY `uk_recipe_step` (`recipe_id`, `step_no`),
                                   KEY `idx_recipe_id` (`recipe_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='菜谱步骤表';


-- =====================================================
-- 7. 菜谱食材表
-- =====================================================
CREATE TABLE `biz_recipe_ingredient` (
                                         `id` BIGINT NOT NULL COMMENT '食材ID',
                                         `recipe_id` BIGINT NOT NULL COMMENT '菜谱ID',
                                         `ingredient_name` VARCHAR(100) NOT NULL COMMENT '食材显示名称',
                                         `ingredient_key` VARCHAR(100) NOT NULL COMMENT '标准食材名称',
                                         `amount` DECIMAL(10,2) DEFAULT NULL COMMENT '食材用量',
                                         `unit` VARCHAR(20) NOT NULL COMMENT '单位：g、kg、ml、个、适量等',
                                         `is_essential` TINYINT NOT NULL DEFAULT 1 COMMENT '是否必需：1是，0否',
                                         `remark` VARCHAR(255) DEFAULT NULL COMMENT '食材备注',
                                         `sort` INT NOT NULL DEFAULT 0 COMMENT '排序值',
                                         `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                         `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                                         PRIMARY KEY (`id`),
                                         KEY `idx_recipe_id` (`recipe_id`),
                                         KEY `idx_ingredient_key` (`ingredient_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='菜谱食材表';


-- =====================================================
-- 8. 菜谱媒体表
-- =====================================================
CREATE TABLE `biz_recipe_media` (
                                    `id` BIGINT NOT NULL COMMENT '媒体ID',
                                    `recipe_id` BIGINT NOT NULL COMMENT '菜谱ID',
                                    `media_type` VARCHAR(20) NOT NULL COMMENT '媒体类型：IMAGE/VIDEO',
                                    `media_url` VARCHAR(500) NOT NULL COMMENT '媒体资源地址',
                                    `thumbnail_url` VARCHAR(500) DEFAULT NULL COMMENT '缩略图地址',
                                    `is_cover` TINYINT NOT NULL DEFAULT 0 COMMENT '是否封面：1是，0否',
                                    `sort` INT NOT NULL DEFAULT 0 COMMENT '排序值',
                                    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                    PRIMARY KEY (`id`),
                                    KEY `idx_recipe_id` (`recipe_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='菜谱媒体表';


-- =====================================================
-- 9. 菜谱收藏表
-- =====================================================
CREATE TABLE `biz_recipe_favorite` (
                                       `id` BIGINT NOT NULL COMMENT '收藏ID',
                                       `recipe_id` BIGINT NOT NULL COMMENT '菜谱ID',
                                       `user_id` BIGINT NOT NULL COMMENT '用户ID',
                                       `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
                                       PRIMARY KEY (`id`),
                                       UNIQUE KEY `uk_recipe_user` (`recipe_id`, `user_id`),
                                       KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='菜谱收藏表';


-- =====================================================
-- 10. 每日菜单表
-- =====================================================
CREATE TABLE `biz_menu` (
                            `id` BIGINT NOT NULL COMMENT '菜单ID',
                            `family_id` BIGINT NOT NULL COMMENT '家庭ID',
                            `menu_date` DATE NOT NULL COMMENT '用餐日期',
                            `meal_type` VARCHAR(20) NOT NULL COMMENT '用餐时段：BREAKFAST/LUNCH/DINNER',
                            `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0草稿，1已提交，2已确认',
                            `creator_id` BIGINT NOT NULL COMMENT '创建人ID',
                            `confirmer_id` BIGINT DEFAULT NULL COMMENT '确认人ID',
                            `confirmed_at` DATETIME DEFAULT NULL COMMENT '确认时间',
                            `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
                            `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                            `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                            PRIMARY KEY (`id`),
                            UNIQUE KEY `uk_family_date_meal` (`family_id`, `menu_date`, `meal_type`),
                            KEY `idx_family_date` (`family_id`, `menu_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='每日菜单表';


-- =====================================================
-- 11. 菜单明细表
-- =====================================================
CREATE TABLE `biz_menu_item` (
                                 `id` BIGINT NOT NULL COMMENT '菜单明细ID',
                                 `menu_id` BIGINT NOT NULL COMMENT '菜单ID',
                                 `dish_id` BIGINT NOT NULL COMMENT '菜品ID',
                                 `recipe_id` BIGINT NOT NULL COMMENT '菜谱ID',
                                 `dish_name_snapshot` VARCHAR(100) NOT NULL COMMENT '菜品名称快照',
                                 `recipe_name_snapshot` VARCHAR(100) NOT NULL COMMENT '菜谱名称快照',
                                 `recipe_base_servings_snapshot` INT NOT NULL COMMENT '菜谱标准份数快照',
                                 `servings` INT NOT NULL DEFAULT 2 COMMENT '实际制作份数',
                                 `added_by` BIGINT NOT NULL COMMENT '添加人ID',
                                 `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
                                 `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                 `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                                 PRIMARY KEY (`id`),
                                 KEY `idx_menu_id` (`menu_id`),
                                 KEY `idx_recipe_id` (`recipe_id`),
                                 KEY `idx_dish_id` (`dish_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='菜单明细表';


-- =====================================================
-- 12. 采购清单表
-- =====================================================
CREATE TABLE `biz_shopping_list` (
                                     `id` BIGINT NOT NULL COMMENT '采购清单ID',
                                     `family_id` BIGINT NOT NULL COMMENT '家庭ID',
                                     `menu_id` BIGINT NOT NULL COMMENT '菜单ID',
                                     `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0待采购，1采购中，2已完成',
                                     `generated_at` DATETIME DEFAULT NULL COMMENT '清单生成时间',
                                     `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                     `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                                     PRIMARY KEY (`id`),
                                     UNIQUE KEY `uk_menu_id` (`menu_id`),
                                     KEY `idx_family_id` (`family_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='采购清单表';


-- =====================================================
-- 13. 采购明细表
-- =====================================================
CREATE TABLE `biz_shopping_item` (
                                     `id` BIGINT NOT NULL COMMENT '采购明细ID',
                                     `shopping_list_id` BIGINT NOT NULL COMMENT '采购清单ID',
                                     `ingredient_name` VARCHAR(100) NOT NULL COMMENT '食材显示名称',
                                     `ingredient_key` VARCHAR(100) NOT NULL COMMENT '标准食材名称',
                                     `amount` DECIMAL(10,2) DEFAULT NULL COMMENT '采购数量',
                                     `unit` VARCHAR(20) NOT NULL COMMENT '单位',
                                     `is_purchased` TINYINT NOT NULL DEFAULT 0 COMMENT '是否已购买：0否，1是',
                                     `purchased_by` BIGINT DEFAULT NULL COMMENT '购买人ID',
                                     `purchased_at` DATETIME DEFAULT NULL COMMENT '购买时间',
                                     `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
                                     `sort` INT NOT NULL DEFAULT 0 COMMENT '排序值',
                                     `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                     `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                                     PRIMARY KEY (`id`),
                                     KEY `idx_shopping_list_id` (`shopping_list_id`),
                                     KEY `idx_ingredient_key` (`ingredient_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='采购明细表';


-- =====================================================
-- 14. 家庭任务表
-- =====================================================
CREATE TABLE `biz_family_task` (
                                   `id` BIGINT NOT NULL COMMENT '任务ID',
                                   `family_id` BIGINT NOT NULL COMMENT '家庭ID',
                                   `menu_id` BIGINT NOT NULL COMMENT '关联菜单ID',
                                   `shopping_list_id` BIGINT DEFAULT NULL COMMENT '采购清单ID',
                                   `task_type` VARCHAR(20) NOT NULL DEFAULT 'SHOPPING' COMMENT '任务类型：SHOPPING/COOKING',
                                   `title` VARCHAR(100) NOT NULL COMMENT '任务名称',
                                   `assignee_id` BIGINT NOT NULL COMMENT '负责人用户ID',
                                   `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0待确认，1已领取，2进行中，3已完成',
                                   `accepted_at` DATETIME DEFAULT NULL COMMENT '认领时间',
                                   `started_at` DATETIME DEFAULT NULL COMMENT '开始时间',
                                   `completed_at` DATETIME DEFAULT NULL COMMENT '完成时间',
                                   `creator_id` BIGINT NOT NULL COMMENT '任务创建人ID',
                                   `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
                                   `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                   `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                                   PRIMARY KEY (`id`),
                                   KEY `idx_family_id` (`family_id`),
                                   KEY `idx_assignee_status` (`assignee_id`, `status`),
                                   KEY `idx_menu_id` (`menu_id`),
                                   KEY `idx_shopping_list_id` (`shopping_list_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='家庭任务表';
