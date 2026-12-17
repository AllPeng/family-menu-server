package com.familymenu.business.menu.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.familymenu.business.dish.entity.Dish;
import com.familymenu.business.dish.service.DishService;
import com.familymenu.business.family.entity.FamilyMember;
import com.familymenu.business.family.service.FamilyService;
import com.familymenu.business.menu.dto.MealMenu;
import com.familymenu.business.menu.entity.Menu;
import com.familymenu.business.menu.entity.MenuItem;
import com.familymenu.business.menu.mapper.MenuItemMapper;
import com.familymenu.business.menu.mapper.MenuMapper;
import com.familymenu.business.menu.service.MenuService;
import com.familymenu.business.recipe.entity.Recipe;
import com.familymenu.business.recipe.mapper.RecipeMapper;
import com.familymenu.common.exception.BusinessException;
import com.familymenu.common.exception.ErrorCode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 每日菜单服务实现。
 */
@Service
@RequiredArgsConstructor
public class MenuServiceImpl implements MenuService {

    private final MenuMapper menuMapper;
    private final MenuItemMapper menuItemMapper;
    private final FamilyService familyService;
    private final RecipeMapper recipeMapper;
    private final DishService dishService;

    /**
     * 用餐时段排序：早餐 -> 午餐 -> 晚餐
     */
    private static final Map<String, Integer> MEAL_ORDER = Map.of(
            Menu.MEAL_BREAKFAST, 1,
            Menu.MEAL_LUNCH, 2,
            Menu.MEAL_DINNER, 3);

    private static final Set<String> MEAL_TYPES = MEAL_ORDER.keySet();

    private static final int MIN_SERVINGS = 1;

    private static final int MAX_SERVINGS = 50;

    private static final int MAX_REMARK_LENGTH = 255;

    @Override
    public List<MealMenu> listDayMenus(Long familyId, Long operatorId, LocalDate menuDate) {
        familyService.requireActiveMember(familyId, operatorId);
        List<Menu> menus = menuMapper.selectList(Wrappers.<Menu>lambdaQuery()
                .eq(Menu::getFamilyId, familyId)
                .eq(Menu::getMenuDate, menuDate));
        if (menus.isEmpty()) {
            return List.of();
        }
        List<Long> menuIds = menus.stream().map(Menu::getId).toList();
        List<MenuItem> items = menuItemMapper.selectList(Wrappers.<MenuItem>lambdaQuery()
                .in(MenuItem::getMenuId, menuIds)
                .orderByAsc(MenuItem::getCreatedAt)
                .orderByAsc(MenuItem::getId));
        Map<Long, List<MenuItem>> itemMap = items.stream()
                .collect(Collectors.groupingBy(MenuItem::getMenuId));
        return menus.stream()
                .filter(menu -> itemMap.containsKey(menu.getId()))
                .sorted(Comparator.comparingInt(menu ->
                        MEAL_ORDER.getOrDefault(menu.getMealType(), Integer.MAX_VALUE)))
                .map(menu -> new MealMenu(menu, itemMap.getOrDefault(menu.getId(), List.of())))
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MenuItem addItem(Long familyId, Long operatorId, LocalDate menuDate, String mealType,
                            Long recipeId, Integer servings, String remark) {
        String normalizedMealType = normalizeMealType(mealType);
        String normalizedRemark = normalizeRemark(remark);
        int finalServings = validateServings(servings);

        familyService.requireActiveMember(familyId, operatorId);
        Recipe recipe = recipeMapper.selectById(recipeId);
        if (recipe == null) {
            throw new BusinessException(ErrorCode.RECIPE_NOT_FOUND);
        }
        if (!Integer.valueOf(Recipe.STATUS_PUBLISHED).equals(recipe.getStatus())) {
            throw new BusinessException(ErrorCode.RECIPE_NOT_PUBLISHED);
        }
        if (servings == null) {
            finalServings = recipe.getBaseServings() == null ? 1 : recipe.getBaseServings();
        }
        if (finalServings < MIN_SERVINGS || finalServings > MAX_SERVINGS) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "份数需在 1-50 之间");
        }

        Menu menu = menuMapper.selectOne(Wrappers.<Menu>lambdaQuery()
                .eq(Menu::getFamilyId, familyId)
                .eq(Menu::getMenuDate, menuDate)
                .eq(Menu::getMealType, normalizedMealType));
        if (menu == null) {
            menu = new Menu();
            menu.setFamilyId(familyId);
            menu.setMenuDate(menuDate);
            menu.setMealType(normalizedMealType);
            menu.setStatus(Menu.STATUS_DRAFT);
            menu.setCreatorId(operatorId);
            menuMapper.insert(menu);
        }

        Long exists = menuItemMapper.selectCount(Wrappers.<MenuItem>lambdaQuery()
                .eq(MenuItem::getMenuId, menu.getId())
                .eq(MenuItem::getRecipeId, recipe.getId()));
        if (exists > 0) {
            throw new BusinessException(ErrorCode.MENU_ITEM_ALREADY_EXISTS);
        }

        Dish dish = dishService.getById(recipe.getDishId());
        MenuItem item = new MenuItem();
        item.setMenuId(menu.getId());
        item.setDishId(recipe.getDishId());
        item.setRecipeId(recipe.getId());
        item.setDishNameSnapshot(dish == null ? recipe.getName() : dish.getName());
        item.setRecipeNameSnapshot(recipe.getName());
        item.setRecipeBaseServingsSnapshot(recipe.getBaseServings());
        item.setServings(finalServings);
        item.setAddedBy(operatorId);
        item.setRemark(normalizedRemark);
        menuItemMapper.insert(item);
        return item;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeItem(Long familyId, Long operatorId, Long itemId) {
        FamilyMember member = familyService.requireActiveMember(familyId, operatorId);
        MenuItem item = menuItemMapper.selectById(itemId);
        if (item == null) {
            throw new BusinessException(ErrorCode.MENU_ITEM_NOT_FOUND);
        }
        Menu menu = menuMapper.selectById(item.getMenuId());
        if (menu == null || !familyId.equals(menu.getFamilyId())) {
            throw new BusinessException(ErrorCode.MENU_ITEM_NOT_FOUND);
        }
        boolean isOwner = FamilyMember.ROLE_OWNER.equals(member.getRole());
        boolean addedBySelf = operatorId.equals(item.getAddedBy());
        if (!isOwner && !addedBySelf) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "仅可移除自己添加的菜品");
        }
        menuItemMapper.deleteById(itemId);
        Long remain = menuItemMapper.selectCount(Wrappers.<MenuItem>lambdaQuery()
                .eq(MenuItem::getMenuId, menu.getId()));
        if (remain == 0) {
            menuMapper.deleteById(menu.getId());
        }
    }

    private String normalizeMealType(String mealType) {
        String normalized = mealType == null ? "" : mealType.trim().toUpperCase(Locale.ROOT);
        if (!MEAL_TYPES.contains(normalized)) {
            throw new BusinessException(ErrorCode.MENU_MEAL_TYPE_INVALID);
        }
        return normalized;
    }

    private String normalizeRemark(String remark) {
        if (!StringUtils.hasText(remark)) {
            return null;
        }
        String normalized = remark.trim();
        if (normalized.length() > MAX_REMARK_LENGTH) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "备注长度不能超过 255");
        }
        return normalized;
    }

    private int validateServings(Integer servings) {
        if (servings != null && (servings < MIN_SERVINGS || servings > MAX_SERVINGS)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "份数需在 1-50 之间");
        }
        return servings == null ? 0 : servings;
    }
}
