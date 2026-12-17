package com.familymenu.web.vo;

import com.familymenu.business.recipe.entity.Recipe;
import java.time.LocalDateTime;
import lombok.Getter;

/**
 * 菜谱视图对象。
 */
@Getter
public class RecipeVo {

    private final Long id;

    private final Long dishId;

    private final String dishName;

    private final String name;

    private final String description;

    /**
     * 难度：1简单，2中等，3困难
     */
    private final Integer difficulty;

    private final Integer prepTime;

    private final Integer cookTime;

    private final Integer baseServings;

    /**
     * 状态：0草稿，1已发布，2已下架
     */
    private final Integer status;

    private final Integer sort;

    private final LocalDateTime updatedAt;

    private RecipeVo(Long id, Long dishId, String dishName, String name, String description,
                     Integer difficulty, Integer prepTime, Integer cookTime, Integer baseServings,
                     Integer status, Integer sort, LocalDateTime updatedAt) {
        this.id = id;
        this.dishId = dishId;
        this.dishName = dishName;
        this.name = name;
        this.description = description;
        this.difficulty = difficulty;
        this.prepTime = prepTime;
        this.cookTime = cookTime;
        this.baseServings = baseServings;
        this.status = status;
        this.sort = sort;
        this.updatedAt = updatedAt;
    }

    public static RecipeVo from(Recipe recipe, String dishName) {
        return new RecipeVo(
                recipe.getId(),
                recipe.getDishId(),
                dishName,
                recipe.getName(),
                recipe.getDescription(),
                recipe.getDifficulty(),
                recipe.getPrepTime(),
                recipe.getCookTime(),
                recipe.getBaseServings(),
                recipe.getStatus(),
                recipe.getSort(),
                recipe.getUpdatedAt());
    }
}
