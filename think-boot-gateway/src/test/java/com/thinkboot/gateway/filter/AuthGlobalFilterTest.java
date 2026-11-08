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
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("网关认证过滤器测试")
class AuthGlobalFilterTest {

    private static final String SECRET = "dGhpbmstYm9vdC1jbG91ZC1qd3Qtc2VjcmV0LWtleS1tdXN0LWJlLWF0LWxlYXN0LTI1Ni1iaXRz";

    private AuthGlobalFilter filter;

    @BeforeEach
    void setUp() {
        GatewayProperties properties = new GatewayProperties();
        properties.setJwtSecret(SECRET);
        properties.setSkipAuthPaths(List.of("/api/public/**"));

        ReactiveStringRedisTemplate redisTemplate = mock(ReactiveStringRedisTemplate.class);
        when(redisTemplate.hasKey(anyString())).thenReturn(Mono.just(false));
        filter = new AuthGlobalFilter(properties, redisTemplate);
    }

    @Test
    @DisplayName("免认证路径也必须剥离外部伪造的身份头")
    void skipPathStripsUntrustedIdentityHeaders() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/public/info")
                        .header("X-User-Id", "attacker")
                        .header("X-Internal-Call", "true")
                        .build());
        AtomicReference<ServerWebExchange> passed = new AtomicReference<>();
        GatewayFilterChain chain = ex -> {
            passed.set(ex);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        assertNotNull(passed.get(), "白名单路径应继续向下游传递");
        assertNull(passed.get().getRequest().getHeaders().getFirst("X-User-Id"));
        assertNull(passed.get().getRequest().getHeaders().getFirst("X-Internal-Call"));
    }

    @Test
    @DisplayName("缺少 Authorization 返回 401，且不再向下游传递")
    void missingAuthorizationReturns401() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/users")
                        .header("X-User-Id", "attacker")
                        .build());
        AtomicReference<ServerWebExchange> passed = new AtomicReference<>();
        GatewayFilterChain chain = ex -> {
            passed.set(ex);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        assertNull(passed.get());
        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    @DisplayName("验签通过后由网关重新注入用户 ID，覆盖外部同名头")
    void validAccessTokenInjectsUserId() {
        String token = sign("user-1", "access");
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/users")
                        .header("Authorization", "Bearer " + token)
                        .header("X-User-Id", "attacker")
                        .build());
        AtomicReference<ServerWebExchange> passed = new AtomicReference<>();
        GatewayFilterChain chain = ex -> {
            passed.set(ex);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        assertNotNull(passed.get());
        assertEquals("user-1", passed.get().getRequest().getHeaders().getFirst("X-User-Id"));
    }

    @Test
    @DisplayName("refresh token 不能用于访问业务接口")
    void refreshTokenRejected() {
        String token = sign("user-1", "refresh");
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/users")
                        .header("Authorization", "Bearer " + token)
                        .build());
        AtomicReference<ServerWebExchange> passed = new AtomicReference<>();
        GatewayFilterChain chain = ex -> {
            passed.set(ex);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        assertNull(passed.get());
        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    private String sign(String userId, String type) {
        return Jwts.builder()
                .subject(userId)
                .claim("type", type)
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET)))
                .compact();
    }
}
