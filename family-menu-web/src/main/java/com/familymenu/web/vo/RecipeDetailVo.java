package com.familymenu.web.vo;

import java.util.List;
import lombok.Getter;

/**
 * 菜谱详情视图对象。
 */
@Getter
public class RecipeDetailVo {

    private final RecipeVo recipe;

    private final List<RecipeStepVo> steps;

    private final List<RecipeIngredientVo> ingredients;

    public RecipeDetailVo(RecipeVo recipe, List<RecipeStepVo> steps, List<RecipeIngredientVo> ingredients) {
        this.recipe = recipe;
        this.steps = steps;
        this.ingredients = ingredients;
    }
}
