package com.familymenu.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.familymenu.common.exception.BusinessException;
import com.familymenu.common.exception.ErrorCode;
import com.familymenu.web.wechat.WechatMiniAppClient;
import com.familymenu.web.wechat.WechatMiniAppProperties;
import com.familymenu.web.wechat.WechatSession;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/**
 * 微信小程序客户端单元测试：校验 code2session 请求参数拼接、响应解析与异常处理。
 */
class WechatMiniAppClientTest {

    private static final String EXPECTED_URL = "https://api.weixin.qq.com/sns/jscode2session"
            + "?appid=wx-test-appid&secret=wx-test-secret&js_code=test-code&grant_type=authorization_code";

    @Test
    void code2SessionShouldParseOpenidAndUnionid() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(EXPECTED_URL)).andRespond(withSuccess(
                "{\"openid\":\"o_test_openid\",\"session_key\":\"sk\",\"unionid\":\"u_test_unionid\"}",
                MediaType.TEXT_PLAIN));

        WechatSession session = createClient(builder, validProperties()).code2Session("test-code");

        server.verify();
        assertThat(session.getOpenid()).isEqualTo("o_test_openid");
        assertThat(session.getUnionid()).isEqualTo("u_test_unionid");
    }

    @Test
    void code2SessionShouldAllowMissingUnionid() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(EXPECTED_URL)).andRespond(withSuccess(
                "{\"openid\":\"o_test_openid\",\"session_key\":\"sk\"}",
                MediaType.APPLICATION_JSON));

        WechatSession session = createClient(builder, validProperties()).code2Session("test-code");

        server.verify();
        assertThat(session.getOpenid()).isEqualTo("o_test_openid");
        assertThat(session.getUnionid()).isNull();
    }

    @Test
    void code2SessionShouldMapWechatErrorCode() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(EXPECTED_URL)).andRespond(withSuccess(
                "{\"errcode\":40029,\"errmsg\":\"invalid code\"}",
                MediaType.APPLICATION_JSON));

        WechatMiniAppClient client = createClient(builder, validProperties());
        assertThatThrownBy(() -> client.code2Session("test-code"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("登录凭证无效")
                .extracting("code")
                .isEqualTo(ErrorCode.WECHAT_LOGIN_FAILED.getCode());
        server.verify();
    }

    @Test
    void code2SessionShouldFailWhenWechatHttpError() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(EXPECTED_URL)).andRespond(withServerError());

        WechatMiniAppClient client = createClient(builder, validProperties());
        assertThatThrownBy(() -> client.code2Session("test-code"))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.WECHAT_LOGIN_FAILED.getCode());
        server.verify();
    }

    @Test
    void code2SessionShouldFailWhenNotConfigured() {
        WechatMiniAppClient client = createClient(RestClient.builder(), new WechatMiniAppProperties());
        assertThatThrownBy(() -> client.code2Session("test-code"))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.WECHAT_NOT_CONFIGURED.getCode());
    }

    private WechatMiniAppClient createClient(RestClient.Builder builder, WechatMiniAppProperties properties) {
        return new WechatMiniAppClient(builder, properties, new ObjectMapper());
    }

    private WechatMiniAppProperties validProperties() {
        WechatMiniAppProperties properties = new WechatMiniAppProperties();
        properties.setAppId("wx-test-appid");
        properties.setAppSecret("wx-test-secret");
        return properties;
    }
}
