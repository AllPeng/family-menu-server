package com.familymenu.web.wechat;

import java.time.Duration;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 微信小程序相关配置项（application.yml 中 wechat.miniapp 前缀）。
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "wechat.miniapp")
public class WechatMiniAppProperties {

    /**
     * 小程序 AppID
     */
    private String appId;

    /**
     * 小程序 AppSecret
     */
    private String appSecret;

    /**
     * 连接超时时间
     */
    private Duration connectTimeout = Duration.ofSeconds(5);

    /**
     * 读取超时时间
     */
    private Duration readTimeout = Duration.ofSeconds(5);
}
