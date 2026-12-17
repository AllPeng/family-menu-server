package com.familymenu.business.menu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.familymenu.business.menu.entity.MenuItem;
import org.apache.ibatis.annotations.Mapper;

/**
 * 菜单明细 Mapper。
 */
@Mapper
public interface MenuItemMapper extends BaseMapper<MenuItem> {
}
