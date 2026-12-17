package com.familymenu.business.shopping.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.familymenu.business.family.service.FamilyService;
import com.familymenu.business.menu.entity.Menu;
import com.familymenu.business.menu.entity.MenuItem;
import com.familymenu.business.menu.mapper.MenuItemMapper;
import com.familymenu.business.menu.mapper.MenuMapper;
import com.familymenu.business.recipe.entity.RecipeIngredient;
import com.familymenu.business.recipe.mapper.RecipeIngredientMapper;
import com.familymenu.business.shopping.dto.ShoppingListDetail;
import com.familymenu.business.shopping.entity.ShoppingItem;
import com.familymenu.business.shopping.entity.ShoppingList;
import com.familymenu.business.shopping.mapper.ShoppingItemMapper;
import com.familymenu.business.shopping.mapper.ShoppingListMapper;
import com.familymenu.business.shopping.service.ShoppingListService;
import com.familymenu.common.exception.BusinessException;
import com.familymenu.common.exception.ErrorCode;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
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
 * 家庭采购清单服务实现：按天汇总菜单中所有菜谱食材，同食材同单位合并用量。
 */
@Service
@RequiredArgsConstructor
public class ShoppingListServiceImpl implements ShoppingListService {

    private final ShoppingListMapper shoppingListMapper;
    private final ShoppingItemMapper shoppingItemMapper;
    private final MenuMapper menuMapper;
    private final MenuItemMapper menuItemMapper;
    private final RecipeIngredientMapper recipeIngredientMapper;
    private final FamilyService familyService;

