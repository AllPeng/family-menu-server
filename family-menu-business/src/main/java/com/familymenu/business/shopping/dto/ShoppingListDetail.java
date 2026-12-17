package com.familymenu.business.shopping.dto;

import com.familymenu.business.shopping.entity.ShoppingItem;
import com.familymenu.business.shopping.entity.ShoppingList;
import java.util.List;
import lombok.Getter;

/**
 * 某天采购清单及其明细。
 */
@Getter
public class ShoppingListDetail {

    private final ShoppingList list;

    private final List<ShoppingItem> items;

    public ShoppingListDetail(ShoppingList list, List<ShoppingItem> items) {
        this.list = list;
        this.items = items;
    }
}
