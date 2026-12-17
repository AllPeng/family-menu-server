package com.familymenu.web.vo;

import com.familymenu.business.recipe.entity.RecipeIngredient;
import java.math.BigDecimal;
import lombok.Getter;

/**
 * 菜谱食材视图对象。
 */
@Getter
public class RecipeIngredientVo {

    private final Long id;

    private final String ingredientName;

    private final String ingredientKey;

    private final BigDecimal amount;

    private final String unit;

    /**
     * 是否必需：1是，0否
     */
    private final Integer isEssential;

    private final String remark;

    private final Integer sort;

    private RecipeIngredientVo(Long id, String ingredientName, String ingredientKey, BigDecimal amount,
                               String unit, Integer isEssential, String remark, Integer sort) {
        this.id = id;
        this.ingredientName = ingredientName;
        this.ingredientKey = ingredientKey;
        this.amount = amount;
        this.unit = unit;
        this.isEssential = isEssential;
        this.remark = remark;
        this.sort = sort;
    }

    public static RecipeIngredientVo from(RecipeIngredient ingredient) {
        return new RecipeIngredientVo(
                ingredient.getId(),
                ingredient.getIngredientName(),
                ingredient.getIngredientKey(),
                ingredient.getAmount(),
                ingredient.getUnit(),
                ingredient.getIsEssential(),
                ingredient.getRemark(),
                ingredient.getSort());
    }
}
