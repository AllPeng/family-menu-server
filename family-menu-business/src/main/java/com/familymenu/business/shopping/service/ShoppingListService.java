package com.familymenu.business.shopping.service;

import com.familymenu.business.shopping.dto.ShoppingListDetail;
import com.familymenu.business.shopping.entity.ShoppingItem;
import java.time.LocalDate;

/**
 * 家庭采购清单服务。
 */
public interface ShoppingListService {

    /**
     * 查询家庭某天的采购清单，尚未生成时返回空。
     *
     * @param familyId   家庭ID
     * @param operatorId 操作人用户ID（须为家庭有效成员）
     * @param listDate   采购日期
     * @return 采购清单详情，不存在时返回 null
     */
    ShoppingListDetail getDayList(Long familyId, Long operatorId, LocalDate listDate);

    /**
     * 根据家庭某天菜单中的菜谱食材生成或重新生成采购清单。
     * 重新生成时保留已购买食材的购买状态。
     *
     * @param familyId   家庭ID
     * @param operatorId 操作人用户ID（须为家庭有效成员）
     * @param listDate   采购日期
     * @return 生成后的采购清单详情
     */
    ShoppingListDetail generateList(Long familyId, Long operatorId, LocalDate listDate);

    /**
     * 更新采购明细的购买状态，并同步刷新清单状态。
     *
     * @param familyId   家庭ID
     * @param operatorId 操作人用户ID（须为家庭有效成员）
     * @param listId     采购清单ID
     * @param itemId     采购明细ID
     * @param purchased  是否已购买
     * @return 更新后的采购明细
     */
    ShoppingItem updateItemPurchased(Long familyId, Long operatorId, Long listId, Long itemId,
                                     boolean purchased);
}
