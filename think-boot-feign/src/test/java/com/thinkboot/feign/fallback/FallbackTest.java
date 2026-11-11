package com.thinkboot.feign.fallback;

import com.thinkboot.common.result.R;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Fallback 相关类的纯单元测试：不启动 Spring 容器，直接调用静态方法或 new 实例。
 * 统一校验降级返回码 503、message 文案、data 为空以及 timestamp 为近期时间。
 */
class FallbackTest {

    private static final String DEFAULT_MESSAGE = "服务暂时不可用，请稍后重试";
    private static final String USER_MESSAGE = "用户服务暂时不可用";

    /** 断言降级结果 R 的公共字段 */
    private static void assertFallback(R<?> result, String expectedMessage, long windowStart) {
        assertThat(result).isNotNull();
        assertThat(result.getCode()).isEqualTo(503);
        assertThat(result.getMessage()).isEqualTo(expectedMessage);
        assertThat(result.getData()).isNull();
        assertThat(result.getTimestamp()).isGreaterThanOrEqualTo(windowStart);
        assertThat(result.getTimestamp()).isLessThanOrEqualTo(System.currentTimeMillis());
    }

    @Test
    @DisplayName("DefaultFallback 两参重载返回 503 与统一文案")
    void defaultFallbackWithCauseReturns503() {
        long before = System.currentTimeMillis();

        R<String> result = DefaultFallback.fallback("think-boot-user", new RuntimeException("连接超时"));

        assertFallback(result, DEFAULT_MESSAGE, before);
    }

    @Test
    @DisplayName("DefaultFallback 单参重载委托两参重载，返回码与文案一致")
    void defaultFallbackSingleArgDelegates() {
        long before = System.currentTimeMillis();

        R<String> result = DefaultFallback.fallback("think-boot-user");

        assertFallback(result, DEFAULT_MESSAGE, before);
    }

    @Test
    @DisplayName("DefaultFallback 传入 null cause 时因日志取 cause.getMessage() 抛出 NPE")
    void defaultFallbackWithNullCauseThrowsNpe() {
        // 源码 log.error 中直接对 cause.getMessage() 求值，null 会触发 NPE（明确断言错误路径）
        assertThatThrownBy(() -> {
            DefaultFallback.fallback("svc", (Throwable) null);
        }).isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("ExampleFeignFallback.getUserInfo 返回 503 与用户服务文案")
    void exampleFeignFallbackReturns503() {
        long before = System.currentTimeMillis();

        R<String> result = new ExampleFeignFallback().getUserInfo("u-1");

        assertFallback(result, USER_MESSAGE, before);
    }

    @Test
    @DisplayName("ExampleFeignFallbackFactory.create(Throwable) 返回的客户端降级为 503")
    void fallbackFactoryCreateReturnsFallbackClient() {
        long before = System.currentTimeMillis();

        ExampleFeignClient client = new ExampleFeignFallbackFactory()
                .create(new RuntimeException("boom"));
        assertThat(client).isNotNull();
        R<String> result = client.getUserInfo("u-1");

        assertFallback(result, USER_MESSAGE, before);
    }

    @Test
    @DisplayName("create(null) 不抛异常，但调用 getUserInfo 因 cause 为 null 抛出 NPE")
    void fallbackFactoryCreateWithNullCauseDeferredNpe() {
        // create() 仅构造匿名类、不访问 cause，故不抛异常；
        // cause.getMessage() 在 getUserInfo() 内才求值，NPE 被延迟到真正调用时（明确断言错误路径）
        ExampleFeignClient client = new ExampleFeignFallbackFactory().create(null);
        assertThat(client).isNotNull();

        assertThatThrownBy(() -> {
            client.getUserInfo("u-1");
        }).isInstanceOf(NullPointerException.class);
    }
}
