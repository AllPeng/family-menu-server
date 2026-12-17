package com.familymenu.web.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.familymenu.business.dish.entity.Dish;
import com.familymenu.business.dish.service.DishService;
import com.familymenu.common.api.PageResult;
import com.familymenu.common.api.Result;
import com.familymenu.web.dto.DishSaveRequest;
import com.familymenu.web.vo.DishVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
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
 * 菜品管理接口。
 */
@Tag(name = "菜品管理接口")
@RestController
@RequestMapping("/dishes")
public class DishController {

    private final DishService dishService;

    public DishController(DishService dishService) {
        this.dishService = dishService;
    }

    @Operation(summary = "分页查询菜品")
    @GetMapping
    public Result<PageResult<DishVo>> pageDishes(
            @RequestParam(value = "page", defaultValue = "1") long page,
            @RequestParam(value = "size", defaultValue = "10") long size,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "status", required = false) Integer status) {
        IPage<Dish> dishPage = dishService.pageDishes(keyword, status, page, size);
        List<DishVo> records = dishPage.getRecords().stream()
                .map(DishVo::from)
                .toList();
        return Result.success(PageResult.of(
                records,
                dishPage.getTotal(),
                dishPage.getCurrent(),
                dishPage.getSize()));
    }

    @Operation(summary = "新增菜品")
    @PostMapping
    public Result<DishVo> createDish(@Valid @RequestBody DishSaveRequest request) {
        Dish dish = dishService.createDish(toEntity(request));
        return Result.success(DishVo.from(dish));
    }

    @Operation(summary = "更新菜品")
    @PutMapping("/{id}")
    public Result<DishVo> updateDish(
            @PathVariable("id") Long id,
            @Valid @RequestBody DishSaveRequest request) {
        Dish dish = dishService.updateDish(id, toEntity(request));
        return Result.success(DishVo.from(dish));
    }

    @Operation(summary = "删除菜品")
    @DeleteMapping("/{id}")
    public Result<Void> deleteDish(@PathVariable("id") Long id) {
        dishService.deleteDish(id);
        return Result.success();
    }

    private Dish toEntity(DishSaveRequest request) {
        Dish dish = new Dish();
        dish.setName(request.getName());
        dish.setCategory(request.getCategory());
        dish.setDescription(request.getDescription());
        dish.setCoverUrl(request.getCoverUrl());
        dish.setSort(request.getSort());
        dish.setStatus(request.getStatus());
        return dish;
    }
}
