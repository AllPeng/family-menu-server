package com.familymenu.business.recipe.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.familymenu.business.recipe.dto.RecipeDetail;
import com.familymenu.business.recipe.entity.Recipe;
import com.familymenu.business.recipe.entity.RecipeIngredient;
import com.familymenu.business.recipe.entity.RecipeStep;
import java.util.List;

/**
 * 菜谱服务。
 */
public interface RecipeService {

    /**
     * 分页查询菜谱，支持按名称/简介模糊搜索和状态筛选。
     *
     * @param keyword 搜索关键词，可为空
     * @param status  状态筛选（0草稿，1已发布，2已下架），可为空
     * @param page    页码，从 1 开始
     * @param size    每页条数
     * @return 菜谱分页结果
     */
    IPage<Recipe> pageRecipes(String keyword, Integer status, long page, long size);

    /**
     * 分页查询已发布菜谱，供小程序端浏览与点菜选择。
     *
     * @param keyword 搜索关键词，可为空
     * @param page    页码，从 1 开始
     * @param size    每页条数
     * @return 已发布菜谱分页结果
     */
    IPage<Recipe> pagePublishedRecipes(String keyword, long page, long size);

    /**
     * 查询菜谱详情（含步骤和食材）。
     *
     * @param id 菜谱ID
     * @return 菜谱详情
     */
    RecipeDetail getDetail(Long id);

    /**
     * 新增菜谱（含步骤和食材）。
     *
     * @param recipe      菜谱基础信息
     * @param steps       步骤列表，可为空
     * @param ingredients 食材列表，可为空
     * @return 创建成功的菜谱
     */
    Recipe createRecipe(Recipe recipe, List<RecipeStep> steps, List<RecipeIngredient> ingredients);

    /**
     * 更新菜谱（步骤和食材整体替换）。
     *
     * @param id          菜谱ID
     * @param recipe      菜谱基础信息
     * @param steps       步骤列表，可为空
     * @param ingredients 食材列表，可为空
     * @return 更新后的菜谱
     */
    Recipe updateRecipe(Long id, Recipe recipe, List<RecipeStep> steps, List<RecipeIngredient> ingredients);

    /**
     * 删除菜谱（逻辑删除菜谱，并清理其步骤和食材）。
     *
     * @param id 菜谱ID
     */
    void deleteRecipe(Long id);
}
