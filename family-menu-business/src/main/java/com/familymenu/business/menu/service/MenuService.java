package com.familymenu.business.menu.service;

import com.familymenu.business.menu.dto.MealMenu;
import com.familymenu.business.menu.entity.MenuItem;
import java.time.LocalDate;
import java.util.List;

/**
 * 每日菜单服务。
 */
public interface MenuService {

    /**
     * 查询家庭某天的菜单，按餐次分组返回，仅返回已有菜品的餐次。
     *
     * @param familyId 家庭ID
     * @param operatorId 操作人用户ID（须为家庭有效成员）
     * @param menuDate 用餐日期
     * @return 按早餐、午餐、晚餐顺序排列的菜单列表
     */
    List<MealMenu> listDayMenus(Long familyId, Long operatorId, LocalDate menuDate);

    /**
     * 向家庭某天某餐添加一道已发布菜谱对应的菜品。
     *
     * @param familyId  家庭ID
     * @param operatorId 操作人用户ID（须为家庭有效成员）
     * @param menuDate  用餐日期
     * @param mealType  用餐时段：BREAKFAST/LUNCH/DINNER
     * @param recipeId  菜谱ID（须为已发布菜谱）
     * @param servings  制作份数，为空时默认使用菜谱标准份数
     * @param remark    备注，可为空
     * @return 新增的菜单明细
     */
    MenuItem addItem(Long familyId, Long operatorId, LocalDate menuDate, String mealType,
                     Long recipeId, Integer servings, String remark);

    /**
     * 移除家庭菜单中的一道菜品，菜单清空后同步删除空菜单。
     *
     * @param familyId  家庭ID
     * @param operatorId 操作人用户ID（须为家庭有效成员）
     * @param itemId    菜单明细ID
     */
    void removeItem(Long familyId, Long operatorId, Long itemId);
}
