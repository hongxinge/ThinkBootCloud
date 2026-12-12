package com.thinkboot.gateway.filter;

import com.thinkboot.gateway.config.GatewayProperties;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpResponse;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("网关认证过滤器分支测试")
class AuthGlobalFilterBranchTest {

    private static final String SECRET = "dGhpbmstYm9vdC1jbG91ZC1qd3Qtc2VjcmV0LWtleS1tdXN0LWJlLWF0LWxlYXN0LTI1Ni1iaXRz";

    private ReactiveStringRedisTemplate redis;
    private GatewayProperties properties;

    @BeforeEach
    void setUp() {
        properties = new GatewayProperties();
        properties.setJwtSecret(SECRET);
        redis = mock(ReactiveStringRedisTemplate.class);
        when(redis.hasKey(anyString())).thenReturn(Mono.just(false));
    }

    private AuthGlobalFilter filter() {
        return new AuthGlobalFilter(properties, redis);
    }

    private AtomicInteger[] chain() {
        AtomicInteger calls = new AtomicInteger();
        GatewayFilterChain c = ex -> {
            calls.incrementAndGet();
            return Mono.empty();
        };
        return new AtomicInteger[]{calls};
    }

    private MockServerWebExchange request(String path, String authorization) {
        MockServerHttpRequest.BaseBuilder<?> builder = MockServerHttpRequest.get(path);
        if (authorization != null) {
            builder.header("Authorization", authorization);
        }
        return MockServerWebExchange.from(builder.build());
    }

    @Test
    @DisplayName("Authorization 前缀错误直接 401")
    void rejectsWrongPrefix() {
        MockServerWebExchange exchange = request("/api/users", "Basic abc");
        AtomicInteger[] calls = chain();

        filter().filter(exchange, ex -> {
            calls[0].incrementAndGet();
            return Mono.empty();
        }).block();

        assertThat(calls[0].get()).isZero();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(((MockServerHttpResponse) exchange.getResponse()).getBodyAsString().block())
                .contains("Missing or invalid authorization header");
    }

    @Test
    @DisplayName("被篡改或过期的 Token 返回 401")
    void rejectsInvalidAndExpiredTokens() {
        String forged = Jwts.builder().subject("u").claim("type", "access")
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(
                        "dGhpcy1pcy1hLXNlY3VyZS1qd3Qtc2VjcmV0LWtleS10aGF0LWlzLWxvbmc=")))
                .compact();
        String expired = Jwts.builder().subject("u").claim("type", "access")
                .expiration(new Date(System.currentTimeMillis() - 1000))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET)))
                .compact();
        for (String token : new String[]{forged, expired, "not-a-jwt"}) {
            MockServerWebExchange exchange = request("/api/users", "Bearer " + token);
            filter().filter(exchange, ex -> Mono.empty()).block();
            assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
            assertThat(((MockServerHttpResponse) exchange.getResponse()).getBodyAsString().block())
                    .contains("Invalid or expired token");
        }
    }

    @Test
    @DisplayName("命中 Redis 黑名单时返回 401 且不放行")
    void rejectsBlacklistedToken() {
        when(redis.hasKey(anyString())).thenReturn(Mono.just(true));
        String token = Jwts.builder().subject("u").claim("type", "access")
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET))).compact();
        MockServerWebExchange exchange = request("/api/users", "Bearer " + token);
        AtomicInteger calls = new AtomicInteger();

        filter().filter(exchange, ex -> {
            calls.incrementAndGet();
            return Mono.empty();
        }).block();

        assertThat(calls.get()).isZero();
        assertThat(((MockServerHttpResponse) exchange.getResponse()).getBodyAsString().block())
                .contains("Token has been revoked");
    }

    @Test
    @DisplayName("白名单为空或未配置时，非白名单路径仍需认证")
    void emptySkipPathsDoNotBypassAuth() {
        properties.setSkipAuthPaths(null);
        MockServerWebExchange nullPaths = request("/api/public/info", null);
        filter().filter(nullPaths, ex -> Mono.empty()).block();
        assertThat(nullPaths.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        properties.setSkipAuthPaths(List.of());
        MockServerWebExchange emptyPaths = request("/api/public/info", null);
        filter().filter(emptyPaths, ex -> Mono.empty()).block();
        assertThat(emptyPaths.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("过滤器顺序为 -100")
    void hasExpectedOrder() {
        assertThat(filter().getOrder()).isEqualTo(-100);
    }
}
