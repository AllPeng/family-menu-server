package com.familymenu.business.menu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * 菜单明细实体，对应表 biz_menu_item（物理删除）。
 */
@Getter
@Setter
@TableName("biz_menu_item")
public class MenuItem {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 菜单ID
     */
    private Long menuId;

    /**
     * 菜品ID
     */
    private Long dishId;

    /**
     * 菜谱ID
     */
    private Long recipeId;

    /**
     * 菜品名称快照
     */
    private String dishNameSnapshot;

    /**
     * 菜谱名称快照
     */
    private String recipeNameSnapshot;

    /**
     * 菜谱标准份数快照
     */
    private Integer recipeBaseServingsSnapshot;

    /**
     * 实际制作份数
     */
    private Integer servings;

    /**
     * 添加人ID
     */
    private Long addedBy;

    /**
     * 备注
     */
    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
