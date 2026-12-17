package com.familymenu.web.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.familymenu.business.recipe.dto.IngredientSummary;
import com.familymenu.business.recipe.service.IngredientService;
import com.familymenu.common.api.PageResult;
import com.familymenu.common.api.Result;
import com.familymenu.web.vo.IngredientVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 食材管理接口（基于菜谱食材聚合）。
 */
@Tag(name = "食材管理接口")
@RestController
@RequestMapping("/ingredients")
public class IngredientController {

    private final IngredientService ingredientService;

    public IngredientController(IngredientService ingredientService) {
        this.ingredientService = ingredientService;
    }

    @Operation(summary = "分页查询食材汇总")
    @GetMapping
    public Result<PageResult<IngredientVo>> pageIngredients(
            @RequestParam(value = "page", defaultValue = "1") long page,
            @RequestParam(value = "size", defaultValue = "10") long size,
            @RequestParam(value = "keyword", required = false) String keyword) {
        IPage<IngredientSummary> ingredientPage = ingredientService.pageIngredients(keyword, page, size);
        List<IngredientVo> records = ingredientPage.getRecords().stream()
                .map(IngredientVo::from)
                .toList();
        return Result.success(PageResult.of(
                records,
                ingredientPage.getTotal(),
                ingredientPage.getCurrent(),
                ingredientPage.getSize()));
    }
}
