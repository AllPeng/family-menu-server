package com.familymenu.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.familymenu.business.dish.entity.Dish;
import com.familymenu.business.dish.service.DishService;
import com.familymenu.business.family.entity.Family;
import com.familymenu.business.family.service.FamilyService;
import com.familymenu.business.recipe.entity.Recipe;
import com.familymenu.business.recipe.service.RecipeService;
import com.familymenu.business.task.entity.FamilyTask;
import com.familymenu.business.task.service.TaskService;
import com.familymenu.business.user.entity.User;
import com.familymenu.business.user.service.UserService;
import com.familymenu.common.exception.BusinessException;
import com.familymenu.common.exception.ErrorCode;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * 家庭任务业务流程测试（事务回滚，不污染数据库）：发布、领取、完成、取消与成员权限。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
class TaskFlowTest {

    @Autowired
    private UserService userService;

    @Autowired
    private FamilyService familyService;

    @Autowired
    private DishService dishService;

    @Autowired
    private RecipeService recipeService;

    @Autowired
    private TaskService taskService;

    @Test
    void cookingAndShoppingTaskShouldFollowPublishClaimCompleteFlow() {
        String suffix = uniqueSuffix();
        User wife = userService.createUser("task_wife_" + suffix, "secret123", "媳妇", null);
        User husband = userService.createUser("task_husband_" + suffix, "secret123", "老公", null);
        User outsider = userService.createUser("task_outsider_" + suffix, "secret123", "外人", null);
        Family family = familyService.createFamily("任务家庭_" + suffix, wife.getId());
        familyService.addMember(family.getId(), husband.getId());

        Dish dish = new Dish();
        dish.setName("任务菜品_" + suffix);
        dish.setCategory("家常热菜");
        dish.setStatus(Dish.STATUS_ON_SHELF);
        Dish createdDish = dishService.createDish(dish);

        Recipe published = createRecipe(createdDish.getId(), "红烧肉_" + suffix, Recipe.STATUS_PUBLISHED);
        Recipe draft = createRecipe(createdDish.getId(), "草稿菜谱_" + suffix, Recipe.STATUS_DRAFT);

        // 媳妇从菜谱发布做菜任务：标题默认取菜谱名称，待领取
        FamilyTask cookingTask = taskService.createTask(
                family.getId(), wife.getId(), "cooking", null, " 少油少盐 ", published.getId());
        assertThat(cookingTask.getTaskType()).isEqualTo(FamilyTask.TYPE_COOKING);
        assertThat(cookingTask.getTitle()).isEqualTo("红烧肉_" + suffix);
        assertThat(cookingTask.getRemark()).isEqualTo("少油少盐");
        assertThat(cookingTask.getRecipeId()).isEqualTo(published.getId());
        assertThat(cookingTask.getStatus()).isEqualTo(FamilyTask.STATUS_PENDING);
        assertThat(cookingTask.getCreatorId()).isEqualTo(wife.getId());
        assertThat(cookingTask.getAssigneeId()).isNull();
        assertThat(cookingTask.getCreatedAt()).isNotNull();

        // 媳妇发布采购任务
        FamilyTask shoppingTask = taskService.createTask(
                family.getId(), wife.getId(), "SHOPPING", "  买点水果  ", "苹果、橙子", null);
        assertThat(shoppingTask.getTaskType()).isEqualTo(FamilyTask.TYPE_SHOPPING);
        assertThat(shoppingTask.getTitle()).isEqualTo("买点水果");
        assertThat(shoppingTask.getRemark()).isEqualTo("苹果、橙子");
        assertThat(shoppingTask.getStatus()).isEqualTo(FamilyTask.STATUS_PENDING);

        // 类型非法、标题为空、菜谱未发布或不存在
        assertThatThrownBy(() -> taskService.createTask(
                family.getId(), wife.getId(), "CLEANING", "打扫卫生", null, null))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.TASK_TYPE_INVALID.getCode());
        assertThatThrownBy(() -> taskService.createTask(
                family.getId(), wife.getId(), FamilyTask.TYPE_SHOPPING, "   ", null, null))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.BAD_REQUEST.getCode());
        assertThatThrownBy(() -> taskService.createTask(
                family.getId(), wife.getId(), FamilyTask.TYPE_COOKING, "做菜", null, draft.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.RECIPE_NOT_PUBLISHED.getCode());
        assertThatThrownBy(() -> taskService.createTask(
                family.getId(), wife.getId(), FamilyTask.TYPE_COOKING, "做菜", null, -1L))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.RECIPE_NOT_FOUND.getCode());

        // 非家庭成员不能发布、查看或操作任务
        assertThatThrownBy(() -> taskService.createTask(
                family.getId(), outsider.getId(), FamilyTask.TYPE_SHOPPING, "买水果", null, null))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FORBIDDEN.getCode());
        assertThatThrownBy(() -> taskService.listTasks(family.getId(), outsider.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FORBIDDEN.getCode());
        assertThatThrownBy(() -> taskService.claimTask(family.getId(), outsider.getId(), cookingTask.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FORBIDDEN.getCode());

        // 发布人不能领取自己发布的任务
        assertThatThrownBy(() -> taskService.claimTask(family.getId(), wife.getId(), cookingTask.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.TASK_CANNOT_CLAIM_SELF.getCode());

        // 老公领取红烧肉任务
        FamilyTask claimed = taskService.claimTask(family.getId(), husband.getId(), cookingTask.getId());
        assertThat(claimed.getStatus()).isEqualTo(FamilyTask.STATUS_ACCEPTED);
        assertThat(claimed.getAssigneeId()).isEqualTo(husband.getId());
        assertThat(claimed.getAcceptedAt()).isNotNull();

        // 重复领取提示已被领取
        assertThatThrownBy(() -> taskService.claimTask(family.getId(), husband.getId(), cookingTask.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.TASK_ALREADY_CLAIMED.getCode());

        // 非领取人不能完成任务
        assertThatThrownBy(() -> taskService.completeTask(family.getId(), wife.getId(), cookingTask.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FORBIDDEN.getCode());

        // 领取人完成任务
        FamilyTask completed = taskService.completeTask(family.getId(), husband.getId(), cookingTask.getId());
        assertThat(completed.getStatus()).isEqualTo(FamilyTask.STATUS_COMPLETED);
        assertThat(completed.getCompletedAt()).isNotNull();

        // 已完成的任务不能取消
        assertThatThrownBy(() -> taskService.cancelTask(family.getId(), wife.getId(), cookingTask.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.TASK_STATUS_NOT_ALLOWED.getCode());

        // 非发布人不能取消任务
        assertThatThrownBy(() -> taskService.cancelTask(
                family.getId(), husband.getId(), shoppingTask.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.FORBIDDEN.getCode());

        // 发布人取消待领取的采购任务
        FamilyTask cancelled = taskService.cancelTask(family.getId(), wife.getId(), shoppingTask.getId());
        assertThat(cancelled.getStatus()).isEqualTo(FamilyTask.STATUS_CANCELLED);
        assertThat(cancelled.getCancelledAt()).isNotNull();
        assertThatThrownBy(() -> taskService.claimTask(
                family.getId(), husband.getId(), shoppingTask.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.TASK_STATUS_NOT_ALLOWED.getCode());
        assertThatThrownBy(() -> taskService.cancelTask(family.getId(), wife.getId(), shoppingTask.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.TASK_STATUS_NOT_ALLOWED.getCode());

        // 发布人可取消已领取但未完成的任务
        FamilyTask secondShopping = taskService.createTask(
                family.getId(), wife.getId(), FamilyTask.TYPE_SHOPPING, "买瓶酱油", null, null);
        taskService.claimTask(family.getId(), husband.getId(), secondShopping.getId());
        FamilyTask cancelledAccepted = taskService.cancelTask(
                family.getId(), wife.getId(), secondShopping.getId());
        assertThat(cancelledAccepted.getStatus()).isEqualTo(FamilyTask.STATUS_CANCELLED);

        // 列表按发布时间倒序返回全部任务
        List<FamilyTask> tasks = taskService.listTasks(family.getId(), husband.getId());
        assertThat(tasks).extracting(FamilyTask::getId)
                .containsExactly(
                        secondShopping.getId(), shoppingTask.getId(),
                        cookingTask.getId());
        assertThat(tasks.get(0).getCreatorId()).isEqualTo(wife.getId());

        // 其他家庭任务不可操作
        Family otherFamily = familyService.createFamily("另一个任务家庭_" + suffix, outsider.getId());
        FamilyTask otherTask = taskService.createTask(
                otherFamily.getId(), outsider.getId(), FamilyTask.TYPE_SHOPPING, "买鸡蛋", null, null);
        assertThatThrownBy(() -> taskService.claimTask(
                family.getId(), husband.getId(), otherTask.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.TASK_NOT_FOUND.getCode());
    }

    private Recipe createRecipe(Long dishId, String name, int status) {
        Recipe recipe = new Recipe();
        recipe.setDishId(dishId);
        recipe.setName(name);
        recipe.setStatus(status);
        recipe.setBaseServings(2);
        return recipeService.createRecipe(recipe, List.of(), List.of());
    }

    private String uniqueSuffix() {
        return Long.toString(System.nanoTime());
    }
}
