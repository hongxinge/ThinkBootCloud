package com.thinkboot.core.filter;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("TraceId 过滤器真实行为测试")
class TraceIdFilterBehaviorTest {

    private final TraceIdFilter filter = new TraceIdFilter();

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    @DisplayName("无请求头时生成 32 位 TraceId，链内可见，链后清理 MDC")
    void generatesTraceIdAndCleansMdc() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/demo");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> inside = new AtomicReference<>();

        filter.doFilter(request, response, (req, resp) -> inside.set(MDC.get("traceId")));

        String header = response.getHeader("X-Trace-Id");
        assertThat(header).isNotBlank().matches("[a-f0-9]{32}");
        assertThat(inside.get()).isEqualTo(header);
        assertThat(MDC.get("traceId")).isNull();
    }

    @Test
    @DisplayName("已有请求头时原样透传")
    void reusesIncomingTraceId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Trace-Id", "client-trace-001");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, resp) -> { });

        assertThat(response.getHeader("X-Trace-Id")).isEqualTo("client-trace-001");
    }

    @Test
    @DisplayName("空请求头等同于没有，重新生成")
    void emptyHeaderIsRegenerated() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Trace-Id", "");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, resp) -> { });

        assertThat(response.getHeader("X-Trace-Id")).matches("[a-f0-9]{32}");
    }

    @Test
    @DisplayName("链路抛异常仍清理 MDC，且原有值不会残留")
    void cleansMdcEvenWhenChainFails() {
        MDC.put("traceId", "stale-value");
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThrows(ServletException.class, () -> filter.doFilter(request, response,
                (req, resp) -> { throw new ServletException("模拟链路失败"); }));

        assertThat(MDC.get("traceId")).isNull();
    }

    @Test
    @DisplayName("优先级为最高，保证早于其它过滤器")
    void hasHighestPrecedence() {
        assertThat(filter.getOrder()).isEqualTo(Ordered.HIGHEST_PRECEDENCE);
    }
}
