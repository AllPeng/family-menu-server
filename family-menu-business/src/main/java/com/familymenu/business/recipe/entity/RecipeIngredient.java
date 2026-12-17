package com.familymenu.business.recipe.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * 菜谱食材实体，对应表 biz_recipe_ingredient（物理删除）。
 */
@Getter
@Setter
@TableName("biz_recipe_ingredient")
public class RecipeIngredient {

    /**
     * 是否必需：是
     */
    public static final int ESSENTIAL_YES = 1;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 菜谱ID
     */
    private Long recipeId;

    /**
     * 食材显示名称
     */
    private String ingredientName;

    /**
     * 标准食材名称（用于采购清单聚合）
     */
    private String ingredientKey;

    /**
     * 食材用量
     */
    private BigDecimal amount;

    /**
     * 单位：g、kg、ml、个、适量等
     */
    private String unit;

    /**
     * 是否必需：1是，0否
     */
    private Integer isEssential;

    /**
     * 食材备注
     */
    private String remark;

    /**
     * 排序值
     */
    private Integer sort;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
