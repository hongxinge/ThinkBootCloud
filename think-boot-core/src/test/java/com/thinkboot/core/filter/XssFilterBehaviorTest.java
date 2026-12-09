package com.thinkboot.core.filter;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.Ordered;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("XSS 过滤器真实行为测试")
class XssFilterBehaviorTest {

    private final XssFilter filter = new XssFilter();

    @Test
    @DisplayName("参数、参数数组与请求头均被 HTML 转义")
    void sanitizesParametersAndHeaders() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setParameter("q", "<script>alert('x')</script>");
        request.setParameter("multi", new String[]{"<b>", "plain"});
        request.setParameter("empty", "");
        request.addHeader("X-Custom", "<i>");
        MockHttpServletResponse response = new MockHttpServletResponse();

        AtomicReference<String> param = new AtomicReference<>();
        AtomicReference<String[]> values = new AtomicReference<>();
        AtomicReference<String> header = new AtomicReference<>();
        AtomicReference<String> empty = new AtomicReference<>();
        AtomicReference<String> missing = new AtomicReference<>("未调用");
        AtomicReference<String> missingHeader = new AtomicReference<>("未调用");

        filter.doFilter(request, response, (req, resp) -> {
            HttpServletRequest wrapped = (HttpServletRequest) req;
            param.set(wrapped.getParameter("q"));
            values.set(wrapped.getParameterValues("multi"));
            header.set(wrapped.getHeader("X-Custom"));
            empty.set(wrapped.getParameter("empty"));
            missing.set(String.valueOf(wrapped.getParameter("absent") == null
                    && wrapped.getParameterValues("absent") == null));
            missingHeader.set(String.valueOf(wrapped.getHeader("absent") == null));
        });

        assertThat(param.get()).isEqualTo("&lt;script&gt;alert(&#39;x&#39;)&lt;/script&gt;");
        assertThat(values.get()).containsExactly("&lt;b&gt;", "plain");
        assertThat(header.get()).isEqualTo("&lt;i&gt;");
        assertThat(empty.get()).isEmpty();
        assertThat(missing.get()).isEqualTo("true");
        assertThat(missingHeader.get()).isEqualTo("true");
    }

    @Test
    @DisplayName("传递给下游的是包装后的请求，原请求未被改写")
    void passesWrappedRequestToChain() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setParameter("q", "<b>");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<HttpServletRequest> passed = new AtomicReference<>();

        filter.doFilter(request, response, (req, resp) -> passed.set((HttpServletRequest) req));

        assertThat(passed.get()).isNotSameAs(request);
        assertThat(request.getParameter("q")).isEqualTo("<b>");
        assertThat(passed.get().getParameter("q")).isEqualTo("&lt;b&gt;");
    }

    @Test
    @DisplayName("优先级紧跟 TraceId 之后")
    void hasExpectedOrder() {
        assertThat(filter.getOrder()).isEqualTo(Ordered.HIGHEST_PRECEDENCE + 2);
    }
}
