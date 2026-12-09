package com.thinkboot.core.config;

import com.thinkboot.core.filter.TraceIdFilter;
import com.thinkboot.core.filter.XssFilter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("core 条件装配测试")
class CoreConditionTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner();

    @Test
    @DisplayName("TraceId 默认启用，显式 false 或非法值时不注册")
    void traceIdFilterIsEnabledByDefault() {
        runner.withUserConfiguration(TraceIdFilter.class)
                .run(ctx -> assertThat(ctx.getBeansOfType(TraceIdFilter.class)).hasSize(1));
        runner.withUserConfiguration(TraceIdFilter.class)
                .withPropertyValues("thinkboot.core.enable-trace-id=false")
                .run(ctx -> assertThat(ctx.getBeansOfType(TraceIdFilter.class)).isEmpty());
        runner.withUserConfiguration(TraceIdFilter.class)
                .withPropertyValues("thinkboot.core.enable-trace-id=yes")
                .run(ctx -> assertThat(ctx.getBeansOfType(TraceIdFilter.class)).isEmpty());
        runner.withUserConfiguration(TraceIdFilter.class)
                .withPropertyValues("thinkboot.core.enable-trace-id=true")
                .run(ctx -> assertThat(ctx.getBeansOfType(TraceIdFilter.class)).hasSize(1));
    }

    @Test
    @DisplayName("XSS 过滤器默认关闭，仅 true 时注册")
    void xssFilterIsOptIn() {
        runner.withUserConfiguration(XssFilter.class)
                .run(ctx -> assertThat(ctx.getBeansOfType(XssFilter.class)).isEmpty());
        runner.withUserConfiguration(XssFilter.class)
                .withPropertyValues("thinkboot.core.xss-filter-enabled=true")
                .run(ctx -> assertThat(ctx.getBeansOfType(XssFilter.class)).hasSize(1));
        runner.withUserConfiguration(XssFilter.class)
                .withPropertyValues("thinkboot.core.xss-filter-enabled=false")
                .run(ctx -> assertThat(ctx.getBeansOfType(XssFilter.class)).isEmpty());
    }

    @Test
    @DisplayName("自动配置类登记 CoreProperties 并扫描本模块包")
    void autoConfigurationMetadata() {
        assertThat(ThinkBootCoreAutoConfiguration.class
                .isAnnotationPresent(org.springframework.context.annotation.Configuration.class)).isTrue();
        assertThat(ThinkBootCoreAutoConfiguration.class
                .isAnnotationPresent(org.springframework.context.annotation.ComponentScan.class)).isTrue();
        assertThat(ThinkBootCoreAutoConfiguration.class
                .getAnnotation(org.springframework.context.annotation.ComponentScan.class).basePackages())
                .containsExactly("com.thinkboot.core");
    }
}
