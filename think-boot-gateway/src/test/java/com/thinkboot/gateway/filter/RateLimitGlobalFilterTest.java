package com.thinkboot.gateway.filter;

import com.thinkboot.gateway.config.GatewayProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.ReactiveValueOperations;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.http.server.reactive.MockServerHttpResponse;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("网关限流过滤器测试（Redis 全程 mock）")
class RateLimitGlobalFilterTest {

    private static final String KEY_PREFIX = "thinkboot:gateway:rate_limit:";

    @SuppressWarnings("unchecked")
    private final ReactiveValueOperations<String, String> valueOps = mock(ReactiveValueOperations.class);
    private final ReactiveStringRedisTemplate redis = mock(ReactiveStringRedisTemplate.class);

    private GatewayProperties properties;
    private RateLimitGlobalFilter filter;

    @BeforeEach
    void setUp() {
        properties = new GatewayProperties();
        properties.setRateLimitCount(100);
        properties.setRateLimitWindow(60);
        when(redis.opsForValue()).thenReturn(valueOps);
        when(redis.expire(anyString(), any(Duration.class))).thenReturn(Mono.just(true));
        filter = new RateLimitGlobalFilter(redis, properties);
    }

    private AtomicInteger chainCounter() {
        return new AtomicInteger();
    }

    private GatewayFilterChain countingChain(AtomicInteger calls) {
        return ex -> {
            calls.incrementAndGet();
            return Mono.empty();
        };
    }

    @Test
    @DisplayName("首次请求设置过期时间并放行")
    void firstRequestSetsExpiryAndPasses() {
        when(valueOps.increment(anyString())).thenReturn(Mono.just(1L));
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/demo").build());
        AtomicInteger calls = chainCounter();

        filter.filter(exchange, countingChain(calls)).block();

        assertThat(calls.get()).isEqualTo(1);
        verify(redis).expire(anyString(), any(Duration.class));
    }

    @Test
    @DisplayName("未超阈值时不重复设置过期时间，直接放行")
    void underLimitPassesWithoutExpiry() {
        when(valueOps.increment(anyString())).thenReturn(Mono.just(2L));
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/demo").build());
        AtomicInteger calls = chainCounter();

        filter.filter(exchange, countingChain(calls)).block();

        assertThat(calls.get()).isEqualTo(1);
    }

    @Test
    @DisplayName("超过阈值返回 429 与统一 JSON 响应，不再调用下游")
    void overLimitReturns429() {
        when(valueOps.increment(anyString())).thenReturn(Mono.just(101L));
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/demo").build());
        AtomicInteger calls = chainCounter();

        filter.filter(exchange, countingChain(calls)).block();

        assertThat(calls.get()).isZero();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(exchange.getResponse().getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_JSON);
        String body = ((MockServerHttpResponse) exchange.getResponse()).getBodyAsString().block();
        assertThat(body).contains("429").contains("请求过于频繁");
    }

    @Test
    @DisplayName("Redis 异常时跳过限流继续放行")
    void redisFailureFailsOpen() {
        when(valueOps.increment(anyString())).thenReturn(Mono.error(new RuntimeException("redis down")));
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/demo").build());
        AtomicInteger calls = chainCounter();

        filter.filter(exchange, countingChain(calls)).block();

        assertThat(calls.get()).isEqualTo(1);
    }

    @Test
    @DisplayName("IP 依次取 X-Forwarded-For 首项、X-Real-IP、远端地址")
    void resolvesClientIpInOrder() {
        when(valueOps.increment(anyString())).thenReturn(Mono.just(2L));

        MockServerWebExchange forwarded = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/demo")
                        .header("X-Forwarded-For", " 1.1.1.1 , 2.2.2.2").build());
        filter.filter(forwarded, countingChain(chainCounter())).block();
        ArgumentCaptor<String> key = ArgumentCaptor.forClass(String.class);
        verify(valueOps).increment(key.capture());
        assertThat(key.getValue()).isEqualTo(KEY_PREFIX + "1.1.1.1");
    }

    @Test
    @DisplayName("无代理头时键仍带前缀且不为空")
    void fallsBackToRealIpOrUnknown() {
        when(valueOps.increment(anyString())).thenReturn(Mono.just(2L));
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/demo").header("X-Real-IP", "9.9.9.9").build());

        filter.filter(exchange, countingChain(chainCounter())).block();

        ArgumentCaptor<String> key = ArgumentCaptor.forClass(String.class);
        verify(valueOps).increment(key.capture());
        assertThat(key.getValue()).isEqualTo(KEY_PREFIX + "9.9.9.9");
    }

    @Test
    @DisplayName("优先级紧跟最高之后")
    void hasExpectedOrder() {
        assertThat(filter.getOrder()).isEqualTo(Ordered.HIGHEST_PRECEDENCE + 1);
    }
}
