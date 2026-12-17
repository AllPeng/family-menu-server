package com.familymenu.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.familymenu.business.dish.entity.Dish;
import com.familymenu.business.dish.service.DishService;
import com.familymenu.business.family.entity.Family;
import com.familymenu.business.family.service.FamilyService;
import com.familymenu.business.menu.dto.MealMenu;
import com.familymenu.business.menu.entity.Menu;
import com.familymenu.business.menu.entity.MenuItem;
import com.familymenu.business.menu.service.MenuService;
import com.familymenu.business.recipe.entity.Recipe;
import com.familymenu.business.recipe.service.RecipeService;
import com.familymenu.business.user.entity.User;
import com.familymenu.business.user.service.UserService;
import com.familymenu.common.exception.BusinessException;
import com.familymenu.common.exception.ErrorCode;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * 每日菜单（点菜）业务流程测试（事务回滚，不污染数据库）。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
class MenuFlowTest {

    @Autowired
    private UserService userService;

    @Autowired
    private FamilyService familyService;

    @Autowired
    private DishService dishService;

    @Autowired
    private RecipeService recipeService;

    @Autowired
    private MenuService menuService;

    @Test
    void menuAddListAndRemoveShouldRespectMembershipAndRecipeStatus() {
        String suffix = uniqueSuffix();
        User owner = userService.createUser("menu_owner_" + suffix, "secret123", "一家之主", null);
        User member = userService.createUser("menu_member_" + suffix, "secret123", "家庭成员", null);
        User outsider = userService.createUser("menu_outsider_" + suffix, "secret123", "非家庭成员", null);
        Family family = familyService.createFamily("点菜家庭_" + suffix, owner.getId());
        familyService.addMember(family.getId(), member.getId());
        LocalDate date = LocalDate.now();

        Dish dish = dishService.createDish(buildDish("红烧肉_" + suffix));
        Recipe published = createRecipe(dish.getId(), "红烧肉菜谱_" + suffix, Recipe.STATUS_PUBLISHED, 2);
        Recipe publishedSecond = createRecipe(dish.getId(), "清炒时蔬菜谱_" + suffix, Recipe.STATUS_PUBLISHED, 3);
        Recipe draft = createRecipe(dish.getId(), "草稿菜谱_" + suffix, Recipe.STATUS_DRAFT, 2);

        // 当天还没有菜单
        assertThat(menuService.listDayMenus(family.getId(), owner.getId(), date)).isEmpty();

        // 非成员不能查看或点菜
        assertThatThrownBy(() -> menuService.listDayMenus(family.getId(), outsider.getId(), date))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FORBIDDEN.getCode());
        assertThatThrownBy(() -> menuService.addItem(
                family.getId(), outsider.getId(), date, Menu.MEAL_LUNCH, published.getId(), 2, null))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FORBIDDEN.getCode());

        // 用餐时段无效
        assertThatThrownBy(() -> menuService.addItem(
                family.getId(), owner.getId(), date, "SUPPER", published.getId(), 2, null))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.MENU_MEAL_TYPE_INVALID.getCode());

        // 菜谱不存在 / 未发布
        assertThatThrownBy(() -> menuService.addItem(
                family.getId(), owner.getId(), date, Menu.MEAL_LUNCH, -1L, 2, null))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.RECIPE_NOT_FOUND.getCode());
        assertThatThrownBy(() -> menuService.addItem(
                family.getId(), owner.getId(), date, Menu.MEAL_LUNCH, draft.getId(), 2, null))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.RECIPE_NOT_PUBLISHED.getCode());

        // 份数超出范围
        assertThatThrownBy(() -> menuService.addItem(
                family.getId(), owner.getId(), date, Menu.MEAL_LUNCH, published.getId(), 51, null))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.BAD_REQUEST.getCode());

        // 普通成员添加已发布菜谱，默认使用菜谱标准份数
        MenuItem added = menuService.addItem(
                family.getId(), member.getId(), date, " lunch ", published.getId(), null, " 少放辣 ");
        assertThat(added.getId()).isNotNull();
        assertThat(added.getMenuId()).isNotNull();
        assertThat(added.getDishId()).isEqualTo(dish.getId());
        assertThat(added.getRecipeId()).isEqualTo(published.getId());
        assertThat(added.getDishNameSnapshot()).isEqualTo(dish.getName());
        assertThat(added.getRecipeNameSnapshot()).isEqualTo(published.getName());
        assertThat(added.getRecipeBaseServingsSnapshot()).isEqualTo(2);
        assertThat(added.getServings()).isEqualTo(2);
        assertThat(added.getAddedBy()).isEqualTo(member.getId());
        assertThat(added.getRemark()).isEqualTo("少放辣");

        // 同一餐次重复添加同一菜谱被拒绝
        assertThatThrownBy(() -> menuService.addItem(
                family.getId(), owner.getId(), date, Menu.MEAL_LUNCH, published.getId(), 4, null))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.MENU_ITEM_ALREADY_EXISTS.getCode());

        // 另一餐次可添加同一菜谱，也可指定份数
        MenuItem dinnerItem = menuService.addItem(
                family.getId(), owner.getId(), date, Menu.MEAL_DINNER, published.getId(), 4, null);
        assertThat(dinnerItem.getServings()).isEqualTo(4);
        assertThat(dinnerItem.getMenuId()).isNotEqualTo(added.getMenuId());

        // 午餐可再添加其他菜谱
        MenuItem lunchSecond = menuService.addItem(
                family.getId(), owner.getId(), date, Menu.MEAL_LUNCH, publishedSecond.getId(), null, null);
        assertThat(lunchSecond.getServings()).isEqualTo(3);

        // 普通成员不能移除他人添加的菜品
        assertThatThrownBy(() -> menuService.removeItem(family.getId(), member.getId(), lunchSecond.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FORBIDDEN.getCode());

        // 按早餐、午餐、晚餐顺序返回，同餐菜品按添加顺序排列
        List<MealMenu> dayMenus = menuService.listDayMenus(family.getId(), owner.getId(), date);
        assertThat(dayMenus).hasSize(2);
        assertThat(dayMenus.get(0).getMenu().getMealType()).isEqualTo(Menu.MEAL_LUNCH);
        assertThat(dayMenus.get(0).getMenu().getStatus()).isEqualTo(Menu.STATUS_DRAFT);
        assertThat(dayMenus.get(0).getItems()).hasSize(2);
        assertThat(dayMenus.get(0).getItems().get(0).getId()).isEqualTo(added.getId());
        assertThat(dayMenus.get(0).getItems().get(1).getId()).isEqualTo(lunchSecond.getId());
        assertThat(dayMenus.get(1).getMenu().getMealType()).isEqualTo(Menu.MEAL_DINNER);
        assertThat(dayMenus.get(1).getItems()).hasSize(1);

        // 非成员不能移除菜品
        assertThatThrownBy(() -> menuService.removeItem(family.getId(), outsider.getId(), added.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FORBIDDEN.getCode());

        // 其他家庭不能移除不属于自己的菜品
        Family otherFamily = familyService.createFamily("另一家庭_" + suffix, outsider.getId());
        familyService.addMember(otherFamily.getId(), owner.getId());
        assertThatThrownBy(() -> menuService.removeItem(otherFamily.getId(), owner.getId(), added.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.MENU_ITEM_NOT_FOUND.getCode());

        // 成员移除一道菜后，午餐仍有另一道菜
        menuService.removeItem(family.getId(), member.getId(), added.getId());
        dayMenus = menuService.listDayMenus(family.getId(), owner.getId(), date);
        assertThat(dayMenus).hasSize(2);
        assertThat(dayMenus.get(0).getItems()).hasSize(1);
        assertThat(dayMenus.get(0).getItems().get(0).getId()).isEqualTo(lunchSecond.getId());

        // 重复移除同一菜品提示不存在
        assertThatThrownBy(() -> menuService.removeItem(family.getId(), owner.getId(), added.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.MENU_ITEM_NOT_FOUND.getCode());

        // 清空午餐后空菜单被删除，仅剩晚餐
        menuService.removeItem(family.getId(), owner.getId(), lunchSecond.getId());
        dayMenus = menuService.listDayMenus(family.getId(), owner.getId(), date);
        assertThat(dayMenus).hasSize(1);
        assertThat(dayMenus.get(0).getMenu().getMealType()).isEqualTo(Menu.MEAL_DINNER);

        // 清空晚餐后当天菜单列表为空
        menuService.removeItem(family.getId(), owner.getId(), dinnerItem.getId());
        assertThat(menuService.listDayMenus(family.getId(), owner.getId(), date)).isEmpty();
    }

    @Test
    void removeItemShouldAllowOwnerAndAdderOnly() {
        String suffix = uniqueSuffix();
        User owner = userService.createUser("rm_owner_" + suffix, "secret123", "一家之主", null);
        User memberA = userService.createUser("rm_member_a_" + suffix, "secret123", "成员A", null);
        User memberB = userService.createUser("rm_member_b_" + suffix, "secret123", "成员B", null);
        Family family = familyService.createFamily("移除权限家庭_" + suffix, owner.getId());
        familyService.addMember(family.getId(), memberA.getId());
        familyService.addMember(family.getId(), memberB.getId());
        Dish dish = dishService.createDish(buildDish("移除权限菜_" + suffix));
        Recipe recipeOne = createRecipe(dish.getId(), "移除权限菜谱一_" + suffix, Recipe.STATUS_PUBLISHED, 2);
        Recipe recipeTwo = createRecipe(dish.getId(), "移除权限菜谱二_" + suffix, Recipe.STATUS_PUBLISHED, 2);
        LocalDate date = LocalDate.now();

        MenuItem lunchItem = menuService.addItem(
                family.getId(), memberA.getId(), date, Menu.MEAL_LUNCH, recipeOne.getId(), 2, null);
        MenuItem dinnerItem = menuService.addItem(
                family.getId(), memberA.getId(), date, Menu.MEAL_DINNER, recipeTwo.getId(), 2, null);

        // 其他普通成员不能移除别人添加的菜品
        assertThatThrownBy(() -> menuService.removeItem(family.getId(), memberB.getId(), lunchItem.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FORBIDDEN.getCode());

        // 添加者可以移除自己添加的菜品
        menuService.removeItem(family.getId(), memberA.getId(), lunchItem.getId());
        assertThat(menuService.listDayMenus(family.getId(), owner.getId(), date)).hasSize(1);

        // 家庭创建者（OWNER）可以移除成员添加的菜品
        menuService.removeItem(family.getId(), owner.getId(), dinnerItem.getId());
        assertThat(menuService.listDayMenus(family.getId(), owner.getId(), date)).isEmpty();
    }

    @Test
    void pagePublishedRecipesShouldOnlyReturnPublished() {
        String suffix = uniqueSuffix();
        Dish dish = dishService.createDish(buildDish("菜谱列表菜_" + suffix));
        Recipe published = createRecipe(dish.getId(), "已发布菜谱_" + suffix, Recipe.STATUS_PUBLISHED, 2);
        createRecipe(dish.getId(), "草稿菜谱_" + suffix + "_隐藏", Recipe.STATUS_DRAFT, 2);

        var page = recipeService.pagePublishedRecipes("菜谱_" + suffix, 1, 10);
        assertThat(page.getRecords()).extracting(Recipe::getId).containsExactly(published.getId());
    }

    private Recipe createRecipe(Long dishId, String name, int status, int baseServings) {
        Recipe recipe = new Recipe();
        recipe.setDishId(dishId);
        recipe.setName(name);
        recipe.setStatus(status);
        recipe.setBaseServings(baseServings);
        return recipeService.createRecipe(recipe, List.of(), List.of());
    }

    private Dish buildDish(String name) {
        Dish dish = new Dish();
        dish.setName(name);
        dish.setCategory("家常热菜");
        dish.setStatus(Dish.STATUS_ON_SHELF);
        return dish;
    }

    private String uniqueSuffix() {
        return Long.toString(System.nanoTime());
    }
}
