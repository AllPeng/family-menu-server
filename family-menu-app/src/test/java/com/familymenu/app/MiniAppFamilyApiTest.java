package com.familymenu.app;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.familymenu.web.wechat.WechatMiniAppClient;
import com.familymenu.web.wechat.WechatSession;
import java.nio.charset.StandardCharsets;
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
 * 小程序家庭接口测试：登录、创建家庭、邀请码加入、成员可见性与后台接口隔离。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MiniAppFamilyApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private WechatMiniAppClient wechatMiniAppClient;

    @Test
    void familyFlowShouldCreateJoinAndEnforceMembership() throws Exception {
        String tokenA = wxLogin("code-a", "wx_family_a_" + System.nanoTime(), "爸爸");
        String tokenB = wxLogin("code-b", "wx_family_b_" + System.nanoTime(), "妈妈");
        String tokenC = wxLogin("code-c", "wx_family_c_" + System.nanoTime(), "路人");

        // 新用户还没有家庭
        mockMvc.perform(get("/api/v1/app/families/mine").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isEmpty());

        // 创建家庭
        MvcResult createResult = mockMvc.perform(post("/api/v1/app/families")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"familyName\":\"小程序测试家庭\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.familyName").value("小程序测试家庭"))
                .andExpect(jsonPath("$.data.myRole").value("OWNER"))
                .andExpect(jsonPath("$.data.memberCount").value(1))
                .andExpect(jsonPath("$.data.inviteCode").isNotEmpty())
                .andReturn();
        JsonNode familyNode = readData(createResult);
        String familyId = familyNode.path("id").asText();
        String inviteCode = familyNode.path("inviteCode").asText();

        // 创建后出现在我的家庭列表
        mockMvc.perform(get("/api/v1/app/families/mine").header("Authorization", "Bearer " + tokenA))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(familyId))
                .andExpect(jsonPath("$.data[0].myRole").value("OWNER"));

        // 非成员看不到详情与成员列表
        mockMvc.perform(get("/api/v1/app/families/" + familyId).header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(get("/api/v1/app/families/" + familyId + "/members")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(get("/api/v1/app/families/mine").header("Authorization", "Bearer " + tokenC))
                .andExpect(jsonPath("$.data").isEmpty());

        // 无效邀请码
        mockMvc.perform(post("/api/v1/app/families/join")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"inviteCode\":\"NOTEXIST\"}"))
                .andExpect(jsonPath("$.code").value(2003));

        // B 通过邀请码加入（大小写不敏感）
        mockMvc.perform(post("/api/v1/app/families/join")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"inviteCode\":\"" + inviteCode.toLowerCase() + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.id").value(familyId))
                .andExpect(jsonPath("$.data.myRole").value("MEMBER"))
                .andExpect(jsonPath("$.data.memberCount").value(2));

        // 重复加入被拒绝
        mockMvc.perform(post("/api/v1/app/families/join")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"inviteCode\":\"" + inviteCode + "\"}"))
                .andExpect(jsonPath("$.code").value(2002));

        // B 的家庭列表与成员列表
        mockMvc.perform(get("/api/v1/app/families/mine").header("Authorization", "Bearer " + tokenB))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].myRole").value("MEMBER"));
        mockMvc.perform(get("/api/v1/app/families/" + familyId + "/members")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.length()").value(2));

        // 小程序用户仍不能访问后台家庭管理接口
        mockMvc.perform(get("/api/v1/families").header("Authorization", "Bearer " + tokenA))
                .andExpect(jsonPath("$.code").value(1006));

        // 未登录不能访问小程序家庭接口
        mockMvc.perform(get("/api/v1/app/families/mine"))
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    void sameUserShouldNotHaveDuplicateNamedFamily() throws Exception {
        String tokenA = wxLogin("dup-a", "wx_dup_a_" + System.nanoTime(), "甲");
        String tokenB = wxLogin("dup-b", "wx_dup_b_" + System.nanoTime(), "乙");

        // A 创建家庭
        MvcResult createResult = mockMvc.perform(post("/api/v1/app/families")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"familyName\":\"重名家庭\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        String inviteCode = readData(createResult).path("inviteCode").asText();

        // A 再次创建家庭被拒绝：每个用户只能创建一个家庭
        mockMvc.perform(post("/api/v1/app/families")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"familyName\":\"  重名家庭  \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(2005));

        // 不同用户可以创建同名家庭
        mockMvc.perform(post("/api/v1/app/families")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"familyName\":\"重名家庭\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        // B 已有同名家庭，通过邀请码加入 A 的同名家庭被拒绝
        mockMvc.perform(post("/api/v1/app/families/join")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"inviteCode\":\"" + inviteCode + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(2004));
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
