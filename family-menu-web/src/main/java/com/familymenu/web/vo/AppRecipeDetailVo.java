package com.familymenu.web.vo;

import java.util.List;
import lombok.Getter;

/**
 * 小程序端菜谱详情视图对象。
 */
@Getter
public class AppRecipeDetailVo {

    private final AppRecipeVo recipe;

    private final List<RecipeStepVo> steps;

    private final List<RecipeIngredientVo> ingredients;

    public AppRecipeDetailVo(AppRecipeVo recipe, List<RecipeStepVo> steps,
                             List<RecipeIngredientVo> ingredients) {
        this.recipe = recipe;
        this.steps = steps;
        this.ingredients = ingredients;
    }
}
