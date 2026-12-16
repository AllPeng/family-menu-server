package com.familymenu.web.config;

import com.familymenu.common.constant.ApiConstants;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Spring MVC 基础配置。
 * <p>
 * 为业务 Controller 统一增加 {@code /api/v1} 接口前缀；
 * 限定包名以避免给 SpringDoc 等框架自带的 Controller 加上前缀。
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    /**
     * 业务 Controller 所在的基础包
     */
    private static final String WEB_BASE_PACKAGE = "com.familymenu.web.controller";

    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurer.addPathPrefix(
                ApiConstants.API_PREFIX,
                controllerType -> controllerType.isAnnotationPresent(RestController.class)
                        && controllerType.getPackageName().startsWith(WEB_BASE_PACKAGE));
    }
}
