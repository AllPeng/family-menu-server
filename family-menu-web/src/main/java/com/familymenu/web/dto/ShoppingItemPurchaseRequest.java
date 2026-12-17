package com.familymenu.web.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * 更新采购明细购买状态请求。
 */
@Getter
@Setter
public class ShoppingItemPurchaseRequest {

    @NotNull(message = "购买状态不能为空")
    private Boolean purchased;
}
