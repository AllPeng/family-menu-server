package com.familymenu.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.familymenu.business.dish.entity.Dish;
import com.familymenu.business.dish.service.DishService;
import com.familymenu.business.family.entity.Family;
import com.familymenu.business.family.service.FamilyService;
import com.familymenu.business.menu.service.MenuService;
import com.familymenu.business.recipe.entity.Recipe;
import com.familymenu.business.recipe.entity.RecipeIngredient;
import com.familymenu.business.recipe.service.RecipeService;
import com.familymenu.business.shopping.dto.ShoppingListDetail;
import com.familymenu.business.shopping.entity.ShoppingItem;
import com.familymenu.business.shopping.entity.ShoppingList;
import com.familymenu.business.shopping.service.ShoppingListService;
import com.familymenu.business.user.entity.User;
import com.familymenu.business.user.service.UserService;
import com.familymenu.common.exception.BusinessException;
import com.familymenu.common.exception.ErrorCode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * 采购清单业务流程测试（事务回滚，不污染数据库）：
 * 按天汇总菜单食材、按份数换算用量、购买状态流转与重新生成保留已购状态。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
class ShoppingFlowTest {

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

    @Autowired
    private ShoppingListService shoppingListService;

    @Test
    void shoppingListShouldAggregateMenuIngredientsAndTrackPurchased() {
        String suffix = uniqueSuffix();
        User wife = userService.createUser("shop_wife_" + suffix, "secret123", "媳妇", null);
        User husband = userService.createUser("shop_husband_" + suffix, "secret123", "老公", null);
        User outsider = userService.createUser("shop_outsider_" + suffix, "secret123", "外人", null);
        Family family = familyService.createFamily("采购家庭_" + suffix, wife.getId());
        familyService.addMember(family.getId(), husband.getId());

        Dish dish = new Dish();
        dish.setName("采购菜品_" + suffix);
        dish.setCategory("家常热菜");
        dish.setStatus(Dish.STATUS_ON_SHELF);
        Dish createdDish = dishService.createDish(dish);

        Recipe porkRecipe = createRecipe(createdDish.getId(), "红烧肉_" + suffix, 2, List.of(
                buildIngredient("五花肉", "五花肉", "300", "g", "带皮"),
                buildIngredient("冰糖", "冰糖", "20", "g", null)));
        Recipe vegRecipe = createRecipe(createdDish.getId(), "小炒肉_" + suffix, 2, List.of(
                buildIngredient("五花肉", "五花肉", "200", "g", null),
                buildIngredient("小葱", "葱", null, "适量", "切段")));

        LocalDate date = LocalDate.now();
        menuService.addItem(family.getId(), wife.getId(), date, "LUNCH", porkRecipe.getId(), 4, null);
        menuService.addItem(family.getId(), wife.getId(), date, "DINNER", vegRecipe.getId(), 2, null);

        // 尚未生成时查询为空
        assertThat(shoppingListService.getDayList(family.getId(), wife.getId(), date)).isNull();

        // 非家庭成员不能查看或生成
        assertThatThrownBy(() -> shoppingListService.getDayList(family.getId(), outsider.getId(), date))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FORBIDDEN.getCode());
        assertThatThrownBy(() -> shoppingListService.generateList(
                family.getId(), outsider.getId(), date))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FORBIDDEN.getCode());

        // 生成清单：五花肉按份数放大后合并（300*4/2 + 200 = 800g），同食材同单位合并，适量食材数量为空
        ShoppingListDetail detail = shoppingListService.generateList(
                family.getId(), wife.getId(), date);
        ShoppingList list = detail.getList();
        assertThat(list.getId()).isNotNull();
        assertThat(list.getFamilyId()).isEqualTo(family.getId());
        assertThat(list.getListDate()).isEqualTo(date);
        assertThat(list.getStatus()).isEqualTo(ShoppingList.STATUS_PENDING);
        assertThat(list.getGeneratedAt()).isNotNull();

        List<ShoppingItem> items = detail.getItems();
        assertThat(items).hasSize(3);
        assertThat(items.get(0).getIngredientName()).isEqualTo("五花肉");
        assertThat(items.get(0).getIngredientKey()).isEqualTo("五花肉");
        assertThat(items.get(0).getAmount()).isEqualByComparingTo(new BigDecimal("800.00"));
        assertThat(items.get(0).getUnit()).isEqualTo("g");
        assertThat(items.get(0).getRemark()).isEqualTo("带皮");
        assertThat(items.get(0).getIsPurchased()).isEqualTo(ShoppingItem.PURCHASED_NO);
        assertThat(items.get(0).getSort()).isZero();

        assertThat(items.get(1).getIngredientName()).isEqualTo("冰糖");
        assertThat(items.get(1).getAmount()).isEqualByComparingTo(new BigDecimal("40.00"));
        assertThat(items.get(1).getUnit()).isEqualTo("g");
        assertThat(items.get(1).getSort()).isEqualTo(1);

        assertThat(items.get(2).getIngredientName()).isEqualTo("小葱");
        assertThat(items.get(2).getIngredientKey()).isEqualTo("葱");
        assertThat(items.get(2).getAmount()).isNull();
        assertThat(items.get(2).getUnit()).isEqualTo("适量");
        assertThat(items.get(2).getRemark()).isEqualTo("切段");
        assertThat(items.get(2).getSort()).isEqualTo(2);

        // 其他成员可查询同一天清单
        ShoppingListDetail memberView = shoppingListService.getDayList(
                family.getId(), husband.getId(), date);
        assertThat(memberView.getList().getId()).isEqualTo(list.getId());
        assertThat(memberView.getItems()).hasSize(3);

        // 非成员不能勾选购买状态
        assertThatThrownBy(() -> shoppingListService.updateItemPurchased(
                family.getId(), outsider.getId(), list.getId(), items.get(0).getId(), true))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FORBIDDEN.getCode());

        // 老公勾选部分食材已购买，清单变为采购中
        ShoppingItem purchasedItem = shoppingListService.updateItemPurchased(
                family.getId(), husband.getId(), list.getId(), items.get(0).getId(), true);
        assertThat(purchasedItem.getIsPurchased()).isEqualTo(ShoppingItem.PURCHASED_YES);
        assertThat(purchasedItem.getPurchasedBy()).isEqualTo(husband.getId());
        assertThat(purchasedItem.getPurchasedAt()).isNotNull();
        ShoppingListDetail afterPartial = shoppingListService.getDayList(
                family.getId(), wife.getId(), date);
        assertThat(afterPartial.getList().getStatus()).isEqualTo(ShoppingList.STATUS_SHOPPING);

        // 取消勾选后恢复待采购
        ShoppingItem unpurchased = shoppingListService.updateItemPurchased(
                family.getId(), husband.getId(), list.getId(), items.get(0).getId(), false);
        assertThat(unpurchased.getIsPurchased()).isEqualTo(ShoppingItem.PURCHASED_NO);
        assertThat(unpurchased.getPurchasedBy()).isNull();
        assertThat(unpurchased.getPurchasedAt()).isNull();
        assertThat(shoppingListService.getDayList(family.getId(), wife.getId(), date)
                .getList().getStatus()).isEqualTo(ShoppingList.STATUS_PENDING);

        // 全部勾选后清单完成
        for (ShoppingItem item : items) {
            shoppingListService.updateItemPurchased(
                    family.getId(), husband.getId(), list.getId(), item.getId(), true);
        }
        ShoppingListDetail completed = shoppingListService.getDayList(
                family.getId(), wife.getId(), date);
        assertThat(completed.getList().getStatus()).isEqualTo(ShoppingList.STATUS_COMPLETED);

        // 菜单新增菜谱后重新生成：保留已购买食材状态，新食材未购买，清单回到采购中
        Recipe soupRecipe = createRecipe(createdDish.getId(), "姜汤_" + suffix, 2, List.of(
                buildIngredient("姜", "姜", "10", "g", null)));
        menuService.addItem(family.getId(), wife.getId(), date, "LUNCH", soupRecipe.getId(), 2, null);
        ShoppingListDetail regenerated = shoppingListService.generateList(
                family.getId(), husband.getId(), date);
        assertThat(regenerated.getList().getId()).isEqualTo(list.getId());
        assertThat(regenerated.getItems()).hasSize(4);
        ShoppingItem porkAfter = regenerated.getItems().get(0);
        assertThat(porkAfter.getIngredientName()).isEqualTo("五花肉");
        assertThat(porkAfter.getIsPurchased()).isEqualTo(ShoppingItem.PURCHASED_YES);
        assertThat(porkAfter.getPurchasedBy()).isEqualTo(husband.getId());
        assertThat(porkAfter.getAmount()).isEqualByComparingTo(new BigDecimal("800.00"));
        ShoppingItem ginger = regenerated.getItems().get(2);
        assertThat(ginger.getIngredientName()).isEqualTo("姜");
        assertThat(ginger.getAmount()).isEqualByComparingTo(new BigDecimal("10.00"));
        assertThat(ginger.getIsPurchased()).isEqualTo(ShoppingItem.PURCHASED_NO);
        ShoppingItem scallion = regenerated.getItems().get(3);
        assertThat(scallion.getIngredientName()).isEqualTo("小葱");
        assertThat(scallion.getIsPurchased()).isEqualTo(ShoppingItem.PURCHASED_YES);
        assertThat(regenerated.getList().getStatus()).isEqualTo(ShoppingList.STATUS_SHOPPING);

        // 当天没有菜单 / 菜单没有食材
        assertThatThrownBy(() -> shoppingListService.generateList(
                family.getId(), wife.getId(), date.plusDays(1)))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.SHOPPING_MENU_EMPTY.getCode());
        Recipe emptyRecipe = createRecipe(createdDish.getId(), "白水_" + suffix, 2, List.of());
        LocalDate noIngredientDate = date.plusDays(2);
        menuService.addItem(family.getId(), wife.getId(), noIngredientDate, "LUNCH",
                emptyRecipe.getId(), 2, null);
        assertThatThrownBy(() -> shoppingListService.generateList(
                family.getId(), wife.getId(), noIngredientDate))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.SHOPPING_INGREDIENT_EMPTY.getCode());

        // 错误的清单或明细
        assertThatThrownBy(() -> shoppingListService.updateItemPurchased(
                family.getId(), husband.getId(), -1L, porkAfter.getId(), true))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.SHOPPING_LIST_NOT_FOUND.getCode());
        assertThatThrownBy(() -> shoppingListService.updateItemPurchased(
                family.getId(), husband.getId(), list.getId(), -1L, true))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.SHOPPING_ITEM_NOT_FOUND.getCode());

        // 跨家庭不能操作其他家庭的清单与明细
        Family otherFamily = familyService.createFamily("别人家_" + suffix, outsider.getId());
        familyService.addMember(otherFamily.getId(), husband.getId());
        LocalDate otherDate = date.plusDays(3);
        menuService.addItem(otherFamily.getId(), outsider.getId(), otherDate, "LUNCH",
                soupRecipe.getId(), 2, null);
        ShoppingListDetail otherDetail = shoppingListService.generateList(
                otherFamily.getId(), outsider.getId(), otherDate);
        ShoppingItem otherItem = otherDetail.getItems().get(0);
        assertThatThrownBy(() -> shoppingListService.updateItemPurchased(
                family.getId(), husband.getId(), otherDetail.getList().getId(),
                otherItem.getId(), true))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.SHOPPING_LIST_NOT_FOUND.getCode());
        assertThatThrownBy(() -> shoppingListService.updateItemPurchased(
                family.getId(), husband.getId(), list.getId(), otherItem.getId(), true))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.SHOPPING_ITEM_NOT_FOUND.getCode());
    }

    private Recipe createRecipe(Long dishId, String name, int baseServings,
                                List<RecipeIngredient> ingredients) {
        Recipe recipe = new Recipe();
        recipe.setDishId(dishId);
        recipe.setName(name);
        recipe.setStatus(Recipe.STATUS_PUBLISHED);
        recipe.setBaseServings(baseServings);
        return recipeService.createRecipe(recipe, List.of(), ingredients);
    }

    private RecipeIngredient buildIngredient(String name, String key, String amount, String unit,
                                             String remark) {
        RecipeIngredient ingredient = new RecipeIngredient();
        ingredient.setIngredientName(name);
        ingredient.setIngredientKey(key);
        ingredient.setAmount(amount == null ? null : new BigDecimal(amount));
        ingredient.setUnit(unit);
        ingredient.setRemark(remark);
        return ingredient;
    }

    private String uniqueSuffix() {
        return Long.toString(System.nanoTime());
    }
}
