package com.familymenu.business.recipe.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.familymenu.business.recipe.dto.IngredientSummary;
import com.familymenu.business.recipe.mapper.RecipeIngredientMapper;
import com.familymenu.business.recipe.service.IngredientService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 食材服务实现。
 */
@Service
@RequiredArgsConstructor
public class IngredientServiceImpl implements IngredientService {

    private final RecipeIngredientMapper recipeIngredientMapper;

    /**
     * 单页最大查询条数
     */
    private static final long MAX_PAGE_SIZE = 100L;

    @Override
    public IPage<IngredientSummary> pageIngredients(String keyword, long page, long size) {
        long current = Math.max(page, 1L);
        long pageSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);
        String normalizedKeyword = StringUtils.hasText(keyword) ? keyword.trim() : null;
        return recipeIngredientMapper.selectIngredientSummaryPage(
                new Page<>(current, pageSize), normalizedKeyword);
    }
}
