package com.familymenu.web.controller;

import com.familymenu.business.menu.dto.MealMenu;
import com.familymenu.business.menu.entity.MenuItem;
import com.familymenu.business.menu.service.MenuService;
import com.familymenu.common.api.Result;
import com.familymenu.common.util.UserContext;
import com.familymenu.web.dto.MenuItemAddRequest;
import com.familymenu.web.vo.MealMenuVo;
import com.familymenu.web.vo.MenuItemVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序端每日菜单接口，仅家庭成员可访问。
 */
@Tag(name = "小程序菜单接口")
@RestController
@RequestMapping("/app/families/{familyId}/menus")
public class AppMenuController {

    private final MenuService menuService;

    public AppMenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    @Operation(summary = "查询某天菜单（按餐次分组）")
    @GetMapping("/day")
    public Result<List<MealMenuVo>> getDayMenu(
            @PathVariable("familyId") Long familyId,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        List<MealMenu> menus = menuService.listDayMenus(familyId, UserContext.getUserId(), date);
        return Result.success(menus.stream().map(MealMenuVo::from).toList());
    }

    @Operation(summary = "向某天某餐添加菜品")
    @PostMapping("/items")
    public Result<MenuItemVo> addItem(
            @PathVariable("familyId") Long familyId,
            @Valid @RequestBody MenuItemAddRequest request) {
        MenuItem item = menuService.addItem(
                familyId,
                UserContext.getUserId(),
                request.getMenuDate(),
                request.getMealType(),
                request.getRecipeId(),
                request.getServings(),
                request.getRemark());
        return Result.success(MenuItemVo.from(item));
    }

    @Operation(summary = "移除菜单中的菜品")
    @DeleteMapping("/items/{itemId}")
    public Result<Void> removeItem(
            @PathVariable("familyId") Long familyId,
            @PathVariable("itemId") Long itemId) {
        menuService.removeItem(familyId, UserContext.getUserId(), itemId);
        return Result.success();
    }
}
