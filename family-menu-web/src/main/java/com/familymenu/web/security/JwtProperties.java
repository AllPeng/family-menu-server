package com.familymenu.web.security;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * JWT 相关配置项（application.yml 中 jwt 前缀）。
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "jwt")
public class JwtProperties {

    /**
     * 签名密钥，长度不少于 32 字节
     */
    private String secret;

    /**
     * 令牌过期时间（毫秒）
     */
    private long expiration = 24 * 60 * 60 * 1000L;
}
