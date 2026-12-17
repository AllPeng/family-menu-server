package com.familymenu.app;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.familymenu.business.dish.entity.Dish;
import com.familymenu.business.dish.service.DishService;
import com.familymenu.business.recipe.entity.Recipe;
import com.familymenu.business.recipe.entity.RecipeIngredient;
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
 * 小程序采购清单接口测试：查询、生成、勾选购买状态与权限。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MiniAppShoppingApiTest {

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
    void dayShoppingListGenerateAndTogglePurchaseFlow() throws Exception {
        String suffix = Long.toString(System.nanoTime());
        String wifeToken = wxLogin("code-sw", "wx_shop_wife_" + suffix, "媳妇");
        String husbandToken = wxLogin("code-sh", "wx_shop_husband_" + suffix, " 老公");
        String outsiderToken = wxLogin("code-so", "wx_shop_outsider_" + suffix, "非成员");

        // 媳妇创建家庭，老公通过邀请码加入
        MvcResult familyResult = mockMvc.perform(post("/api/v1/app/families")
                        .header("Authorization", "Bearer " + wifeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"familyName\":\"采购测试家庭\"}"))
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        String familyId = readData(familyResult).path("id").asText();
        String inviteCode = readData(familyResult).path("inviteCode").asText();
        mockMvc.perform(post("/api/v1/app/families/join")
                        .header("Authorization", "Bearer " + husbandToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"inviteCode\":\"" + inviteCode + "\"}"))
                .andExpect(jsonPath("$.code").value(200));

        // 准备菜谱：标准 2 人份，五花肉 300g
        Recipe recipe = createRecipe("红烧肉菜品_" + suffix, "红烧肉_" + suffix);
        String date = LocalDate.now().toString();
        String tomorrow = LocalDate.now().plusDays(1).toString();

        // 媳妇点菜 4 人份
        mockMvc.perform(post("/api/v1/app/families/" + familyId + "/menus/items")
                        .header("Authorization", "Bearer " + wifeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menuDate\":\"" + date + "\",\"mealType\":\"LUNCH\",\"recipeId\":\""
                                + recipe.getId() + "\",\"servings\":4}"))
                .andExpect(jsonPath("$.code").value(200));

        // 未生成清单时返回空数据
        mockMvc.perform(get("/api/v1/app/families/" + familyId + "/shopping-lists/day")
                        .param("date", date)
                        .header("Authorization", "Bearer " + wifeToken))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isEmpty());

        // 非成员、未登录不能访问
        mockMvc.perform(get("/api/v1/app/families/" + familyId + "/shopping-lists/day")
                        .param("date", date)
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(post("/api/v1/app/families/" + familyId + "/shopping-lists/generate")
                        .header("Authorization", "Bearer " + outsiderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"listDate\":\"" + date + "\"}"))
                .andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(get("/api/v1/app/families/" + familyId + "/shopping-lists/day")
                        .param("date", date))
                .andExpect(jsonPath("$.code").value(401));

        // 当天没有菜单不能生成
        mockMvc.perform(post("/api/v1/app/families/" + familyId + "/shopping-lists/generate")
                        .header("Authorization", "Bearer " + wifeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"listDate\":\"" + tomorrow + "\"}"))
                .andExpect(jsonPath("$.code").value(2502));

        // 老公生成清单：按 4/2 份换算五花肉 600g
        MvcResult generateResult = mockMvc.perform(
                        post("/api/v1/app/families/" + familyId + "/shopping-lists/generate")
                                .header("Authorization", "Bearer " + husbandToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"listDate\":\"" + date + "\"}"))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.listDate").value(date))
                .andExpect(jsonPath("$.data.status").value(0))
                .andExpect(jsonPath("$.data.totalCount").value(1))
                .andExpect(jsonPath("$.data.purchasedCount").value(0))
                .andExpect(jsonPath("$.data.generatedAt").isNotEmpty())
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].ingredientName").value("五花肉"))
                .andExpect(jsonPath("$.data.items[0].amount").value(600.0))
                .andExpect(jsonPath("$.data.items[0].unit").value("g"))
                .andExpect(jsonPath("$.data.items[0].isPurchased").value(0))
                .andReturn();
        JsonNode listData = readData(generateResult);
        String listId = listData.path("id").asText();
        String itemId = listData.path("items").get(0).path("id").asText();

        // 媳妇查询清单
        mockMvc.perform(get("/api/v1/app/families/" + familyId + "/shopping-lists/day")
                        .param("date", date)
                        .header("Authorization", "Bearer " + wifeToken))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.id").value(listId))
                .andExpect(jsonPath("$.data.items.length()").value(1));

        // 非成员不能勾选
        mockMvc.perform(put("/api/v1/app/families/" + familyId + "/shopping-lists/"
                        + listId + "/items/" + itemId)
                        .header("Authorization", "Bearer " + outsiderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"purchased\":true}"))
                .andExpect(jsonPath("$.code").value(403));

        // 老公勾选已购买，记录购买人与时间
        mockMvc.perform(put("/api/v1/app/families/" + familyId + "/shopping-lists/"
                        + listId + "/items/" + itemId)
                        .header("Authorization", "Bearer " + husbandToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"purchased\":true}"))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.isPurchased").value(1))
                .andExpect(jsonPath("$.data.purchasedBy").isNotEmpty())
                .andExpect(jsonPath("$.data.purchasedByName").value("老公"))
                .andExpect(jsonPath("$.data.purchasedAt").isNotEmpty());

        // 清单仅一项食材，勾选后全部采购完成
        mockMvc.perform(get("/api/v1/app/families/" + familyId + "/shopping-lists/day")
                        .param("date", date)
                        .header("Authorization", "Bearer " + wifeToken))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(2))
                .andExpect(jsonPath("$.data.purchasedCount").value(1))
                .andExpect(jsonPath("$.data.items[0].purchasedByName").value("老公"));

        // 取消勾选后清空购买信息，清单恢复待采购
        mockMvc.perform(put("/api/v1/app/families/" + familyId + "/shopping-lists/"
                        + listId + "/items/" + itemId)
                        .header("Authorization", "Bearer " + husbandToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"purchased\":false}"))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.isPurchased").value(0))
                .andExpect(jsonPath("$.data.purchasedBy").isEmpty())
                .andExpect(jsonPath("$.data.purchasedByName").isEmpty())
                .andExpect(jsonPath("$.data.purchasedAt").isEmpty());
        mockMvc.perform(get("/api/v1/app/families/" + familyId + "/shopping-lists/day")
                        .param("date", date)
                        .header("Authorization", "Bearer " + wifeToken))
                .andExpect(jsonPath("$.data.status").value(0))
                .andExpect(jsonPath("$.data.purchasedCount").value(0));

        // 不存在的清单或明细
        mockMvc.perform(put("/api/v1/app/families/" + familyId + "/shopping-lists/999999/items/"
                        + itemId)
                        .header("Authorization", "Bearer " + husbandToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"purchased\":true}"))
                .andExpect(jsonPath("$.code").value(2501));
        mockMvc.perform(put("/api/v1/app/families/" + familyId + "/shopping-lists/"
                        + listId + "/items/999999")
                        .header("Authorization", "Bearer " + husbandToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"purchased\":true}"))
                .andExpect(jsonPath("$.code").value(2504));
    }

    private Recipe createRecipe(String dishName, String name) {
        Dish dish = new Dish();
        dish.setName(dishName);
        dish.setCategory("家常热菜");
        dish.setStatus(Dish.STATUS_ON_SHELF);
        Dish createdDish = dishService.createDish(dish);

        RecipeIngredient ingredient = new RecipeIngredient();
        ingredient.setIngredientName("五花肉");
        ingredient.setIngredientKey("五花肉");
        ingredient.setAmount(new BigDecimal("300"));
        ingredient.setUnit("g");

        Recipe recipe = new Recipe();
        recipe.setDishId(createdDish.getId());
        recipe.setName(name);
        recipe.setStatus(Recipe.STATUS_PUBLISHED);
        recipe.setBaseServings(2);
        return recipeService.createRecipe(recipe, List.of(), List.of(ingredient));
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
