package com.familymenu.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.familymenu.web.wechat.WechatMiniAppClient;
import com.familymenu.web.wechat.WechatSession;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

/**
 * 小程序个人资料接口测试：头像上传、昵称与手动绑定手机号。
 */
@SpringBootTest(properties = "storage.upload-dir=target/test-uploads")
@AutoConfigureMockMvc
@Transactional
class MiniAppProfileApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private WechatMiniAppClient wechatMiniAppClient;

    @Test
    void updateProfileShouldUpdateNicknameAndBindPhone() throws Exception {
        String suffix = Long.toString(System.nanoTime());
        String token = wxLogin("code-profile-" + suffix, "wx_profile_" + suffix, null);
        String phone = uniquePhone();

        // 更新昵称并手动绑定手机号
        mockMvc.perform(put("/api/v1/app/users/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"小美\",\"phone\":\"" + phone + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.nickname").value("小美"))
                .andExpect(jsonPath("$.data.phone").value(phone))
                .andExpect(jsonPath("$.data.loginType").value("WECHAT"));

        // /auth/me 返回更新后的资料
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.nickname").value("小美"))
                .andExpect(jsonPath("$.data.phone").value(phone));

        // 手机号已被其他账号绑定
        String otherToken = wxLogin("code-other-" + suffix, "wx_profile_other_" + suffix, null);
        mockMvc.perform(put("/api/v1/app/users/profile")
                        .header("Authorization", "Bearer " + otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"其他用户\",\"phone\":\"" + phone + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001));

        // 手机号格式不正确
        mockMvc.perform(put("/api/v1/app/users/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"小美\",\"phone\":\"12345\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(422));

        // 昵称为空
        mockMvc.perform(put("/api/v1/app/users/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"  \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(422));

        // 手机号传空字符串解除绑定
        MvcResult cleared = mockMvc.perform(put("/api/v1/app/users/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"小美\",\"phone\":\"\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        assertThat(readData(cleared).path("phone").isNull()
                || readData(cleared).path("phone").isMissingNode()).isTrue();
    }

    @Test
    void uploadAvatarShouldStoreImageAndReturnAccessibleUrl() throws Exception {
        String suffix = Long.toString(System.nanoTime());
        String token = wxLogin("code-avatar-" + suffix, "wx_avatar_" + suffix, null);

        MockMultipartFile file = new MockMultipartFile(
                "file", "avatar.png", MediaType.IMAGE_PNG_VALUE, new byte[] {1, 2, 3, 4});
        MvcResult result = mockMvc.perform(multipart("/api/v1/app/users/avatar")
                        .file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.url").isNotEmpty())
                .andReturn();
        String url = readData(result).path("url").asText();
        assertThat(url).contains("/uploads/avatars/").endsWith(".png");

        String filename = url.substring(url.lastIndexOf('/') + 1);
        Path stored = Paths.get("target/test-uploads/avatars").resolve(filename);
        assertThat(Files.exists(stored)).isTrue();

        // 上传目录映射为静态资源，可直接通过 URL 访问
        mockMvc.perform(get("/uploads/avatars/" + filename))
                .andExpect(status().isOk());

        Files.deleteIfExists(stored);

        // 更新头像地址到个人资料
        mockMvc.perform(put("/api/v1/app/users/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"头像用户\",\"avatar\":\"" + url + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.avatar").value(url));
    }

    @Test
    void uploadAvatarShouldRejectInvalidFiles() throws Exception {
        String suffix = Long.toString(System.nanoTime());
        String token = wxLogin("code-badavatar-" + suffix, "wx_bad_avatar_" + suffix, null);

        // 不支持的扩展名
        MockMultipartFile textFile = new MockMultipartFile(
                "file", "note.txt", MediaType.TEXT_PLAIN_VALUE, "hello".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/v1/app/users/avatar")
                        .file(textFile)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(2602));

        // 空文件
        MockMultipartFile emptyFile = new MockMultipartFile(
                "file", "empty.png", MediaType.IMAGE_PNG_VALUE, new byte[0]);
        mockMvc.perform(multipart("/api/v1/app/users/avatar")
                        .file(emptyFile)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(2601));

        // 超过 2MB
        byte[] largeContent = new byte[2 * 1024 * 1024 + 1];
        MockMultipartFile largeFile = new MockMultipartFile(
                "file", "big.png", MediaType.IMAGE_PNG_VALUE, largeContent);
        mockMvc.perform(multipart("/api/v1/app/users/avatar")
                        .file(largeFile)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(2603));
    }

    private String uniquePhone() {
        long tail = Math.abs(System.nanoTime()) % 100_000_000L;
        return "138" + String.format("%08d", tail);
    }

    private String wxLogin(String code, String openid, String nickname) throws Exception {
        given(wechatMiniAppClient.code2Session(code)).willReturn(new WechatSession(openid, null));
        String body = nickname == null
                ? "{\"code\":\"" + code + "\"}"
                : "{\"code\":\"" + code + "\",\"nickname\":\"" + nickname + "\"}";
        MvcResult result = mockMvc.perform(post("/api/v1/auth/wx-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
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
