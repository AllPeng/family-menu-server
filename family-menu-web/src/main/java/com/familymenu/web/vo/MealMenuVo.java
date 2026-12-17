package com.familymenu.web.vo;

import com.familymenu.business.menu.dto.MealMenu;
import java.util.List;
import lombok.Getter;

/**
 * 某天某一餐菜单视图对象。
 */
@Getter
public class MealMenuVo {

    private final Long menuId;

    /**
     * 用餐时段：BREAKFAST/LUNCH/DINNER
     */
    private final String mealType;

    /**
     * 菜单状态：0草稿，1已提交，2已确认
     */
    private final Integer status;

    private final List<MenuItemVo> items;

    private MealMenuVo(Long menuId, String mealType, Integer status, List<MenuItemVo> items) {
        this.menuId = menuId;
        this.mealType = mealType;
        this.status = status;
        this.items = items;
    }

    public static MealMenuVo from(MealMenu mealMenu) {
        List<MenuItemVo> items = mealMenu.getItems().stream()
                .map(MenuItemVo::from)
                .toList();
        return new MealMenuVo(
                mealMenu.getMenu().getId(),
                mealMenu.getMenu().getMealType(),
                mealMenu.getMenu().getStatus(),
                items);
    }
}
