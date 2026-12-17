package com.familymenu.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.familymenu.web.wechat.WechatMiniAppClient;
import com.familymenu.web.wechat.WechatSession;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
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
 * 小程序当前家庭接口测试：创建/加入自动切换、手动切换、家庭详情当前标记与权限校验。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MiniAppCurrentFamilyApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private WechatMiniAppClient wechatMiniAppClient;

    @Test
    void currentFamilyFlowShouldCreateJoinSwitchAndEnforceMembership() throws Exception {
        String suffix = Long.toString(System.nanoTime());
        String tokenMe = wxLogin("code-cfm", "wx_cf_me_" + suffix, "我");
        String tokenParent = wxLogin("code-cfp", "wx_cf_parent_" + suffix, "爸妈");
        String tokenOutsider = wxLogin("code-cfo", "wx_cf_outsider_" + suffix, "路人");

        // 创建家庭返回当前家庭标记
        MvcResult ownResult = mockMvc.perform(post("/api/v1/app/families")
                        .header("Authorization", "Bearer " + tokenMe)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"familyName\":\"自己的家\"}"))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.current").value(true))
                .andReturn();
        String ownFamilyId = readData(ownResult).path("id").asText();

        // 爸妈创建家庭
        MvcResult parentsResult = mockMvc.perform(post("/api/v1/app/families")
                        .header("Authorization", "Bearer " + tokenParent)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"familyName\":\"爸妈家\"}"))
                .andExpect(jsonPath("$.data.current").value(true))
                .andReturn();
        String parentsFamilyId = readData(parentsResult).path("id").asText();
        String parentsInviteCode = readData(parentsResult).path("inviteCode").asText();

        // 通过邀请码加入爸妈家后自动成为当前家庭
        mockMvc.perform(post("/api/v1/app/families/join")
                        .header("Authorization", "Bearer " + tokenMe)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"inviteCode\":\"" + parentsInviteCode + "\"}"))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.id").value(parentsFamilyId))
                .andExpect(jsonPath("$.data.myRole").value("MEMBER"))
                .andExpect(jsonPath("$.data.current").value(true));

        // 我的家庭：同时包含自己家与爸妈家，仅爸妈家为当前家庭
        JsonNode families = readData(mockMvc.perform(get("/api/v1/app/families/mine")
                        .header("Authorization", "Bearer " + tokenMe))
                .andExpect(jsonPath("$.code").value(200))
                .andReturn());
        assertThat(families).hasSize(2);
        assertThat(currentFamilyIds(families)).containsExactly(parentsFamilyId);

        // 家庭详情的当前标记
        mockMvc.perform(get("/api/v1/app/families/" + parentsFamilyId)
                        .header("Authorization", "Bearer " + tokenMe))
                .andExpect(jsonPath("$.data.current").value(true));
        mockMvc.perform(get("/api/v1/app/families/" + ownFamilyId)
                        .header("Authorization", "Bearer " + tokenMe))
                .andExpect(jsonPath("$.data.current").value(false));

        // 手动切换回自己家
        mockMvc.perform(put("/api/v1/app/families/current")
                        .header("Authorization", "Bearer " + tokenMe)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"familyId\":\"" + ownFamilyId + "\"}"))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.id").value(ownFamilyId))
                .andExpect(jsonPath("$.data.current").value(true));
        families = readData(mockMvc.perform(get("/api/v1/app/families/mine")
                        .header("Authorization", "Bearer " + tokenMe))
                .andExpect(jsonPath("$.code").value(200))
                .andReturn());
        assertThat(currentFamilyIds(families)).containsExactly(ownFamilyId);

        // 非成员不能切换，不存在的家庭返回 FAMILY_NOT_FOUND
        MvcResult outsiderResult = mockMvc.perform(post("/api/v1/app/families")
                        .header("Authorization", "Bearer " + tokenOutsider)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"familyName\":\"陌生家庭\"}"))
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        String outsiderFamilyId = readData(outsiderResult).path("id").asText();
        mockMvc.perform(put("/api/v1/app/families/current")
                        .header("Authorization", "Bearer " + tokenMe)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"familyId\":\"" + outsiderFamilyId + "\"}"))
                .andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(put("/api/v1/app/families/current")
                        .header("Authorization", "Bearer " + tokenMe)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"familyId\":\"-1\"}"))
                .andExpect(jsonPath("$.code").value(2001));

        // 参数校验与未登录
        mockMvc.perform(put("/api/v1/app/families/current")
                        .header("Authorization", "Bearer " + tokenMe)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(jsonPath("$.code").value(422));
        mockMvc.perform(put("/api/v1/app/families/current")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"familyId\":\"" + ownFamilyId + "\"}"))
                .andExpect(jsonPath("$.code").value(401));
    }

    private List<String> currentFamilyIds(JsonNode families) {
        List<String> ids = new ArrayList<>();
        families.forEach(family -> {
            if (family.path("current").asBoolean()) {
                ids.add(family.path("id").asText());
            }
        });
        return ids;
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
