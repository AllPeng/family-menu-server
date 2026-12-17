package com.familymenu.app;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.familymenu.business.dish.entity.Dish;
import com.familymenu.business.dish.service.DishService;
import com.familymenu.business.recipe.entity.Recipe;
import com.familymenu.business.recipe.service.RecipeService;
import com.familymenu.web.wechat.WechatMiniAppClient;
import com.familymenu.web.wechat.WechatSession;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

/**
 * 小程序家庭任务接口测试：发布、领取、完成、取消与权限。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MiniAppTaskApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DishService dishService;

    @Autowired
    private RecipeService recipeService;

    @MockitoBean
    private WechatMiniAppClient wechatMiniAppClient;

    @Test
    void familyTaskPublishClaimCompleteAndCancelFlow() throws Exception {
        String suffix = Long.toString(System.nanoTime());
        String wifeToken = wxLogin("code-tw", "wx_task_wife_" + suffix, "媳妇");
        String husbandToken = wxLogin("code-th", "wx_task_husband_" + suffix, "老公");
        String outsiderToken = wxLogin("code-to", "wx_task_outsider_" + suffix, "非成员");

        // 媳妇创建家庭，老公通过邀请码加入
        MvcResult familyResult = mockMvc.perform(post("/api/v1/app/families")
                        .header("Authorization", "Bearer " + wifeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"familyName\":\"任务测试家庭\"}"))
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        String familyId = readData(familyResult).path("id").asText();
        String inviteCode = readData(familyResult).path("inviteCode").asText();
        mockMvc.perform(post("/api/v1/app/families/join")
                        .header("Authorization", "Bearer " + husbandToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"inviteCode\":\"" + inviteCode + "\"}"))
                .andExpect(jsonPath("$.code").value(200));

        // 准备已发布菜谱
        Recipe recipe = createRecipe("红烧肉菜品_" + suffix, "红烧肉_" + suffix);

        // 媳妇从菜谱发布做菜任务，标题默认取菜谱名称
        MvcResult cookingResult = mockMvc.perform(post("/api/v1/app/families/" + familyId + "/tasks")
                        .header("Authorization", "Bearer " + wifeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"taskType\":\"COOKING\",\"recipeId\":\"" + recipe.getId()
                                + "\",\"remark\":\"少油少盐\"}"))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.taskType").value("COOKING"))
                .andExpect(jsonPath("$.data.title").value("红烧肉_" + suffix))
                .andExpect(jsonPath("$.data.remark").value("少油少盐"))
                .andExpect(jsonPath("$.data.recipeId").value(recipe.getId().toString()))
                .andExpect(jsonPath("$.data.status").value(0))
                .andExpect(jsonPath("$.data.creatorName").value("媳妇"))
                .andReturn();
        String cookingTaskId = readData(cookingResult).path("id").asText();

        // 媳妇发布采购任务
        MvcResult shoppingResult = mockMvc.perform(post("/api/v1/app/families/" + familyId + "/tasks")
                        .header("Authorization", "Bearer " + wifeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"taskType\":\"SHOPPING\",\"title\":\"买点水果\",\"remark\":\"苹果、橙子\"}"))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.taskType").value("SHOPPING"))
                .andExpect(jsonPath("$.data.title").value("买点水果"))
                .andExpect(jsonPath("$.data.status").value(0))
                .andReturn();
        String shoppingTaskId = readData(shoppingResult).path("id").asText();

        // 任务类型非法、标题为空
        mockMvc.perform(post("/api/v1/app/families/" + familyId + "/tasks")
                        .header("Authorization", "Bearer " + wifeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"taskType\":\"CLEANING\",\"title\":\"打扫卫生\"}"))
                .andExpect(jsonPath("$.code").value(2402));
        mockMvc.perform(post("/api/v1/app/families/" + familyId + "/tasks")
                        .header("Authorization", "Bearer " + wifeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"taskType\":\"SHOPPING\",\"title\":\"  \"}"))
                .andExpect(jsonPath("$.code").value(400));

        // 非成员不能查看、发布或领取
        mockMvc.perform(get("/api/v1/app/families/" + familyId + "/tasks")
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(post("/api/v1/app/families/" + familyId + "/tasks")
                        .header("Authorization", "Bearer " + outsiderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"taskType\":\"SHOPPING\",\"title\":\"买水果\"}"))
                .andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(post("/api/v1/app/families/" + familyId + "/tasks/" + cookingTaskId + "/claim")
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(jsonPath("$.code").value(403));

        // 未登录不能访问
        mockMvc.perform(get("/api/v1/app/families/" + familyId + "/tasks"))
                .andExpect(jsonPath("$.code").value(401));

        // 媳妇不能领取自己发布的任务
        mockMvc.perform(post("/api/v1/app/families/" + familyId + "/tasks/" + cookingTaskId + "/claim")
                        .header("Authorization", "Bearer " + wifeToken))
                .andExpect(jsonPath("$.code").value(2403));

        // 老公领取红烧肉任务
        mockMvc.perform(post("/api/v1/app/families/" + familyId + "/tasks/" + cookingTaskId + "/claim")
                        .header("Authorization", "Bearer " + husbandToken))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(1))
                .andExpect(jsonPath("$.data.assigneeName").value("老公"))
                .andExpect(jsonPath("$.data.acceptedAt").isNotEmpty());
        // 重复领取被拒绝
        mockMvc.perform(post("/api/v1/app/families/" + familyId + "/tasks/" + cookingTaskId + "/claim")
                        .header("Authorization", "Bearer " + husbandToken))
                .andExpect(jsonPath("$.code").value(2404));

        // 老公领取采购任务
        mockMvc.perform(post("/api/v1/app/families/" + familyId + "/tasks/" + shoppingTaskId + "/claim")
                        .header("Authorization", "Bearer " + husbandToken))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(1));

        // 非领取人不能完成
        mockMvc.perform(post("/api/v1/app/families/" + familyId + "/tasks/" + cookingTaskId + "/complete")
                        .header("Authorization", "Bearer " + wifeToken))
                .andExpect(jsonPath("$.code").value(403));

        // 老公完成红烧肉任务
        mockMvc.perform(post("/api/v1/app/families/" + familyId + "/tasks/" + cookingTaskId + "/complete")
                        .header("Authorization", "Bearer " + husbandToken))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(2))
                .andExpect(jsonPath("$.data.completedAt").isNotEmpty());

        // 非发布人不能取消
        mockMvc.perform(post("/api/v1/app/families/" + familyId + "/tasks/" + shoppingTaskId + "/cancel")
                        .header("Authorization", "Bearer " + husbandToken))
                .andExpect(jsonPath("$.code").value(403));

        // 媳妇取消已领取的采购任务
        mockMvc.perform(post("/api/v1/app/families/" + familyId + "/tasks/" + shoppingTaskId + "/cancel")
                        .header("Authorization", "Bearer " + wifeToken))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(3))
                .andExpect(jsonPath("$.data.cancelledAt").isNotEmpty());

        // 任务列表包含发布人、领取人信息
        mockMvc.perform(get("/api/v1/app/families/" + familyId + "/tasks")
                        .header("Authorization", "Bearer " + husbandToken))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].id").value(shoppingTaskId))
                .andExpect(jsonPath("$.data[0].title").value("买点水果"))
                .andExpect(jsonPath("$.data[0].status").value(3))
                .andExpect(jsonPath("$.data[0].creatorName").value("媳妇"))
                .andExpect(jsonPath("$.data[0].assigneeName").value("老公"))
                .andExpect(jsonPath("$.data[1].id").value(cookingTaskId))
                .andExpect(jsonPath("$.data[1].status").value(2))
                .andExpect(jsonPath("$.data[1].assigneeName").value("老公"));

        // 不存在的任务提示 2401
        mockMvc.perform(post("/api/v1/app/families/" + familyId + "/tasks/999999/claim")
                        .header("Authorization", "Bearer " + husbandToken))
                .andExpect(jsonPath("$.code").value(2401));
    }

    private Recipe createRecipe(String dishName, String name) {
        Dish dish = new Dish();
        dish.setName(dishName);
        dish.setCategory("家常热菜");
        dish.setStatus(Dish.STATUS_ON_SHELF);
        Dish createdDish = dishService.createDish(dish);

        Recipe recipe = new Recipe();
        recipe.setDishId(createdDish.getId());
        recipe.setName(name);
        recipe.setStatus(Recipe.STATUS_PUBLISHED);
        recipe.setBaseServings(2);
        return recipeService.createRecipe(recipe, List.of(), List.of());
    }

    private String wxLogin(String code, String openid, String nickname) throws Exception {
        given(wechatMiniAppClient.code2Session(code)).willReturn(new WechatSession(openid, null));
        MvcResult result = mockMvc.perform(post("/api/v1/auth/wx-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + code + "\",\"nickname\":\"" + nickname + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        return readData(result).path("token").asText();
    }

    private JsonNode readData(MvcResult result) throws Exception {
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
        return root.path("data");
    }
}
