package com.thinkboot.gateway.filter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.core.Ordered;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("CORS 响应头过滤器测试")
class CorsResponseHeaderFilterTest {

    private final CorsResponseHeaderFilter filter = new CorsResponseHeaderFilter();

    @Test
    @DisplayName("链路完成后处理响应头，不改变链路结果")
    void processesHeadersAfterChain() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/demo").build());
        exchange.getResponse().getHeaders().add("Access-Control-Allow-Origin", "http://a.com");
        exchange.getResponse().getHeaders().add("Access-Control-Allow-Origin", "http://b.com");
        exchange.getResponse().getHeaders().add("Access-Control-Max-Age", "3600");
        AtomicInteger calls = new AtomicInteger();
        GatewayFilterChain chain = ex -> {
            calls.incrementAndGet();
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        assertThat(calls.get()).isEqualTo(1);
        assertThat(exchange.getResponse().getHeaders().get("Access-Control-Allow-Origin"))
                .containsExactly("http://a.com", "http://b.com");
        assertThat(exchange.getResponse().getHeaders().getFirst("Access-Control-Max-Age")).isEqualTo("3600");
    }

    @Test
    @DisplayName("没有任何 CORS 头时安全通过")
    void toleratesNoCorsHeaders() {
        ServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/demo").build());
        GatewayFilterChain chain = ex -> Mono.empty();

        filter.filter(exchange, chain).block();

        assertThat(exchange.getResponse().getHeaders().headerSet()).isEmpty();
    }

    @Test
    @DisplayName("优先级为最低，最后执行")
    void hasLowestPrecedence() {
        assertThat(filter.getOrder()).isEqualTo(Ordered.LOWEST_PRECEDENCE);
    }
}
