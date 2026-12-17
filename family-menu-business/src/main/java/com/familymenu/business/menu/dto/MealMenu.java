package com.familymenu.business.menu.dto;

import com.familymenu.business.menu.entity.Menu;
import com.familymenu.business.menu.entity.MenuItem;
import java.util.List;
import lombok.Getter;

/**
 * 某天某一餐的菜单及其菜品明细。
 */
@Getter
public class MealMenu {

    private final Menu menu;

    private final List<MenuItem> items;

    public MealMenu(Menu menu, List<MenuItem> items) {
        this.menu = menu;
        this.items = items;
    }
}
