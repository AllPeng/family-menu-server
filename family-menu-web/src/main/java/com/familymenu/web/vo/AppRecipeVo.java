package com.familymenu.web.vo;

import com.familymenu.business.dish.entity.Dish;
import com.familymenu.business.recipe.entity.Recipe;
import lombok.Getter;

/**
 * 小程序端菜谱视图对象（仅已发布菜谱，含所属菜品封面）。
 */
@Getter
public class AppRecipeVo {

    private final Long id;

    private final Long dishId;

    private final String dishName;

    /**
     * 菜品封面地址，可能为空
     */
    private final String coverUrl;

    private final String name;

    private final String description;

    /**
     * 难度：1简单，2中等，3困难
     */
    private final Integer difficulty;

    private final Integer prepTime;

    private final Integer cookTime;

    private final Integer baseServings;

    private final Integer sort;

    private AppRecipeVo(Long id, Long dishId, String dishName, String coverUrl, String name,
                        String description, Integer difficulty, Integer prepTime, Integer cookTime,
                        Integer baseServings, Integer sort) {
        this.id = id;
        this.dishId = dishId;
        this.dishName = dishName;
        this.coverUrl = coverUrl;
        this.name = name;
        this.description = description;
        this.difficulty = difficulty;
        this.prepTime = prepTime;
        this.cookTime = cookTime;
        this.baseServings = baseServings;
        this.sort = sort;
    }

    public static AppRecipeVo from(Recipe recipe, Dish dish) {
        return new AppRecipeVo(
                recipe.getId(),
                recipe.getDishId(),
                dish == null ? null : dish.getName(),
                dish == null ? null : dish.getCoverUrl(),
                recipe.getName(),
                recipe.getDescription(),
                recipe.getDifficulty(),
                recipe.getPrepTime(),
                recipe.getCookTime(),
                recipe.getBaseServings(),
                recipe.getSort());
    }
}
