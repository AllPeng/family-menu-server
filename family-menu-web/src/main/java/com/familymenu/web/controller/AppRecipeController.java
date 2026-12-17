package com.familymenu.web.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.familymenu.business.dish.entity.Dish;
import com.familymenu.business.dish.service.DishService;
import com.familymenu.business.recipe.dto.RecipeDetail;
import com.familymenu.business.recipe.entity.Recipe;
import com.familymenu.business.recipe.service.RecipeService;
import com.familymenu.common.api.PageResult;
import com.familymenu.common.api.Result;
import com.familymenu.common.exception.BusinessException;
import com.familymenu.common.exception.ErrorCode;
import com.familymenu.web.vo.AppRecipeDetailVo;
import com.familymenu.web.vo.AppRecipeVo;
import com.familymenu.web.vo.RecipeIngredientVo;
import com.familymenu.web.vo.RecipeStepVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序端菜谱浏览接口：仅展示已发布菜谱。
 */
@Tag(name = "小程序菜谱接口")
@RestController
@RequestMapping("/app/recipes")
public class AppRecipeController {

    private final RecipeService recipeService;
    private final DishService dishService;

    public AppRecipeController(RecipeService recipeService, DishService dishService) {
        this.recipeService = recipeService;
        this.dishService = dishService;
    }

    @Operation(summary = "分页查询已发布菜谱")
    @GetMapping
    public Result<PageResult<AppRecipeVo>> pageRecipes(
            @RequestParam(value = "page", defaultValue = "1") long page,
            @RequestParam(value = "size", defaultValue = "10") long size,
            @RequestParam(value = "keyword", required = false) String keyword) {
        IPage<Recipe> recipePage = recipeService.pagePublishedRecipes(keyword, page, size);
        List<Recipe> recipes = recipePage.getRecords();
        Set<Long> dishIds = recipes.stream().map(Recipe::getDishId).collect(Collectors.toSet());
        Map<Long, Dish> dishMap = dishService.mapByIds(dishIds);
        List<AppRecipeVo> records = recipes.stream()
                .map(recipe -> AppRecipeVo.from(recipe, dishMap.get(recipe.getDishId())))
                .toList();
        return Result.success(PageResult.of(
                records,
                recipePage.getTotal(),
                recipePage.getCurrent(),
                recipePage.getSize()));
    }

    @Operation(summary = "查询已发布菜谱详情（含步骤和食材）")
    @GetMapping("/{id}")
    public Result<AppRecipeDetailVo> getRecipe(@PathVariable("id") Long id) {
        RecipeDetail detail = recipeService.getDetail(id);
        Recipe recipe = detail.getRecipe();
        if (!Integer.valueOf(Recipe.STATUS_PUBLISHED).equals(recipe.getStatus())) {
            throw new BusinessException(ErrorCode.RECIPE_NOT_FOUND);
        }
        Dish dish = dishService.getById(recipe.getDishId());
        AppRecipeVo recipeVo = AppRecipeVo.from(recipe, dish);
        List<RecipeStepVo> steps = detail.getSteps().stream().map(RecipeStepVo::from).toList();
        List<RecipeIngredientVo> ingredients = detail.getIngredients().stream()
                .map(RecipeIngredientVo::from)
                .toList();
        return Result.success(new AppRecipeDetailVo(recipeVo, steps, ingredients));
    }
}
