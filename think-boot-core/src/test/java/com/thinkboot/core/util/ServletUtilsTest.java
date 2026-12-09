package com.thinkboot.core.util;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

@DisplayName("Servlet 工具类测试")
class ServletUtilsTest {

    @AfterEach
    void reset() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    @DisplayName("无请求上下文时返回 null 与 unknown")
    void returnsNullWithoutRequestContext() {
        assertNull(ServletUtils.getRequest());
        assertNull(ServletUtils.getResponse());
        assertThat(ServletUtils.getClientIp()).isEqualTo("unknown");
    }

    @Test
    @DisplayName("有上下文时返回当前请求与响应")
    void returnsCurrentRequestAndResponse() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request, response));

        assertSame(request, ServletUtils.getRequest());
        assertSame(response, ServletUtils.getResponse());
    }

    @Test
    @DisplayName("X-Forwarded-For 含多级代理时取第一个 IP")
    void takesFirstForwardedIp() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Forwarded-For", " 1.1.1.1 , 2.2.2.2, 3.3.3.3 ");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        assertThat(ServletUtils.getClientIp()).isEqualTo("1.1.1.1");
    }

    @Test
    @DisplayName("按 X-Forwarded-For→X-Real-IP→Proxy-Client-IP→WL-Proxy-Client-IP→remoteAddr 依次回退")
    void fallsBackThroughProxyHeaders() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        assertThat(ServletUtils.getClientIp()).isEqualTo("10.0.0.1");

        request.addHeader("WL-Proxy-Client-IP", "9.9.9.4");
        assertThat(ServletUtils.getClientIp()).isEqualTo("9.9.9.4");

        request.addHeader("Proxy-Client-IP", "9.9.9.3");
        assertThat(ServletUtils.getClientIp()).isEqualTo("9.9.9.3");

        request.addHeader("X-Real-IP", "9.9.9.2");
        assertThat(ServletUtils.getClientIp()).isEqualTo("9.9.9.2");

        request.addHeader("X-Forwarded-For", "9.9.9.1");
        assertThat(ServletUtils.getClientIp()).isEqualTo("9.9.9.1");
    }

    @Test
    @DisplayName("unknown 与空值头视为无效，继续回退")
    void ignoresUnknownAndEmptyHeaders() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.1");
        request.addHeader("X-Forwarded-For", "unknown");
        request.addHeader("X-Real-IP", "");
        request.addHeader("Proxy-Client-IP", "UNKNOWN");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        assertThat(ServletUtils.getClientIp()).isEqualTo("10.0.0.1");
    }
}
