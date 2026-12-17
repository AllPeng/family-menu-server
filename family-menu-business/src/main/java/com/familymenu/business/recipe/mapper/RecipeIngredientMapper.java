package com.familymenu.business.recipe.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.familymenu.business.recipe.dto.IngredientSummary;
import com.familymenu.business.recipe.entity.RecipeIngredient;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 菜谱食材 Mapper。
 */
@Mapper
public interface RecipeIngredientMapper extends BaseMapper<RecipeIngredient> {

    /**
     * 分页查询食材汇总（按标准食材名称聚合，仅统计未删除菜谱下的食材）。
     *
     * @param page    分页参数
     * @param keyword 食材名称关键词，可为空
     * @return 食材汇总分页结果
     */
    IPage<IngredientSummary> selectIngredientSummaryPage(
            Page<IngredientSummary> page, @Param("keyword") String keyword);
}
