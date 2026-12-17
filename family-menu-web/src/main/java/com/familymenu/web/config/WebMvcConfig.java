package com.familymenu.web.config;

import com.familymenu.common.constant.ApiConstants;
import com.familymenu.web.security.AdminAuthInterceptor;
import com.familymenu.web.security.JwtAuthInterceptor;
import com.familymenu.web.security.UserAuthInterceptor;
import com.familymenu.web.storage.StorageProperties;
import java.nio.file.Paths;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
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

    private final JwtAuthInterceptor jwtAuthInterceptor;

    private final AdminAuthInterceptor adminAuthInterceptor;

    private final UserAuthInterceptor userAuthInterceptor;

    private final StorageProperties storageProperties;

    public WebMvcConfig(JwtAuthInterceptor jwtAuthInterceptor, AdminAuthInterceptor adminAuthInterceptor,
                        UserAuthInterceptor userAuthInterceptor, StorageProperties storageProperties) {
        this.jwtAuthInterceptor = jwtAuthInterceptor;
        this.adminAuthInterceptor = adminAuthInterceptor;
        this.userAuthInterceptor = userAuthInterceptor;
        this.storageProperties = storageProperties;
    }

    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurer.addPathPrefix(
                ApiConstants.API_PREFIX,
                controllerType -> controllerType.isAnnotationPresent(RestController.class)
                        && controllerType.getPackageName().startsWith(WEB_BASE_PACKAGE));
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 上传目录映射为静态资源，供头像等图片直接访问（不经过 /api/v1 鉴权）
        String location = Paths.get(storageProperties.getUploadDir())
                .toAbsolutePath()
                .normalize()
                .toUri()
                .toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        registry.addResourceHandler("/uploads/**").addResourceLocations(location);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtAuthInterceptor)
                .addPathPatterns(ApiConstants.API_PREFIX + "/**")
                .excludePathPatterns(
                        ApiConstants.API_PREFIX + "/auth/login",
                        ApiConstants.API_PREFIX + "/auth/wx-login",
                        ApiConstants.API_PREFIX + "/health");
        // 后台管理接口仅允许 ADMIN 角色访问；/auth/me 与 /app/** 供小程序普通用户使用，不作 ADMIN 限制
        registry.addInterceptor(adminAuthInterceptor)
                .addPathPatterns(ApiConstants.API_PREFIX + "/**")
                .excludePathPatterns(
                        ApiConstants.API_PREFIX + "/auth/login",
                        ApiConstants.API_PREFIX + "/auth/wx-login",
                        ApiConstants.API_PREFIX + "/auth/me",
                        ApiConstants.API_PREFIX + "/app/**",
                        ApiConstants.API_PREFIX + "/health");
        // 小程序端接口与 /auth/me：仅要求登录且账号状态正常，不要求 ADMIN
        registry.addInterceptor(userAuthInterceptor)
                .addPathPatterns(
                        ApiConstants.API_PREFIX + "/app/**",
                        ApiConstants.API_PREFIX + "/auth/me");
    }
}
