package com.familymenu.web.vo;

import com.familymenu.business.shopping.entity.ShoppingItem;
import com.familymenu.business.shopping.entity.ShoppingList;
import com.familymenu.business.user.entity.User;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import lombok.Getter;

/**
 * 采购清单视图对象。
 */
@Getter
public class ShoppingListVo {

    private final Long id;

    private final Long familyId;

    private final LocalDate listDate;

    private final Integer status;

    private final LocalDateTime generatedAt;

    private final LocalDateTime createdAt;

    private final Integer totalCount;

    private final Integer purchasedCount;

    private final List<ShoppingItemVo> items;

    private ShoppingListVo(Long id, Long familyId, LocalDate listDate, Integer status,
                           LocalDateTime generatedAt, LocalDateTime createdAt, Integer totalCount,
                           Integer purchasedCount, List<ShoppingItemVo> items) {
        this.id = id;
        this.familyId = familyId;
        this.listDate = listDate;
        this.status = status;
        this.generatedAt = generatedAt;
        this.createdAt = createdAt;
        this.totalCount = totalCount;
        this.purchasedCount = purchasedCount;
        this.items = items;
    }

    public static ShoppingListVo from(ShoppingList list, List<ShoppingItem> items,
                                      Map<Long, User> userMap) {
        int purchasedCount = (int) items.stream()
                .filter(item -> item.getIsPurchased() != null
                        && item.getIsPurchased() == ShoppingItem.PURCHASED_YES)
                .count();
        List<ShoppingItemVo> itemVos = items.stream()
                .map(item -> ShoppingItemVo.from(item, userMap))
                .toList();
        return new ShoppingListVo(
                list.getId(),
                list.getFamilyId(),
                list.getListDate(),
                list.getStatus(),
                list.getGeneratedAt(),
                list.getCreatedAt(),
                items.size(),
                purchasedCount,
                itemVos);
    }
}
