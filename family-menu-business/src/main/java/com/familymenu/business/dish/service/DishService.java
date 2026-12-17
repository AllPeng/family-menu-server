package com.familymenu.business.dish.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.familymenu.business.dish.entity.Dish;
import java.util.Collection;
import java.util.Map;

/**
 * 菜品服务。
 */
public interface DishService {

    /**
     * 分页查询菜品，支持按名称/分类模糊搜索和状态筛选。
     *
     * @param keyword 搜索关键词，可为空
     * @param status  状态筛选（0下架，1上架），可为空
     * @param page    页码，从 1 开始
     * @param size    每页条数
     * @return 菜品分页结果
     */
    IPage<Dish> pageDishes(String keyword, Integer status, long page, long size);

    /**
     * 根据 ID 查询菜品。
     *
     * @param id 菜品ID
     * @return 菜品，不存在时返回 null
     */
    Dish getById(Long id);

    /**
     * 根据 ID 集合批量查询菜品，返回 ID -> 菜品 的映射。
     *
     * @param ids 菜品 ID 集合
     * @return 菜品映射
     */
    Map<Long, Dish> mapByIds(Collection<Long> ids);

    /**
     * 新增菜品。
     *
     * @param dish 菜品信息
     * @return 创建成功的菜品
     */
    Dish createDish(Dish dish);

    /**
     * 更新菜品。
     *
     * @param id   菜品ID
     * @param dish 待更新的菜品信息
     * @return 更新后的菜品
     */
    Dish updateDish(Long id, Dish dish);

    /**
     * 删除菜品（逻辑删除）。
     *
     * @param id 菜品ID
     */
    void deleteDish(Long id);
}
