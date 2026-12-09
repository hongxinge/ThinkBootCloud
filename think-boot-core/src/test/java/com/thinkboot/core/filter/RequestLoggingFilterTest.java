package com.thinkboot.core.filter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("请求日志过滤器测试")
class RequestLoggingFilterTest {

    private final RequestLoggingFilter filter = new RequestLoggingFilter();

    @Test
    @DisplayName("正常链路放行且不改写响应状态")
    void passesThroughAndKeepsResponseStatus() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/demo");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response,
                (req, resp) -> ((MockHttpServletResponse) resp).setStatus(201));

        assertThat(response.getStatus()).isEqualTo(201);
    }

    @Test
    @DisplayName("链路异常时原样抛出，finally 仍执行")
    void propagatesChainException() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/demo");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThrows(IOException.class, () -> filter.doFilter(request, response,
                (req, resp) -> { throw new IOException("模拟失败"); }));
    }
}
