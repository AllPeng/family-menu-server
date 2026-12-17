package com.familymenu.business.recipe.dto;

import com.familymenu.business.recipe.entity.Recipe;
import com.familymenu.business.recipe.entity.RecipeIngredient;
import com.familymenu.business.recipe.entity.RecipeStep;
import java.util.List;
import lombok.Getter;

/**
 * 菜谱详情：菜谱基础信息 + 步骤 + 食材。
 */
@Getter
public class RecipeDetail {

    private final Recipe recipe;

    private final List<RecipeStep> steps;

    private final List<RecipeIngredient> ingredients;

    public RecipeDetail(Recipe recipe, List<RecipeStep> steps, List<RecipeIngredient> ingredients) {
        this.recipe = recipe;
        this.steps = steps;
        this.ingredients = ingredients;
    }
}
