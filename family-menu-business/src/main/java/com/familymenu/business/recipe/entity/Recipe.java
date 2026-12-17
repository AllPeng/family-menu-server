package com.familymenu.business.recipe.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * 菜谱实体，对应表 biz_recipe。
 */
@Getter
@Setter
@TableName("biz_recipe")
public class Recipe {

    /**
     * 状态：草稿
     */
    public static final int STATUS_DRAFT = 0;

    /**
     * 状态：已发布
     */
    public static final int STATUS_PUBLISHED = 1;

    /**
     * 状态：已下架
     */
    public static final int STATUS_OFF_SHELF = 2;

    /**
     * 难度：简单
     */
    public static final int DIFFICULTY_EASY = 1;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 所属菜品ID
     */
    private Long dishId;

    /**
     * 菜谱名称
     */
    private String name;

    /**
     * 菜谱简介
     */
    private String description;

    /**
     * 难度：1简单，2中等，3困难
     */
    private Integer difficulty;

    /**
     * 准备时间，分钟
     */
    private Integer prepTime;

    /**
     * 烹饪时间，分钟
     */
    private Integer cookTime;

    /**
     * 标准份数
     */
    private Integer baseServings;

    /**
     * 状态：0草稿，1已发布，2已下架
     */
    private Integer status;

    /**
     * 排序值
     */
    private Integer sort;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
