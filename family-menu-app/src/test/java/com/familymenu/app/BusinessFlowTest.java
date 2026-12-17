package com.familymenu.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.familymenu.business.dish.entity.Dish;
import com.familymenu.business.dish.service.DishService;
import com.familymenu.business.family.dto.UserFamily;
import com.familymenu.business.family.entity.Family;
import com.familymenu.business.family.entity.FamilyMember;
import com.familymenu.business.family.service.FamilyService;
import com.familymenu.business.recipe.dto.IngredientSummary;
import com.familymenu.business.recipe.dto.RecipeDetail;
import com.familymenu.business.recipe.entity.Recipe;
import com.familymenu.business.recipe.entity.RecipeIngredient;
import com.familymenu.business.recipe.entity.RecipeStep;
import com.familymenu.business.recipe.service.IngredientService;
import com.familymenu.business.recipe.service.RecipeService;
import com.familymenu.business.user.entity.User;
import com.familymenu.business.user.service.UserService;
import com.familymenu.common.exception.BusinessException;
import com.familymenu.common.exception.ErrorCode;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * 家庭、菜品、菜谱、食材业务流程测试（事务回滚，不污染数据库）。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
class BusinessFlowTest {

    @Autowired
    private UserService userService;

    @Autowired
    private FamilyService familyService;

    @Autowired
    private DishService dishService;

    @Autowired
    private RecipeService recipeService;

    @Autowired
    private IngredientService ingredientService;

