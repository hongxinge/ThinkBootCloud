package com.thinkboot.sentinel.config;

import com.alibaba.csp.sentinel.adapter.spring.webmvc_v6x.callback.BlockExceptionHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 用 ApplicationContextRunner 验证 SentinelConfig 的条件装配，不启动完整 Spring Boot 容器。
 * 只注册 SentinelConfig.class，避免触发 ThinkBootSentinelAutoConfiguration 的组件扫描。
 * 被测条件：@ConditionalOnProperty(prefix = "thinkboot.sentinel", name = "enabled",
 * havingValue = "true", matchIfMissing = true)
 */
class SentinelConditionTest {

    private final ApplicationContextRunner runner =
            new ApplicationContextRunner().withUserConfiguration(SentinelConfig.class);

    @Test
    @DisplayName("未配置 thinkboot.sentinel.enabled 时 matchIfMissing=true，Bean 存在")
    void missingPropertyBeanPresentByDefault() {
        runner.run(context -> assertThat(context).hasSingleBean(BlockExceptionHandler.class));
    }

    @Test
    @DisplayName("显式配置 enabled=true 时 Bean 存在")
    void enabledTrueBeanPresent() {
        runner.withPropertyValues("thinkboot.sentinel.enabled=true")
                .run(context -> assertThat(context).hasSingleBean(BlockExceptionHandler.class));
    }

    @Test
    @DisplayName("配置 enabled=false 时 Bean 不存在")
    void enabledFalseBeanAbsent() {
        runner.withPropertyValues("thinkboot.sentinel.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(BlockExceptionHandler.class));
    }

    @Test
    @DisplayName("enabled 为非 true 的其它值时 havingValue 精确匹配失败，Bean 不存在")
    void enabledNonTrueValueBeanAbsent() {
        runner.withPropertyValues("thinkboot.sentinel.enabled=yes")
                .run(context -> assertThat(context).doesNotHaveBean(BlockExceptionHandler.class));
    }
}
