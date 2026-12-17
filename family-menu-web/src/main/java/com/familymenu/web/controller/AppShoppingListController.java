package com.familymenu.web.controller;

import com.familymenu.business.shopping.dto.ShoppingListDetail;
import com.familymenu.business.shopping.entity.ShoppingItem;
import com.familymenu.business.shopping.service.ShoppingListService;
import com.familymenu.business.user.entity.User;
import com.familymenu.business.user.service.UserService;
import com.familymenu.common.api.Result;
import com.familymenu.common.util.UserContext;
import com.familymenu.web.dto.ShoppingItemPurchaseRequest;
import com.familymenu.web.dto.ShoppingListGenerateRequest;
import com.familymenu.web.vo.ShoppingItemVo;
import com.familymenu.web.vo.ShoppingListVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序端采购清单接口，仅家庭成员可访问。
 */
@Tag(name = "小程序采购清单接口")
@RestController
@RequestMapping("/app/families/{familyId}/shopping-lists")
public class AppShoppingListController {

    private final ShoppingListService shoppingListService;
    private final UserService userService;

    public AppShoppingListController(ShoppingListService shoppingListService, UserService userService) {
        this.shoppingListService = shoppingListService;
        this.userService = userService;
    }

    @Operation(summary = "查询某天采购清单")
    @GetMapping("/day")
    public Result<ShoppingListVo> getDayList(
            @PathVariable("familyId") Long familyId,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        ShoppingListDetail detail = shoppingListService.getDayList(
                familyId, UserContext.getUserId(), date);
        return Result.success(detail == null ? null : toVo(detail));
    }

    @Operation(summary = "根据当天菜单生成或重新生成采购清单")
    @PostMapping("/generate")
    public Result<ShoppingListVo> generateList(
            @PathVariable("familyId") Long familyId,
            @Valid @RequestBody ShoppingListGenerateRequest request) {
        ShoppingListDetail detail = shoppingListService.generateList(
                familyId, UserContext.getUserId(), request.getListDate());
        return Result.success(toVo(detail));
    }

    @Operation(summary = "更新采购明细购买状态")
    @PutMapping("/{listId}/items/{itemId}")
    public Result<ShoppingItemVo> updateItemPurchased(
            @PathVariable("familyId") Long familyId,
            @PathVariable("listId") Long listId,
            @PathVariable("itemId") Long itemId,
            @Valid @RequestBody ShoppingItemPurchaseRequest request) {
        ShoppingItem item = shoppingListService.updateItemPurchased(
                familyId, UserContext.getUserId(), listId, itemId, request.getPurchased());
        Set<Long> purchaserIds = item.getPurchasedBy() == null
                ? Set.of() : Set.of(item.getPurchasedBy());
        Map<Long, User> userMap = userService.mapByIds(purchaserIds);
        return Result.success(ShoppingItemVo.from(item, userMap));
    }

    private ShoppingListVo toVo(ShoppingListDetail detail) {
        Set<Long> purchaserIds = detail.getItems().stream()
                .map(ShoppingItem::getPurchasedBy)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, User> userMap = userService.mapByIds(purchaserIds);
        return ShoppingListVo.from(detail.getList(), detail.getItems(), userMap);
    }
}
