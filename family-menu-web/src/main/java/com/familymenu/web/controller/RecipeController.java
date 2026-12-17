package com.familymenu.web.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.familymenu.business.dish.entity.Dish;
import com.familymenu.business.dish.service.DishService;
import com.familymenu.business.recipe.dto.RecipeDetail;
import com.familymenu.business.recipe.entity.Recipe;
import com.familymenu.business.recipe.entity.RecipeIngredient;
import com.familymenu.business.recipe.entity.RecipeStep;
import com.familymenu.business.recipe.service.RecipeService;
import com.familymenu.common.api.PageResult;
import com.familymenu.common.api.Result;
import com.familymenu.web.dto.RecipeSaveRequest;
import com.familymenu.web.vo.RecipeDetailVo;
import com.familymenu.web.vo.RecipeIngredientVo;
import com.familymenu.web.vo.RecipeStepVo;
import com.familymenu.web.vo.RecipeVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 菜谱管理接口。
 */
@Tag(name = "菜谱管理接口")
@RestController
@RequestMapping("/recipes")
public class RecipeController {

    private final RecipeService recipeService;
    private final DishService dishService;

    public RecipeController(RecipeService recipeService, DishService dishService) {
        this.recipeService = recipeService;
        this.dishService = dishService;
    }

    @Operation(summary = "分页查询菜谱")
    @GetMapping
    public Result<PageResult<RecipeVo>> pageRecipes(
            @RequestParam(value = "page", defaultValue = "1") long page,
            @RequestParam(value = "size", defaultValue = "10") long size,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "status", required = false) Integer status) {
        IPage<Recipe> recipePage = recipeService.pageRecipes(keyword, status, page, size);
        List<Recipe> recipes = recipePage.getRecords();
        Set<Long> dishIds = recipes.stream().map(Recipe::getDishId).collect(Collectors.toSet());
        Map<Long, Dish> dishMap = dishService.mapByIds(dishIds);
        List<RecipeVo> records = recipes.stream()
                .map(recipe -> RecipeVo.from(recipe, dishName(recipe.getDishId(), dishMap)))
                .toList();
        return Result.success(PageResult.of(
                records,
                recipePage.getTotal(),
                recipePage.getCurrent(),
                recipePage.getSize()));
    }

    @Operation(summary = "查询菜谱详情（含步骤和食材）")
    @GetMapping("/{id}")
    public Result<RecipeDetailVo> getRecipe(@PathVariable("id") Long id) {
        RecipeDetail detail = recipeService.getDetail(id);
        Recipe recipe = detail.getRecipe();
        Map<Long, Dish> dishMap = dishService.mapByIds(List.of(recipe.getDishId()));
        RecipeVo recipeVo = RecipeVo.from(recipe, dishName(recipe.getDishId(), dishMap));
        List<RecipeStepVo> steps = detail.getSteps().stream()
                .map(RecipeStepVo::from)
                .toList();
        List<RecipeIngredientVo> ingredients = detail.getIngredients().stream()
                .map(RecipeIngredientVo::from)
                .toList();
        return Result.success(new RecipeDetailVo(recipeVo, steps, ingredients));
    }

    @Operation(summary = "新增菜谱（含步骤和食材）")
    @PostMapping
    public Result<RecipeDetailVo> createRecipe(@Valid @RequestBody RecipeSaveRequest request) {
        Recipe recipe = recipeService.createRecipe(
                toRecipe(request),
                toSteps(request),
                toIngredients(request));
        return Result.success(getRecipe(recipe.getId()).getData());
    }

    @Operation(summary = "更新菜谱（步骤和食材整体替换）")
    @PutMapping("/{id}")
    public Result<RecipeDetailVo> updateRecipe(
            @PathVariable("id") Long id,
            @Valid @RequestBody RecipeSaveRequest request) {
        recipeService.updateRecipe(id, toRecipe(request), toSteps(request), toIngredients(request));
        return Result.success(getRecipe(id).getData());
    }

    @Operation(summary = "删除菜谱")
    @DeleteMapping("/{id}")
    public Result<Void> deleteRecipe(@PathVariable("id") Long id) {
        recipeService.deleteRecipe(id);
        return Result.success();
    }

    private String dishName(Long dishId, Map<Long, Dish> dishMap) {
        Dish dish = dishMap.get(dishId);
        return dish == null ? null : dish.getName();
    }

    private Recipe toRecipe(RecipeSaveRequest request) {
        Recipe recipe = new Recipe();
        recipe.setDishId(request.getDishId());
        recipe.setName(request.getName());
        recipe.setDescription(request.getDescription());
        recipe.setDifficulty(request.getDifficulty());
        recipe.setPrepTime(request.getPrepTime());
        recipe.setCookTime(request.getCookTime());
        recipe.setBaseServings(request.getBaseServings());
        recipe.setStatus(request.getStatus());
        recipe.setSort(request.getSort());
        return recipe;
    }

    private List<RecipeStep> toSteps(RecipeSaveRequest request) {
        if (request.getSteps() == null) {
            return List.of();
        }
        return request.getSteps().stream().map(stepRequest -> {
            RecipeStep step = new RecipeStep();
            step.setTitle(stepRequest.getTitle());
            step.setContent(stepRequest.getContent().trim());
            step.setDuration(stepRequest.getDuration());
            step.setImageUrl(stepRequest.getImageUrl());
            return step;
        }).toList();
    }

    private List<RecipeIngredient> toIngredients(RecipeSaveRequest request) {
        if (request.getIngredients() == null) {
            return List.of();
        }
        return request.getIngredients().stream().map(ingredientRequest -> {
            RecipeIngredient ingredient = new RecipeIngredient();
            ingredient.setIngredientName(ingredientRequest.getIngredientName());
            ingredient.setIngredientKey(ingredientRequest.getIngredientKey());
            ingredient.setAmount(ingredientRequest.getAmount());
            ingredient.setUnit(ingredientRequest.getUnit());
            ingredient.setIsEssential(ingredientRequest.getIsEssential());
            ingredient.setRemark(ingredientRequest.getRemark());
            return ingredient;
        }).toList();
    }
}
