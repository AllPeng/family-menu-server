package com.familymenu.business.recipe.dto;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * 食材汇总信息：按标准食材名称聚合菜谱中的食材使用情况。
 */
@Getter
@Setter
public class IngredientSummary {

    /**
     * 标准食材名称
     */
    private String ingredientKey;

    /**
     * 食材显示名称
     */
    private String ingredientName;

    /**
     * 使用过的单位，多个单位以 / 分隔
     */
    private String units;

    /**
     * 关联菜谱数量
     */
    private Long recipeCount;

    /**
     * 最近更新时间
     */
    private LocalDateTime updatedAt;
}
