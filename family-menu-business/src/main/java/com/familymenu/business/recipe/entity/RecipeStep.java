package com.familymenu.business.recipe.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * 菜谱步骤实体，对应表 biz_recipe_step（物理删除）。
 */
@Getter
@Setter
@TableName("biz_recipe_step")
public class RecipeStep {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 菜谱ID
     */
    private Long recipeId;

    /**
     * 步骤序号，从 1 开始
     */
    private Integer stepNo;

    /**
     * 步骤标题
     */
    private String title;

    /**
     * 步骤说明
     */
    private String content;

    /**
     * 预计耗时，分钟
     */
    private Integer duration;

    /**
     * 步骤图片地址
     */
    private String imageUrl;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