    @Override
    public ShoppingListDetail getDayList(Long familyId, Long operatorId, LocalDate listDate) {
        familyService.requireActiveMember(familyId, operatorId);
        ShoppingList list = findList(familyId, listDate);
        if (list == null) {
            return null;
        }
        return new ShoppingListDetail(list, listItems(list.getId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ShoppingListDetail generateList(Long familyId, Long operatorId, LocalDate listDate) {
        familyService.requireActiveMember(familyId, operatorId);
        List<Menu> menus = menuMapper.selectList(Wrappers.<Menu>lambdaQuery()
                .eq(Menu::getFamilyId, familyId)
                .eq(Menu::getMenuDate, listDate)
                .orderByAsc(Menu::getId));
        if (menus.isEmpty()) {
            throw new BusinessException(ErrorCode.SHOPPING_MENU_EMPTY);
        }
        List<Long> menuIds = menus.stream().map(Menu::getId).toList();
        List<MenuItem> menuItems = menuItemMapper.selectList(Wrappers.<MenuItem>lambdaQuery()
                .in(MenuItem::getMenuId, menuIds)
                .isNotNull(MenuItem::getRecipeId)
                .orderByAsc(MenuItem::getId));
        if (menuItems.isEmpty()) {
            throw new BusinessException(ErrorCode.SHOPPING_INGREDIENT_EMPTY);
        }
        Map<Long, List<MenuItem>> itemsByMenu = menuItems.stream()
                .collect(Collectors.groupingBy(MenuItem::getMenuId));
        List<MenuItem> orderedItems = menus.stream()
                .flatMap(menu -> itemsByMenu.getOrDefault(menu.getId(), List.of()).stream())
                .toList();

        Set<Long> recipeIds = orderedItems.stream()
                .map(MenuItem::getRecipeId)
                .collect(Collectors.toSet());
        Map<Long, List<RecipeIngredient>> ingredientsByRecipe = recipeIngredientMapper
                .selectList(Wrappers.<RecipeIngredient>lambdaQuery()
                        .in(RecipeIngredient::getRecipeId, recipeIds)
                        .orderByAsc(RecipeIngredient::getSort)
                        .orderByAsc(RecipeIngredient::getId))
                .stream()
                .collect(Collectors.groupingBy(RecipeIngredient::getRecipeId));

        Map<String, ItemAccumulator> accumulators = new LinkedHashMap<>();
        for (MenuItem menuItem : orderedItems) {
            List<RecipeIngredient> ingredients = ingredientsByRecipe.getOrDefault(
                    menuItem.getRecipeId(), List.of());
            for (RecipeIngredient ingredient : ingredients) {
                String ingredientKey = normalizeKey(ingredient);
                String unit = ingredient.getUnit() == null ? "" : ingredient.getUnit().trim();
                String groupKey = groupKey(ingredientKey, unit);
                ItemAccumulator acc = accumulators.computeIfAbsent(groupKey,
                        key -> new ItemAccumulator(ingredientKey, ingredient.getIngredientName().trim(), unit));
                if (!StringUtils.hasText(acc.remark) && StringUtils.hasText(ingredient.getRemark())) {
                    acc.remark = ingredient.getRemark().trim();
                }
                BigDecimal scaledAmount = scaleAmount(ingredient.getAmount(), menuItem);
                if (scaledAmount != null) {
                    acc.amount = acc.amount == null ? scaledAmount : acc.amount.add(scaledAmount);
                }
            }
        }
        if (accumulators.isEmpty()) {
            throw new BusinessException(ErrorCode.SHOPPING_INGREDIENT_EMPTY);
        }

        ShoppingList list = findList(familyId, listDate);
        Map<String, ShoppingItem> purchasedItems = new HashMap<>();
        if (list != null) {
            for (ShoppingItem oldItem : listItems(list.getId())) {
                if (oldItem.getIsPurchased() != null
                        && oldItem.getIsPurchased() == ShoppingItem.PURCHASED_YES) {
                    purchasedItems.put(groupKey(oldItem.getIngredientKey(), oldItem.getUnit()), oldItem);
                }
            }
            shoppingItemMapper.delete(Wrappers.<ShoppingItem>lambdaQuery()
                    .eq(ShoppingItem::getShoppingListId, list.getId()));
        } else {
            list = new ShoppingList();
            list.setFamilyId(familyId);
            list.setListDate(listDate);
            list.setStatus(ShoppingList.STATUS_PENDING);
            list.setGeneratedAt(LocalDateTime.now());
            shoppingListMapper.insert(list);
        }

        List<ShoppingItem> items = new ArrayList<>();
        int sort = 0;
        int purchasedCount = 0;
        for (ItemAccumulator acc : accumulators.values()) {
            ShoppingItem item = new ShoppingItem();
            item.setShoppingListId(list.getId());
            item.setIngredientName(acc.ingredientName);
            item.setIngredientKey(acc.ingredientKey);
            item.setAmount(acc.amount);
            item.setUnit(acc.unit);
            item.setRemark(acc.remark);
            item.setSort(sort++);
            ShoppingItem oldItem = purchasedItems.get(groupKey(acc.ingredientKey, acc.unit));
            if (oldItem != null) {
                item.setIsPurchased(ShoppingItem.PURCHASED_YES);
                item.setPurchasedBy(oldItem.getPurchasedBy());
                item.setPurchasedAt(oldItem.getPurchasedAt());
                purchasedCount++;
            } else {
                item.setIsPurchased(ShoppingItem.PURCHASED_NO);
            }
            shoppingItemMapper.insert(item);
            items.add(item);
        }

        int status = resolveStatus(items.size(), purchasedCount);
        shoppingListMapper.update(null, Wrappers.<ShoppingList>lambdaUpdate()
                .eq(ShoppingList::getId, list.getId())
                .set(ShoppingList::getGeneratedAt, LocalDateTime.now())
                .set(ShoppingList::getStatus, status));
        return new ShoppingListDetail(shoppingListMapper.selectById(list.getId()), items);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ShoppingItem updateItemPurchased(Long familyId, Long operatorId, Long listId, Long itemId,
                                            boolean purchased) {
        familyService.requireActiveMember(familyId, operatorId);
        ShoppingList list = shoppingListMapper.selectById(listId);
        if (list == null || !familyId.equals(list.getFamilyId())) {
            throw new BusinessException(ErrorCode.SHOPPING_LIST_NOT_FOUND);
        }
        ShoppingItem item = shoppingItemMapper.selectById(itemId);
        if (item == null || !listId.equals(item.getShoppingListId())) {
            throw new BusinessException(ErrorCode.SHOPPING_ITEM_NOT_FOUND);
        }
        LocalDateTime now = LocalDateTime.now();
        shoppingItemMapper.update(null, Wrappers.<ShoppingItem>lambdaUpdate()
                .eq(ShoppingItem::getId, itemId)
                .set(ShoppingItem::getIsPurchased,
                        purchased ? ShoppingItem.PURCHASED_YES : ShoppingItem.PURCHASED_NO)
                .set(ShoppingItem::getPurchasedBy, purchased ? operatorId : null)
                .set(ShoppingItem::getPurchasedAt, purchased ? now : null));

        List<ShoppingItem> items = listItems(listId);
        int purchasedCount = (int) items.stream()
                .filter(existing -> existing.getIsPurchased() != null
                        && existing.getIsPurchased() == ShoppingItem.PURCHASED_YES)
                .count();
        int status = resolveStatus(items.size(), purchasedCount);
        shoppingListMapper.update(null, Wrappers.<ShoppingList>lambdaUpdate()
                .eq(ShoppingList::getId, listId)
                .set(ShoppingList::getStatus, status));
        return shoppingItemMapper.selectById(itemId);
    }

    private ShoppingList findList(Long familyId, LocalDate listDate) {
        return shoppingListMapper.selectOne(Wrappers.<ShoppingList>lambdaQuery()
                .eq(ShoppingList::getFamilyId, familyId)
                .eq(ShoppingList::getListDate, listDate));
    }

    private List<ShoppingItem> listItems(Long listId) {
        return shoppingItemMapper.selectList(Wrappers.<ShoppingItem>lambdaQuery()
                .eq(ShoppingItem::getShoppingListId, listId)
                .orderByAsc(ShoppingItem::getSort)
                .orderByAsc(ShoppingItem::getId));
    }

    private int resolveStatus(int totalCount, int purchasedCount) {
        if (purchasedCount <= 0) {
            return ShoppingList.STATUS_PENDING;
        }
        if (purchasedCount >= totalCount) {
            return ShoppingList.STATUS_COMPLETED;
        }
        return ShoppingList.STATUS_SHOPPING;
    }

    private String normalizeKey(RecipeIngredient ingredient) {
        if (StringUtils.hasText(ingredient.getIngredientKey())) {
            return ingredient.getIngredientKey().trim();
        }
        return ingredient.getIngredientName().trim();
    }

    private String groupKey(String ingredientKey, String unit) {
        String normalizedKey = ingredientKey == null
                ? "" : ingredientKey.trim().toLowerCase(Locale.ROOT);
        String normalizedUnit = unit == null ? "" : unit.trim().toLowerCase(Locale.ROOT);
        return normalizedKey + "|" + normalizedUnit;
    }

    /**
     * 按菜单份数相对菜谱标准份数等比放大食材用量，无有效份数信息时保持原用量。
     */
    private BigDecimal scaleAmount(BigDecimal amount, MenuItem menuItem) {
        if (amount == null) {
            return null;
        }
        Integer baseServings = menuItem.getRecipeBaseServingsSnapshot();
        Integer servings = menuItem.getServings();
        if (baseServings == null || baseServings <= 0 || servings == null || servings <= 0
                || servings.equals(baseServings)) {
            return amount.setScale(2, RoundingMode.HALF_UP);
        }
        return amount.multiply(BigDecimal.valueOf(servings))
                .divide(BigDecimal.valueOf(baseServings), 2, RoundingMode.HALF_UP);
    }

    /**
     * 同食材同单位的聚合中间态，保留首次出现顺序。
     */
    private static class ItemAccumulator {

        private final String ingredientKey;

        private final String ingredientName;

        private final String unit;

        private BigDecimal amount;

        private String remark;

        private ItemAccumulator(String ingredientKey, String ingredientName, String unit) {
            this.ingredientKey = ingredientKey;
            this.ingredientName = ingredientName;
            this.unit = unit;
        }
    }
}
