package com.familymenu.business.dish.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.familymenu.business.dish.entity.Dish;
import org.apache.ibatis.annotations.Mapper;

/**
 * 菜品 Mapper。
 */
@Mapper
public interface DishMapper extends BaseMapper<Dish> {
}
