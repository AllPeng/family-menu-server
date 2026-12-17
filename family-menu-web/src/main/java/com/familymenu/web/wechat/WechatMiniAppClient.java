package com.familymenu.web.wechat;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.familymenu.common.exception.BusinessException;
import com.familymenu.common.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * 微信小程序服务端接口客户端。
 */
@Slf4j
@Component
public class WechatMiniAppClient {

    /**
     * 登录凭证换取会话信息的授权类型
     */
    private static final String GRANT_TYPE = "authorization_code";

    private static final String CODE2SESSION_PATH = "/sns/jscode2session";

    private static final String WECHAT_API_HOST = "api.weixin.qq.com";

    private final RestClient restClient;

    private final WechatMiniAppProperties properties;

    private final ObjectMapper objectMapper;

    public WechatMiniAppClient(RestClient.Builder restClientBuilder, WechatMiniAppProperties properties,
                               ObjectMapper objectMapper) {
        this.restClient = restClientBuilder.build();
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    /**
     * 使用 wx.login 获取的 code 调用微信 code2session 接口，换取 openid / unionid。
     *
     * @param code 小程序登录凭证
     * @return 微信会话身份信息
     */
    public WechatSession code2Session(String code) {
        if (!StringUtils.hasText(properties.getAppId()) || !StringUtils.hasText(properties.getAppSecret())) {
            throw new BusinessException(ErrorCode.WECHAT_NOT_CONFIGURED);
        }
        String body;
        try {
            body = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .scheme("https")
                            .host(WECHAT_API_HOST)
                            .path(CODE2SESSION_PATH)
                            .queryParam("appid", properties.getAppId())
                            .queryParam("secret", properties.getAppSecret())
                            .queryParam("js_code", code)
                            .queryParam("grant_type", GRANT_TYPE)
                            .build())
                    .retrieve()
                    .body(String.class);
        } catch (RestClientException ex) {
            // 不记录完整异常信息，避免请求 URL 中的 AppSecret 泄漏到日志
            log.warn("调用微信 code2session 接口失败: {}", ex.getClass().getSimpleName());
            throw new BusinessException(ErrorCode.WECHAT_LOGIN_FAILED, "微信接口调用失败，请稍后重试");
        }
        return parseSession(body);
    }

    private WechatSession parseSession(String body) {
        if (!StringUtils.hasText(body)) {
            throw new BusinessException(ErrorCode.WECHAT_LOGIN_FAILED, "微信接口返回为空");
        }
        JsonNode root;
        try {
            root = objectMapper.readTree(body);
        } catch (JsonProcessingException ex) {
            log.warn("解析微信 code2session 返回失败");
            throw new BusinessException(ErrorCode.WECHAT_LOGIN_FAILED, "微信接口返回格式异常");
        }
        int errcode = root.path("errcode").asInt(0);
        if (errcode != 0) {
            log.warn("微信 code2session 返回错误: errcode={}, errmsg={}",
                    errcode, root.path("errmsg").asText(""));
            throw new BusinessException(ErrorCode.WECHAT_LOGIN_FAILED, resolveErrorMessage(errcode));
        }
        String openid = root.path("openid").asText(null);
        if (!StringUtils.hasText(openid)) {
            throw new BusinessException(ErrorCode.WECHAT_LOGIN_FAILED, "微信接口未返回 openid");
        }
        String unionid = root.path("unionid").asText(null);
        return new WechatSession(openid, StringUtils.hasText(unionid) ? unionid : null);
    }

    private String resolveErrorMessage(int errcode) {
        return switch (errcode) {
            case -1 -> "微信系统繁忙，请稍后重试";
            case 40029 -> "登录凭证无效，请重新登录";
            case 45011 -> "登录过于频繁，请稍后重试";
            case 40226 -> "登录受限，请稍后重试";
            default -> ErrorCode.WECHAT_LOGIN_FAILED.getMessage() + "（" + errcode + "）";
        };
    }
}
