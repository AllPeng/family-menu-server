package com.familymenu.infrastructure.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 配置。
 * <p>
 * 实体 ID 生成策略（ASSIGN_ID 雪花算法）、下划线转驼峰、Mapper XML 路径通过 application.yml 配置。
 */
@Configuration
public class MybatisPlusConfig {

    /**
     * 每页最大查询条数，防止单次查询数据量过大
     */
    private static final long MAX_PAGE_LIMIT = 500L;

    /**
     * 注册 MyBatis-Plus 拦截器，当前仅包含分页插件（MySQL 方言）。
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        PaginationInnerInterceptor paginationInterceptor = new PaginationInnerInterceptor(DbType.MYSQL);
        paginationInterceptor.setMaxLimit(MAX_PAGE_LIMIT);
        interceptor.addInnerInterceptor(paginationInterceptor);
        return interceptor;
    }
}
