package com.familymenu.web.vo;

import com.familymenu.business.recipe.dto.IngredientSummary;
import java.time.LocalDateTime;
import lombok.Getter;

/**
 * 食材汇总视图对象。
 */
@Getter
public class IngredientVo {

    private final String ingredientKey;

    private final String ingredientName;

    /**
     * 使用过的单位，多个单位以 / 分隔
     */
    private final String units;

    private final long recipeCount;

    private final LocalDateTime updatedAt;

    private IngredientVo(String ingredientKey, String ingredientName, String units,
                         long recipeCount, LocalDateTime updatedAt) {
        this.ingredientKey = ingredientKey;
        this.ingredientName = ingredientName;
        this.units = units;
        this.recipeCount = recipeCount;
        this.updatedAt = updatedAt;
    }

    public static IngredientVo from(IngredientSummary summary) {
        return new IngredientVo(
                summary.getIngredientKey(),
                summary.getIngredientName(),
                summary.getUnits(),
                summary.getRecipeCount() == null ? 0L : summary.getRecipeCount(),
                summary.getUpdatedAt());
    }
}
