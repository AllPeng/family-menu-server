package com.familymenu.web.config;

import com.familymenu.web.wechat.WechatMiniAppProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * 外部 HTTP 客户端配置。
 */
@Configuration
public class RestClientConfig {

    /**
     * RestClient 构造器，统一设置连接与读取超时，避免外部接口无响应时长时间阻塞请求线程。
     */
    @Bean
    public RestClient.Builder restClientBuilder(WechatMiniAppProperties wechatMiniAppProperties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout((int) wechatMiniAppProperties.getConnectTimeout().toMillis());
        requestFactory.setReadTimeout((int) wechatMiniAppProperties.getReadTimeout().toMillis());
        return RestClient.builder().requestFactory(requestFactory);
    }
}
