package com.familymenu.business.dish.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.familymenu.business.dish.entity.Dish;
import com.familymenu.business.dish.mapper.DishMapper;
import com.familymenu.business.dish.service.DishService;
import com.familymenu.common.exception.BusinessException;
import com.familymenu.common.exception.ErrorCode;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 菜品服务实现。
 */
@Service
@RequiredArgsConstructor
public class DishServiceImpl implements DishService {

    private final DishMapper dishMapper;

    /**
     * 单页最大查询条数
     */
    private static final long MAX_PAGE_SIZE = 100L;

    @Override
    public IPage<Dish> pageDishes(String keyword, Integer status, long page, long size) {
        long current = Math.max(page, 1L);
        long pageSize = Math.min(Math.max(size, 1L), MAX_PAGE_SIZE);
        LambdaQueryWrapper<Dish> query = Wrappers.<Dish>lambdaQuery()
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like(Dish::getName, keyword)
                        .or()
                        .like(Dish::getCategory, keyword))
                .eq(status != null, Dish::getStatus, status)
                .orderByAsc(Dish::getSort)
                .orderByDesc(Dish::getCreatedAt);
        return dishMapper.selectPage(new Page<>(current, pageSize), query);
    }

    @Override
    public Dish getById(Long id) {
        return dishMapper.selectById(id);
    }

    @Override
    public Map<Long, Dish> mapByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Map.of();
        }
        List<Dish> dishes = dishMapper.selectByIds(ids);
        return dishes.stream()
                .collect(Collectors.toMap(Dish::getId, Function.identity(), (first, second) -> first));
    }

    @Override
    public Dish createDish(Dish dish) {
        String name = dish.getName().trim();
        checkNameUnique(name, null);
        dish.setName(name);
        normalize(dish);
        dishMapper.insert(dish);
        return dish;
    }

    @Override
    public Dish updateDish(Long id, Dish dish) {
        Dish existing = requireDish(id);
        String name = dish.getName().trim();
        checkNameUnique(name, id);
        dish.setName(name);
        normalize(dish);
        dish.setId(existing.getId());
        // 使用 UpdateWrapper 显式更新可空字段，避免默认策略忽略 null 导致无法清空描述/封面
        dishMapper.update(null, Wrappers.<Dish>lambdaUpdate()
                .eq(Dish::getId, id)
                .set(Dish::getName, dish.getName())
                .set(Dish::getCategory, dish.getCategory())
                .set(Dish::getDescription, dish.getDescription())
                .set(Dish::getCoverUrl, dish.getCoverUrl())
                .set(Dish::getSort, dish.getSort())
                .set(Dish::getStatus, dish.getStatus()));
        return dish;
    }

    @Override
    public void deleteDish(Long id) {
        requireDish(id);
        dishMapper.deleteById(id);
    }

    private Dish requireDish(Long id) {
        Dish dish = dishMapper.selectById(id);
        if (dish == null) {
            throw new BusinessException(ErrorCode.DISH_NOT_FOUND);
        }
        return dish;
    }

    private void checkNameUnique(String name, Long excludeId) {
        LambdaQueryWrapper<Dish> query = Wrappers.<Dish>lambdaQuery()
                .eq(Dish::getName, name)
                .ne(excludeId != null, Dish::getId, excludeId);
        if (dishMapper.selectCount(query) > 0) {
            throw new BusinessException(ErrorCode.DISH_ALREADY_EXISTS);
        }
    }

    private void normalize(Dish dish) {
        if (dish.getSort() == null) {
            dish.setSort(0);
        }
        if (dish.getStatus() == null) {
            dish.setStatus(Dish.STATUS_OFF_SHELF);
        }
    }
}
