package com.familymenu.app;

import static org.assertj.core.api.Assertions.assertThat;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.autoconfigure.MybatisPlusProperties;
import com.familymenu.common.api.PageResult;
import com.familymenu.common.api.Result;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;

/**
 * 基础架构冒烟测试：验证 Spring 上下文启动、RedisTemplate 读写、MyBatis-Plus 配置与统一响应对象。
 * <p>
 * 依赖本地 dev 环境的 MySQL（localhost:3307）与 Redis（localhost:6379）。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class InfrastructureSmokeTest {

    private static final String REDIS_TEST_KEY = "family-menu:test:smoke";

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private MybatisPlusInterceptor mybatisPlusInterceptor;

    @Autowired
    private MybatisPlusProperties mybatisPlusProperties;

    @Test
    void redisTemplateShouldReadWriteJsonValue() {
        Map<String, Object> expected = new LinkedHashMap<>();
        expected.put("name", "家宴");
        expected.put("count", 1);
        try {
            redisTemplate.opsForValue().set(REDIS_TEST_KEY, expected, Duration.ofSeconds(30));
            Object actual = redisTemplate.opsForValue().get(REDIS_TEST_KEY);
            assertThat(actual).isEqualTo(expected);
        } finally {
            redisTemplate.delete(REDIS_TEST_KEY);
        }
    }

    @Test
    void mybatisPlusShouldConfigureAssignIdAndPagination() {
        assertThat(mybatisPlusProperties.getGlobalConfig().getDbConfig().getIdType())
                .isEqualTo(IdType.ASSIGN_ID);
        assertThat(mybatisPlusInterceptor.getInterceptors())
                .anySatisfy(innerInterceptor -> assertThat(innerInterceptor)
                        .isInstanceOf(PaginationInnerInterceptor.class));
    }

    @Test
    void resultShouldUseUnifiedFormat() {
        Result<String> result = Result.success("ok");
        assertThat(result.getCode()).isEqualTo(200);
        assertThat(result.getMessage()).isEqualTo("success");
        assertThat(result.getData()).isEqualTo("ok");
        assertThat(result.getTimestamp()).isPositive();

        PageResult<String> pageResult = PageResult.of(List.of("a", "b"), 5, 1, 2);
        assertThat(pageResult.getPages()).isEqualTo(3);
        assertThat(pageResult.getTotal()).isEqualTo(5);
    }
}
