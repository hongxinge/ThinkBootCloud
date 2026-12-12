package com.thinkboot.common.idempotent;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.handler.MappedInterceptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

@DisplayName("幂等拦截器配置测试")
class IdempotentConfigTest {

    @Test
    @DisplayName("注册到 /** 且拦截器类型为 IdempotentInterceptor")
    void registersInterceptorOnAllPaths() {
        IdempotentConfig config = new IdempotentConfig(
                mock(StringRedisTemplate.class), new ObjectMapper());
        InterceptorRegistry registry = new InterceptorRegistry();

        config.addInterceptors(registry);

        @SuppressWarnings("unchecked")
        List<Object> interceptors = ReflectionTestUtils.invokeMethod(registry, "getInterceptors");
        assertNotNull(interceptors);
        assertThat(interceptors).hasSize(1);
        assertThat(interceptors.get(0)).isInstanceOf(MappedInterceptor.class);
        MappedInterceptor mapped = (MappedInterceptor) interceptors.get(0);
        assertThat(mapped.getPathPatterns()).containsExactly("/**");
        assertThat(mapped.getInterceptor()).isInstanceOf(IdempotentInterceptor.class);
    }

    @Test
    @DisplayName("默认启用，仅显式 false 时关闭")
    void declaresOptOutCondition() {
        ConditionalOnProperty condition = IdempotentConfig.class
                .getAnnotation(ConditionalOnProperty.class);

        assertNotNull(condition);
        assertThat(condition.prefix()).isEqualTo("thinkboot.core");
        assertThat(condition.name()).containsExactly("idempotent-enabled");
        assertThat(condition.havingValue()).isEqualTo("true");
        assertThat(condition.matchIfMissing()).isTrue();
    }
}
