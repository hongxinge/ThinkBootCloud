package com.thinkboot.mybatis.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 仅注册 {@link DruidConfig}，用轻量 ApplicationContextRunner 验证
 * {@code @ConditionalOnProperty} 的条件装配，不加载数据源、不连接数据库。
 */
class DruidConfigConditionTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(DruidConfig.class);

    @Test
    void enabledByDefaultBecauseMatchIfMissingIsTrue() {
        contextRunner.run(context ->
                assertThat(context.getBeansOfType(DruidConfig.class)).hasSize(1));
    }

    @Test
    void absentWhenExplicitlyDisabled() {
        contextRunner
                .withPropertyValues("spring.datasource.druid.enabled=false")
                .run(context ->
                        assertThat(context.getBeansOfType(DruidConfig.class)).isEmpty());
    }

    @Test
    void presentWhenExplicitlyEnabled() {
        contextRunner
                .withPropertyValues("spring.datasource.druid.enabled=true")
                .run(context ->
                        assertThat(context.getBeansOfType(DruidConfig.class)).hasSize(1));
    }

    @Test
    void absentWhenValueIsNotTrue() {
        contextRunner
                .withPropertyValues("spring.datasource.druid.enabled=maybe")
                .run(context ->
                        assertThat(context.getBeansOfType(DruidConfig.class)).isEmpty());
    }
}
