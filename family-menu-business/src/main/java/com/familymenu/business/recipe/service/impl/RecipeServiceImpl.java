package com.familymenu.business.recipe.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.familymenu.business.dish.service.DishService;
import com.familymenu.business.recipe.dto.RecipeDetail;
import com.familymenu.business.recipe.entity.Recipe;
import com.familymenu.business.recipe.entity.RecipeIngredient;
import com.familymenu.business.recipe.entity.RecipeStep;
import com.familymenu.business.recipe.mapper.RecipeIngredientMapper;
import com.familymenu.business.recipe.mapper.RecipeMapper;
import com.familymenu.business.recipe.mapper.RecipeStepMapper;
import com.familymenu.business.recipe.service.RecipeService;
import com.familymenu.common.exception.BusinessException;
import com.familymenu.common.exception.ErrorCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 菜谱服务实现。
 */
@Service
@RequiredArgsConstructor
public class RecipeServiceImpl implements RecipeService {

    private final RecipeMapper recipeMapper;
    private final RecipeStepMapper recipeStepMapper;
    private final RecipeIngredientMapper recipeIngredientMapper;
    private final DishService dishService;

    /**
     * 单页最大查询条数
     */
    private static final long MAX_PAGE_SIZE = 100L;

    @Override
    public IPage<Recipe> pageRecipes(String keyword, Integer status, long page, long size) {
        long current = Math.max(page, 1L);
        long pageSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);
        LambdaQueryWrapper<Recipe> query = Wrappers.<Recipe>lambdaQuery()
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like(Recipe::getName, keyword)
                        .or()
                        .like(Recipe::getDescription, keyword))
                .eq(status != null, Recipe::getStatus, status)
                .orderByDesc(Recipe::getUpdatedAt);
        return recipeMapper.selectPage(new Page<>(current, pageSize), query);
    }

    @Override
    public IPage<Recipe> pagePublishedRecipes(String keyword, long page, long size) {
        long current = Math.max(page, 1L);
        long pageSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);
        LambdaQueryWrapper<Recipe> query = Wrappers.<Recipe>lambdaQuery()
                .eq(Recipe::getStatus, Recipe.STATUS_PUBLISHED)
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like(Recipe::getName, keyword)
                        .or()
                        .like(Recipe::getDescription, keyword))
                .orderByAsc(Recipe::getSort)
                .orderByDesc(Recipe::getUpdatedAt);
        return recipeMapper.selectPage(new Page<>(current, pageSize), query);
    }

    @Override
    public RecipeDetail getDetail(Long id) {
        Recipe recipe = requireRecipe(id);
        List<RecipeStep> steps = recipeStepMapper.selectList(Wrappers.<RecipeStep>lambdaQuery()
                .eq(RecipeStep::getRecipeId, id)
                .orderByAsc(RecipeStep::getStepNo));
        List<RecipeIngredient> ingredients = recipeIngredientMapper.selectList(
                Wrappers.<RecipeIngredient>lambdaQuery()
                        .eq(RecipeIngredient::getRecipeId, id)
                        .orderByAsc(RecipeIngredient::getSort)
                        .orderByAsc(RecipeIngredient::getId));
        return new RecipeDetail(recipe, steps, ingredients);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Recipe createRecipe(Recipe recipe, List<RecipeStep> steps, List<RecipeIngredient> ingredients) {
        requireDishExists(recipe.getDishId());
        recipe.setName(recipe.getName().trim());
        normalize(recipe);
        recipeMapper.insert(recipe);
        saveSteps(recipe.getId(), steps);
        saveIngredients(recipe.getId(), ingredients);
        return recipe;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Recipe updateRecipe(Long id, Recipe recipe, List<RecipeStep> steps,
                               List<RecipeIngredient> ingredients) {
        requireRecipe(id);
        requireDishExists(recipe.getDishId());
        recipe.setId(id);
        recipe.setName(recipe.getName().trim());
        normalize(recipe);
        recipeMapper.update(null, Wrappers.<Recipe>lambdaUpdate()
                .eq(Recipe::getId, id)
                .set(Recipe::getDishId, recipe.getDishId())
                .set(Recipe::getName, recipe.getName())
                .set(Recipe::getDescription, recipe.getDescription())
                .set(Recipe::getDifficulty, recipe.getDifficulty())
                .set(Recipe::getPrepTime, recipe.getPrepTime())
                .set(Recipe::getCookTime, recipe.getCookTime())
                .set(Recipe::getBaseServings, recipe.getBaseServings())
                .set(Recipe::getStatus, recipe.getStatus())
                .set(Recipe::getSort, recipe.getSort()));

        recipeStepMapper.delete(Wrappers.<RecipeStep>lambdaQuery()
                .eq(RecipeStep::getRecipeId, id));
        recipeIngredientMapper.delete(Wrappers.<RecipeIngredient>lambdaQuery()
                .eq(RecipeIngredient::getRecipeId, id));
        saveSteps(id, steps);
        saveIngredients(id, ingredients);
        return recipe;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRecipe(Long id) {
        requireRecipe(id);
        recipeMapper.deleteById(id);
        recipeStepMapper.delete(Wrappers.<RecipeStep>lambdaQuery()
                .eq(RecipeStep::getRecipeId, id));
        recipeIngredientMapper.delete(Wrappers.<RecipeIngredient>lambdaQuery()
                .eq(RecipeIngredient::getRecipeId, id));
    }

    private Recipe requireRecipe(Long id) {
        Recipe recipe = recipeMapper.selectById(id);
        if (recipe == null) {
            throw new BusinessException(ErrorCode.RECIPE_NOT_FOUND);
        }
        return recipe;
    }

    private void requireDishExists(Long dishId) {
        if (dishService.getById(dishId) == null) {
            throw new BusinessException(ErrorCode.DISH_NOT_FOUND);
        }
    }

    private void saveSteps(Long recipeId, List<RecipeStep> steps) {
        if (steps == null || steps.isEmpty()) {
            return;
        }
        int stepNo = 1;
        for (RecipeStep step : steps) {
            step.setId(null);
            step.setRecipeId(recipeId);
            step.setStepNo(stepNo++);
            recipeStepMapper.insert(step);
        }
    }

    private void saveIngredients(Long recipeId, List<RecipeIngredient> ingredients) {
        if (ingredients == null || ingredients.isEmpty()) {
            return;
        }
        int sort = 0;
        for (RecipeIngredient ingredient : ingredients) {
            ingredient.setId(null);
            ingredient.setRecipeId(recipeId);
            ingredient.setIngredientName(ingredient.getIngredientName().trim());
            if (!StringUtils.hasText(ingredient.getIngredientKey())) {
                ingredient.setIngredientKey(ingredient.getIngredientName());
            } else {
                ingredient.setIngredientKey(ingredient.getIngredientKey().trim());
            }
            if (ingredient.getUnit() != null) {
                ingredient.setUnit(ingredient.getUnit().trim());
            }
            if (ingredient.getIsEssential() == null) {
                ingredient.setIsEssential(RecipeIngredient.ESSENTIAL_YES);
            }
            ingredient.setSort(sort++);
            recipeIngredientMapper.insert(ingredient);
        }
    }

    private void normalize(Recipe recipe) {
        if (recipe.getDifficulty() == null) {
            recipe.setDifficulty(Recipe.DIFFICULTY_EASY);
        }
        if (recipe.getBaseServings() == null) {
            recipe.setBaseServings(2);
        }
        if (recipe.getStatus() == null) {
            recipe.setStatus(Recipe.STATUS_DRAFT);
        }
        if (recipe.getSort() == null) {
            recipe.setSort(0);
        }
    }
}
