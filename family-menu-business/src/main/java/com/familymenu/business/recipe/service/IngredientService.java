package com.familymenu.business.recipe.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.familymenu.business.recipe.dto.IngredientSummary;

/**
 * 食材服务（基于菜谱食材聚合）。
 */
public interface IngredientService {

    /**
     * 分页查询食材汇总，支持按食材名称/标准名称模糊搜索。
     *
     * @param keyword 搜索关键词，可为空
     * @param page    页码，从 1 开始
     * @param size    每页条数
     * @return 食材汇总分页结果
     */
    IPage<IngredientSummary> pageIngredients(String keyword, long page, long size);
}
