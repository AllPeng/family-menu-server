package com.familymenu.web.vo;

import com.familymenu.business.menu.entity.MenuItem;
import java.time.LocalDateTime;
import lombok.Getter;

/**
 * 菜单明细视图对象。
 */
@Getter
public class MenuItemVo {

    private final Long id;

    private final Long menuId;

    private final Long dishId;

    private final Long recipeId;

    private final String dishName;

    private final String recipeName;

    private final Integer baseServings;

    private final Integer servings;

    private final Long addedBy;

    private final String remark;

    private final LocalDateTime createdAt;

    private MenuItemVo(Long id, Long menuId, Long dishId, Long recipeId, String dishName,
                       String recipeName, Integer baseServings, Integer servings, Long addedBy,
                       String remark, LocalDateTime createdAt) {
        this.id = id;
        this.menuId = menuId;
        this.dishId = dishId;
        this.recipeId = recipeId;
        this.dishName = dishName;
        this.recipeName = recipeName;
        this.baseServings = baseServings;
        this.servings = servings;
        this.addedBy = addedBy;
        this.remark = remark;
        this.createdAt = createdAt;
    }

    public static MenuItemVo from(MenuItem item) {
        return new MenuItemVo(
                item.getId(),
                item.getMenuId(),
                item.getDishId(),
                item.getRecipeId(),
                item.getDishNameSnapshot(),
                item.getRecipeNameSnapshot(),
                item.getRecipeBaseServingsSnapshot(),
                item.getServings(),
                item.getAddedBy(),
                item.getRemark(),
                item.getCreatedAt());
    }
}
