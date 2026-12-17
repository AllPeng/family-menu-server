package com.familymenu.app;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.familymenu.business.dish.entity.Dish;
import com.familymenu.business.dish.service.DishService;
import com.familymenu.business.recipe.entity.Recipe;
import com.familymenu.business.recipe.entity.RecipeIngredient;
import com.familymenu.business.recipe.entity.RecipeStep;
import com.familymenu.business.recipe.service.RecipeService;
import com.familymenu.web.wechat.WechatMiniAppClient;
import com.familymenu.web.wechat.WechatSession;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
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
 * 小程序点菜接口测试：菜谱浏览、当天菜单、加菜/移除与家庭成员权限。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MiniAppOrderApiTest {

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
    void recipeBrowsingAndMenuOrderingFlow() throws Exception {
        String suffix = Long.toString(System.nanoTime());
        String tokenA = wxLogin("code-oa", "wx_order_a_" + suffix, "点菜人");
        String tokenB = wxLogin("code-ob", "wx_order_b_" + suffix, "非成员");
        String tokenC = wxLogin("code-oc", "wx_order_c_" + suffix, "普通成员");

        // 创建家庭
        MvcResult familyResult = mockMvc.perform(post("/api/v1/app/families")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"familyName\":\"点菜测试家庭\"}"))
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        String familyId = readData(familyResult).path("id").asText();
        String inviteCode = readData(familyResult).path("inviteCode").asText();

        // C 通过邀请码加入家庭，成为普通成员
        mockMvc.perform(post("/api/v1/app/families/join")
                        .header("Authorization", "Bearer " + tokenC)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"inviteCode\":\"" + inviteCode + "\"}"))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.myRole").value("MEMBER"));

        // 准备已发布与草稿菜谱
        Recipe published = createRecipe(
                "点菜菜品_" + suffix, "已发布点菜菜谱_" + suffix, Recipe.STATUS_PUBLISHED, 2, suffix);
        Recipe draft = createRecipe(
                "草稿菜品_" + suffix, "草稿点菜菜谱_" + suffix, Recipe.STATUS_DRAFT, 2, suffix);
        String date = LocalDate.now().toString();

        // 小程序菜谱列表仅返回已发布菜谱
        mockMvc.perform(get("/api/v1/app/recipes")
                        .header("Authorization", "Bearer " + tokenA)
                        .param("keyword", suffix))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].id").value(published.getId().toString()))
                .andExpect(jsonPath("$.data.records[0].dishName").value("点菜菜品_" + suffix))
                .andExpect(jsonPath("$.data.records[0].name").value("已发布点菜菜谱_" + suffix));

        // 已发布菜谱详情包含步骤和食材
        mockMvc.perform(get("/api/v1/app/recipes/" + published.getId())
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.recipe.name").value("已发布点菜菜谱_" + suffix))
                .andExpect(jsonPath("$.data.steps.length()").value(1))
                .andExpect(jsonPath("$.data.steps[0].content").value("切块下锅"))
                .andExpect(jsonPath("$.data.ingredients.length()").value(1))
                .andExpect(jsonPath("$.data.ingredients[0].ingredientName").value("五花肉_" + suffix));

        // 草稿菜谱详情不可见
        mockMvc.perform(get("/api/v1/app/recipes/" + draft.getId())
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(jsonPath("$.code").value(2201));

        // 当天还没有菜单
        mockMvc.perform(get("/api/v1/app/families/" + familyId + "/menus/day")
                        .header("Authorization", "Bearer " + tokenA)
                        .param("date", date))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isEmpty());

        // 非成员不能查看/加菜
        mockMvc.perform(get("/api/v1/app/families/" + familyId + "/menus/day")
                        .header("Authorization", "Bearer " + tokenB)
                        .param("date", date))
                .andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(post("/api/v1/app/families/" + familyId + "/menus/items")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addItemBody(date, "LUNCH", published.getId().toString(), null)))
                .andExpect(jsonPath("$.code").value(403));

        // 用餐时段非法
        mockMvc.perform(post("/api/v1/app/families/" + familyId + "/menus/items")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addItemBody(date, "SUPPER", published.getId().toString(), null)))
                .andExpect(jsonPath("$.code").value(2301));

        // 草稿菜谱不能加入菜单
        mockMvc.perform(post("/api/v1/app/families/" + familyId + "/menus/items")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addItemBody(date, "LUNCH", draft.getId().toString(), null)))
                .andExpect(jsonPath("$.code").value(2202));

        // 添加已发布菜谱到午餐，份数默认取菜谱标准份数
        MvcResult addResult = mockMvc.perform(post("/api/v1/app/families/" + familyId + "/menus/items")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addItemBody(date, "LUNCH", published.getId().toString(), "少油")))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.recipeName").value("已发布点菜菜谱_" + suffix))
                .andExpect(jsonPath("$.data.dishName").value("点菜菜品_" + suffix))
                .andExpect(jsonPath("$.data.servings").value(2))
                .andExpect(jsonPath("$.data.remark").value("少油"))
                .andReturn();
        String itemId = readData(addResult).path("id").asText();

        // 同一餐次重复添加被拒绝
        mockMvc.perform(post("/api/v1/app/families/" + familyId + "/menus/items")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addItemBody(date, "LUNCH", published.getId().toString(), null)))
                .andExpect(jsonPath("$.code").value(2303));

        // 当天菜单返回午餐及菜品
        mockMvc.perform(get("/api/v1/app/families/" + familyId + "/menus/day")
                        .header("Authorization", "Bearer " + tokenA)
                        .param("date", date))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].mealType").value("LUNCH"))
                .andExpect(jsonPath("$.data[0].items.length()").value(1))
                .andExpect(jsonPath("$.data[0].items[0].id").value(itemId))
                .andExpect(jsonPath("$.data[0].items[0].servings").value(2));

        // 非成员不能移除菜品
        mockMvc.perform(delete("/api/v1/app/families/" + familyId + "/menus/items/" + itemId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(jsonPath("$.code").value(403));

        // 普通成员不能移除 OWNER 添加的菜品
        mockMvc.perform(delete("/api/v1/app/families/" + familyId + "/menus/items/" + itemId)
                        .header("Authorization", "Bearer " + tokenC))
                .andExpect(jsonPath("$.code").value(403));

        // 移除菜品后菜单清空
        mockMvc.perform(delete("/api/v1/app/families/" + familyId + "/menus/items/" + itemId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get("/api/v1/app/families/" + familyId + "/menus/day")
                        .header("Authorization", "Bearer " + tokenA)
                        .param("date", date))
                .andExpect(jsonPath("$.data").isEmpty());

        // 重复移除提示菜品不存在
        mockMvc.perform(delete("/api/v1/app/families/" + familyId + "/menus/items/" + itemId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(jsonPath("$.code").value(2302));

        // 普通成员可以在父母家点菜（不同餐次），OWNER 可以移除成员添加的菜品
        MvcResult memberAddResult = mockMvc.perform(post("/api/v1/app/families/" + familyId + "/menus/items")
                        .header("Authorization", "Bearer " + tokenC)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addItemBody(date, "DINNER", published.getId().toString(), null)))
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        String memberItemId = readData(memberAddResult).path("id").asText();
        mockMvc.perform(delete("/api/v1/app/families/" + familyId + "/menus/items/" + memberItemId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get("/api/v1/app/families/" + familyId + "/menus/day")
                        .header("Authorization", "Bearer " + tokenA)
                        .param("date", date))
                .andExpect(jsonPath("$.data").isEmpty());

        // 未登录不能访问点菜接口
        mockMvc.perform(get("/api/v1/app/families/" + familyId + "/menus/day").param("date", date))
                .andExpect(jsonPath("$.code").value(401));
        mockMvc.perform(get("/api/v1/app/recipes"))
                .andExpect(jsonPath("$.code").value(401));
    }

    private Recipe createRecipe(String dishName, String name, int status, int baseServings, String suffix) {
        Dish dish = new Dish();
        dish.setName(dishName);
        dish.setCategory("家常热菜");
        dish.setStatus(Dish.STATUS_ON_SHELF);
        Dish createdDish = dishService.createDish(dish);

        Recipe recipe = new Recipe();
        recipe.setDishId(createdDish.getId());
        recipe.setName(name);
        recipe.setStatus(status);
        recipe.setBaseServings(baseServings);

        RecipeStep step = new RecipeStep();
        step.setTitle("烹饪");
        step.setContent("切块下锅");

        RecipeIngredient ingredient = new RecipeIngredient();
        ingredient.setIngredientName("五花肉_" + suffix);
        ingredient.setAmount(new BigDecimal("300"));
        ingredient.setUnit("g");
        return recipeService.createRecipe(recipe, List.of(step), List.of(ingredient));
    }

    private String addItemBody(String date, String mealType, String recipeId, String remark) {
        String remarkPart = remark == null ? "" : ",\"remark\":\"" + remark + "\"";
        return "{\"menuDate\":\"" + date + "\",\"mealType\":\"" + mealType
                + "\",\"recipeId\":\"" + recipeId + "\"" + remarkPart + "}";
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
