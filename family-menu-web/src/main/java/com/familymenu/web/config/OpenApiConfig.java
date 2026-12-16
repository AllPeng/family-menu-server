package com.familymenu.web.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * SpringDoc / OpenAPI 接口文档配置。
 * <p>
 * 文档地址：/swagger-ui.html，OpenAPI JSON：/v3/api-docs。
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI familyMenuOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("家宴 Family Menu API")
                        .description("家宴家庭菜单平台后端接口文档")
                        .version("v1")
                        .contact(new Contact().name("Family Menu")));
    }
}