    @Test
    void familyCreateRenameAndDissolve() {
        String suffix = uniqueSuffix();
        User owner = userService.createUser("fam_owner_" + suffix, "secret123", "家庭创建者", null);
        User other = userService.createUser("fam_other_" + suffix, "secret123", "其他用户", null);

        Family family = familyService.createFamily(" 测试家庭_" + suffix + " ", owner.getId());
        assertThat(family.getId()).isNotNull();
        assertThat(family.getInviteCode()).hasSize(8);
        assertThat(familyService.listMembers(family.getId())).hasSize(1);
        assertThat(familyService.countActiveMembers(List.of(family.getId())))
                .containsEntry(family.getId(), 1L);

        IPage<Family> page = familyService.pageFamilies("测试家庭_" + suffix, 1, 10);
        assertThat(page.getTotal()).isEqualTo(1);
        assertThat(page.getRecords().get(0).getFamilyName()).isEqualTo("测试家庭_" + suffix);

        Family renamed = familyService.renameFamily(family.getId(), "新家庭名称_" + suffix, owner.getId());
        assertThat(renamed.getFamilyName()).isEqualTo("新家庭名称_" + suffix);

        // 同一用户只能创建一个家庭，但可以加入其他人的家庭
        assertThatThrownBy(() -> familyService.createFamily("第二个家庭_" + suffix, owner.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FAMILY_CREATE_LIMIT.getCode());

        // 添加家庭成员：可跨家庭加入，同一家庭不可重复添加
        FamilyMember added = familyService.addMember(family.getId(), other.getId());
        assertThat(added.getRole()).isEqualTo(FamilyMember.ROLE_MEMBER);
        assertThat(familyService.listMembers(family.getId())).hasSize(2);
        assertThat(familyService.countActiveMembers(List.of(family.getId())))
                .containsEntry(family.getId(), 2L);
        assertThatThrownBy(() -> familyService.addMember(family.getId(), other.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FAMILY_MEMBER_ALREADY_EXISTS.getCode());
        assertThatThrownBy(() -> familyService.addMember(family.getId(), -1L))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.USER_NOT_FOUND.getCode());

        assertThatThrownBy(() -> familyService.dissolveFamily(family.getId(), other.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FORBIDDEN.getCode());

        familyService.dissolveFamily(family.getId(), owner.getId());
        assertThat(familyService.countActiveMembers(List.of(family.getId())))
                .doesNotContainKey(family.getId());
        assertThatThrownBy(() -> familyService.listMembers(family.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FAMILY_NOT_FOUND.getCode());

        // 家庭解散后不再占用创建额度，可以重新创建家庭
        Family recreated = familyService.createFamily("重建家庭_" + suffix, owner.getId());
        assertThat(recreated.getId()).isNotNull();
        assertThat(recreated.getId()).isNotEqualTo(family.getId());
    }

    @Test
    void userFamilyListAndJoinByInviteCode() {
        String suffix = uniqueSuffix();
        User owner = userService.createUser("wx_owner_" + suffix, "secret123", "家庭主", null);
        User joiner = userService.createUser("wx_joiner_" + suffix, "secret123", "加入者", null);
        User outsider = userService.createUser("wx_outsider_" + suffix, "secret123", "局外人", null);

        Family family = familyService.createFamily("邀请家庭_" + suffix, owner.getId());

        // 创建者在我的家庭中角色为 OWNER
        List<UserFamily> ownerFamilies = familyService.listUserFamilies(owner.getId());
        assertThat(ownerFamilies).hasSize(1);
        assertThat(ownerFamilies.get(0).getFamily().getId()).isEqualTo(family.getId());
        assertThat(ownerFamilies.get(0).getMembership().getRole()).isEqualTo(FamilyMember.ROLE_OWNER);

        // 非成员不能访问家庭
        assertThatThrownBy(() -> familyService.requireActiveMember(family.getId(), outsider.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FORBIDDEN.getCode());

        // 无效邀请码
        assertThatThrownBy(() -> familyService.joinByInviteCode(joiner.getId(), "NOTEXIST"))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FAMILY_INVITE_CODE_INVALID.getCode());

        // 邀请码忽略大小写与首尾空格
        FamilyMember joined = familyService.joinByInviteCode(
                joiner.getId(), " " + family.getInviteCode().toLowerCase() + " ");
        assertThat(joined.getRole()).isEqualTo(FamilyMember.ROLE_MEMBER);
        assertThat(familyService.requireActiveMember(family.getId(), joiner.getId()).getRole())
                .isEqualTo(FamilyMember.ROLE_MEMBER);
        assertThatThrownBy(() -> familyService.joinByInviteCode(joiner.getId(), family.getInviteCode()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FAMILY_MEMBER_ALREADY_EXISTS.getCode());

        List<UserFamily> joinerFamilies = familyService.listUserFamilies(joiner.getId());
        assertThat(joinerFamilies).hasSize(1);
        assertThat(joinerFamilies.get(0).getMembership().getRole()).isEqualTo(FamilyMember.ROLE_MEMBER);
        assertThat(familyService.listUserFamilies(outsider.getId())).isEmpty();

        // 解散后不再出现在我的家庭中
        familyService.dissolveFamily(family.getId(), owner.getId());
        assertThat(familyService.listUserFamilies(owner.getId())).isEmpty();
        assertThat(familyService.listUserFamilies(joiner.getId())).isEmpty();
    }

    @Test
    void dishCreateUpdateAndDelete() {
        String suffix = uniqueSuffix();
        String name = "测试菜品_" + suffix;

        Dish created = dishService.createDish(buildDish(name, "家常热菜"));
        assertThat(created.getId()).isNotNull();
        assertThat(created.getSort()).isZero();

        assertThatThrownBy(() -> dishService.createDish(buildDish(name, "家常热菜")))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.DISH_ALREADY_EXISTS.getCode());

        String newName = name + "_改";
        Dish update = buildDish(newName, "素食时蔬");
        update.setDescription(null);
        update.setStatus(Dish.STATUS_OFF_SHELF);
        dishService.updateDish(created.getId(), update);

        Dish reloaded = dishService.getById(created.getId());
        assertThat(reloaded.getName()).isEqualTo(newName);
        assertThat(reloaded.getCategory()).isEqualTo("素食时蔬");
        assertThat(reloaded.getDescription()).isNull();
        assertThat(reloaded.getStatus()).isEqualTo(Dish.STATUS_OFF_SHELF);

        IPage<Dish> page = dishService.pageDishes(newName, Dish.STATUS_OFF_SHELF, 1, 10);
        assertThat(page.getTotal()).isEqualTo(1);

        dishService.deleteDish(created.getId());
        assertThat(dishService.getById(created.getId())).isNull();
        assertThatThrownBy(() -> dishService.deleteDish(created.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.DISH_NOT_FOUND.getCode());
    }

    @Test
    void recipeWithStepsAndIngredientsShouldMaintainSummary() {
        String suffix = uniqueSuffix();
        String ingredientName = "测试食材_" + suffix;
        Dish dish = dishService.createDish(buildDish("菜谱测试菜_" + suffix, "家常热菜"));

        Recipe recipe = new Recipe();
        recipe.setDishId(dish.getId());
        recipe.setName("测试菜谱_" + suffix);
        recipe.setStatus(Recipe.STATUS_PUBLISHED);
        recipe.setPrepTime(10);
        recipe.setCookTime(20);
        recipe.setBaseServings(3);

        RecipeIngredient ingredient = new RecipeIngredient();
        ingredient.setIngredientName(ingredientName);
        ingredient.setAmount(new BigDecimal("100"));
        ingredient.setUnit("g");

        RecipeStep firstStep = new RecipeStep();
        firstStep.setTitle("准备");
        firstStep.setContent("切好食材");
        RecipeStep secondStep = new RecipeStep();
        secondStep.setContent("下锅翻炒");

        Recipe created = recipeService.createRecipe(recipe, List.of(firstStep, secondStep), List.of(ingredient));
        RecipeDetail detail = recipeService.getDetail(created.getId());
        assertThat(detail.getSteps()).hasSize(2);
        assertThat(detail.getSteps().get(0).getStepNo()).isEqualTo(1);
        assertThat(detail.getSteps().get(1).getStepNo()).isEqualTo(2);
        assertThat(detail.getIngredients()).hasSize(1);
        assertThat(detail.getIngredients().get(0).getIngredientKey()).isEqualTo(ingredientName);
        assertThat(detail.getIngredients().get(0).getIsEssential()).isEqualTo(RecipeIngredient.ESSENTIAL_YES);

        IPage<IngredientSummary> summaryPage = ingredientService.pageIngredients(ingredientName, 1, 10);
        assertThat(summaryPage.getTotal()).isEqualTo(1);
        IngredientSummary summary = summaryPage.getRecords().get(0);
        assertThat(summary.getIngredientName()).isEqualTo(ingredientName);
        assertThat(summary.getRecipeCount()).isEqualTo(1L);
        assertThat(summary.getUnits()).isEqualTo("g");

        // 更新：步骤与食材整体替换
        Recipe update = new Recipe();
        update.setDishId(dish.getId());
        update.setName("测试菜谱_" + suffix + "_改");
        update.setStatus(Recipe.STATUS_PUBLISHED);
        RecipeStep newStep = new RecipeStep();
        newStep.setContent("新的唯一制作步骤");
        RecipeIngredient newIngredient = new RecipeIngredient();
        newIngredient.setIngredientName(ingredientName);
        newIngredient.setAmount(new BigDecimal("50"));
        newIngredient.setUnit("ml");

        recipeService.updateRecipe(created.getId(), update, List.of(newStep), List.of(newIngredient));
        RecipeDetail updatedDetail = recipeService.getDetail(created.getId());
        assertThat(updatedDetail.getRecipe().getName()).isEqualTo("测试菜谱_" + suffix + "_改");
        assertThat(updatedDetail.getSteps()).hasSize(1);
        assertThat(updatedDetail.getSteps().get(0).getContent()).isEqualTo("新的唯一制作步骤");
        assertThat(updatedDetail.getIngredients()).hasSize(1);
        assertThat(updatedDetail.getIngredients().get(0).getUnit()).isEqualTo("ml");

        // 缺少所属菜品时拒绝创建
        Recipe invalidRecipe = new Recipe();
        invalidRecipe.setDishId(-1L);
        invalidRecipe.setName("无效菜谱_" + suffix);
        assertThatThrownBy(() -> recipeService.createRecipe(invalidRecipe, List.of(), List.of()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.DISH_NOT_FOUND.getCode());

        recipeService.deleteRecipe(created.getId());
        assertThatThrownBy(() -> recipeService.getDetail(created.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.RECIPE_NOT_FOUND.getCode());
        assertThat(ingredientService.pageIngredients(ingredientName, 1, 10).getTotal()).isZero();
    }

    private Dish buildDish(String name, String category) {
        Dish dish = new Dish();
        dish.setName(name);
        dish.setCategory(category);
        dish.setDescription("测试简介");
        dish.setStatus(Dish.STATUS_ON_SHELF);
        return dish;
    }

    private String uniqueSuffix() {
        return Long.toString(System.nanoTime());
    }
}
