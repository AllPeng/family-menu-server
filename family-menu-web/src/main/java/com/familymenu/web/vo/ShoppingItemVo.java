package com.familymenu.web.vo;

import com.familymenu.business.shopping.entity.ShoppingItem;
import com.familymenu.business.user.entity.User;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import lombok.Getter;

/**
 * 采购明细视图对象。
 */
@Getter
public class ShoppingItemVo {

    private final Long id;

    private final Long shoppingListId;

    private final String ingredientName;

    private final String ingredientKey;

    private final BigDecimal amount;

    private final String unit;

    private final Integer isPurchased;

    private final Long purchasedBy;

    private final String purchasedByName;

    private final LocalDateTime purchasedAt;

    private final String remark;

    private final Integer sort;

    private ShoppingItemVo(Long id, Long shoppingListId, String ingredientName, String ingredientKey,
                           BigDecimal amount, String unit, Integer isPurchased, Long purchasedBy,
                           String purchasedByName, LocalDateTime purchasedAt, String remark,
                           Integer sort) {
        this.id = id;
        this.shoppingListId = shoppingListId;
        this.ingredientName = ingredientName;
        this.ingredientKey = ingredientKey;
        this.amount = amount;
        this.unit = unit;
        this.isPurchased = isPurchased;
        this.purchasedBy = purchasedBy;
        this.purchasedByName = purchasedByName;
        this.purchasedAt = purchasedAt;
        this.remark = remark;
        this.sort = sort;
    }

    public static ShoppingItemVo from(ShoppingItem item, Map<Long, User> userMap) {
        User purchaser = item.getPurchasedBy() == null ? null : userMap.get(item.getPurchasedBy());
        return new ShoppingItemVo(
                item.getId(),
                item.getShoppingListId(),
                item.getIngredientName(),
                item.getIngredientKey(),
                item.getAmount(),
                item.getUnit(),
                item.getIsPurchased(),
                item.getPurchasedBy(),
                purchaser == null ? null : purchaser.getNickname(),
                item.getPurchasedAt(),
                item.getRemark(),
                item.getSort());
    }
}
