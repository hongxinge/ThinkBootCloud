package com.thinkboot.feign.config;

import feign.Logger;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * FeignConfig 纯单元测试：不启动 Spring 容器，直接 new 配置类调用其 @Bean 方法。
 * 重点覆盖 feignLoggerLevel() 与 feignRequestInterceptor() 的头透传分支。
 */
class FeignConfigTest {

    private final FeignConfig config = new FeignConfig();

    @AfterEach
    void cleanUp() {
        // RequestContextHolder 基于 ThreadLocal，每个用例结束后必须清理，避免用例之间互相串扰
        RequestContextHolder.resetRequestAttributes();
    }

    /**
     * 按头名大小写不敏感地取出所有值。
     * 规避 feign 对 RequestTemplate 中 header key 大小写处理的差异，保证断言稳健。
     */
    private static List<String> headerValues(RequestTemplate template, String name) {
        return template.headers().entrySet().stream()
                .filter(entry -> entry.getKey().equalsIgnoreCase(name))
                .map(Map.Entry::getValue)
                .flatMap(Collection::stream)
                .collect(Collectors.toList());
    }

    /** 构造带指定请求头的 ServletRequestAttributes 并绑定到当前线程 */
    private static void bindRequest(String userId, String traceId) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (userId != null) {
            request.addHeader("X-User-Id", userId);
        }
        if (traceId != null) {
            request.addHeader("X-Trace-Id", traceId);
        }
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @Test
    @DisplayName("feignLoggerLevel() 返回 BASIC 级别")
    void feignLoggerLevelReturnsBasic() {
        assertThat(config.feignLoggerLevel()).isEqualTo(Logger.Level.BASIC);
    }

    @Test
    @DisplayName("无 RequestContextAttributes 时整个 if 分支被跳过，不透传任何头")
    void interceptorWithoutRequestAttributesDoesNotPropagateAnyHeader() {
        RequestInterceptor interceptor = config.feignRequestInterceptor();
        RequestTemplate template = new RequestTemplate();

        interceptor.apply(template);

        // attributes == null，连 X-Internal-Call 也不会添加
        assertThat(template.headers()).isEmpty();
    }

    @Test
    @DisplayName("存在 attributes 且带 X-User-Id / X-Trace-Id 时三个头全部透传")
    void interceptorWithAttributesPropagatesAllHeaders() {
        bindRequest("u-1001", "trace-abc");
        RequestInterceptor interceptor = config.feignRequestInterceptor();
        RequestTemplate template = new RequestTemplate();

        interceptor.apply(template);

        assertThat(headerValues(template, "X-Internal-Call")).containsExactly("true");
        assertThat(headerValues(template, "X-User-Id")).containsExactly("u-1001");
        assertThat(headerValues(template, "X-Trace-Id")).containsExactly("trace-abc");
    }

    @Test
    @DisplayName("存在 attributes 但无用户/链路头时仅添加内部调用标记")
    void interceptorWithAttributesButNoHeadersOnlyAddsInternalCall() {
        bindRequest(null, null);
        RequestInterceptor interceptor = config.feignRequestInterceptor();
        RequestTemplate template = new RequestTemplate();

        interceptor.apply(template);

        assertThat(headerValues(template, "X-Internal-Call")).containsExactly("true");
        assertThat(headerValues(template, "X-User-Id")).isEmpty();
        assertThat(headerValues(template, "X-Trace-Id")).isEmpty();
    }

    @Test
    @DisplayName("空字符串头不透传（源码以 !isEmpty() 过滤）")
    void interceptorIgnoresEmptyHeaderValues() {
        bindRequest("", "");
        RequestInterceptor interceptor = config.feignRequestInterceptor();
        RequestTemplate template = new RequestTemplate();

        interceptor.apply(template);

        assertThat(headerValues(template, "X-Internal-Call")).containsExactly("true");
        assertThat(headerValues(template, "X-User-Id")).isEmpty();
        assertThat(headerValues(template, "X-Trace-Id")).isEmpty();
    }

    @Test
    @DisplayName("只带 X-User-Id 时仅透传该头，缺失的 X-Trace-Id 不透传")
    void interceptorPropagatesOnlyPresentHeaders() {
        bindRequest("u-2002", null);
        RequestInterceptor interceptor = config.feignRequestInterceptor();
        RequestTemplate template = new RequestTemplate();

        interceptor.apply(template);

        assertThat(headerValues(template, "X-Internal-Call")).containsExactly("true");
        assertThat(headerValues(template, "X-User-Id")).containsExactly("u-2002");
        assertThat(headerValues(template, "X-Trace-Id")).isEmpty();
    }
}
