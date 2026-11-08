package com.thinkboot.gateway.filter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.thinkboot.gateway.config.GatewayProperties;
import com.thinkboot.gateway.model.GatewayResponse;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.util.List;

/**
 * 网关认证过滤器。
 *
 * <p>信任边界：网关是唯一对外入口。外部请求自带的身份头一律不可信，所有路径（含免认证白名单）
 * 都会先剥离 {@code X-User-Id} 与 {@code X-Internal-Call}，Token 验签通过后由网关重新注入用户 ID。
 * 下游微服务因此只能收到网关背书的身份；相应地，<b>下游服务不得直接暴露公网</b>，
 * 所有外部流量必须经过本网关，部署拓扑见 README「认证与信任边界」。</p>
 */
@Component
public class AuthGlobalFilter implements GlobalFilter, Ordered {

    private static final String TOKEN_PREFIX = "Bearer ";
    private static final String AUTH_HEADER = "Authorization";
    private static final String USER_ID_HEADER = "X-User-Id";
    private static final String INTERNAL_CALL_HEADER = "X-Internal-Call";
    private static final String TOKEN_BLACKLIST_PREFIX = "auth:token:blacklist:";
    private static final String CLAIM_TOKEN_TYPE = "type";
    private static final String TYPE_ACCESS = "access";

    private final GatewayProperties gatewayProperties;
    private final ReactiveStringRedisTemplate redisTemplate;
    private final AntPathMatcher pathMatcher;
    private final ObjectMapper objectMapper;

    public AuthGlobalFilter(GatewayProperties gatewayProperties,
                            ReactiveStringRedisTemplate redisTemplate) {
        this.gatewayProperties = gatewayProperties;
        this.redisTemplate = redisTemplate;
        this.pathMatcher = new AntPathMatcher();
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerWebExchange sanitized = stripIdentityHeaders(exchange);
        String requestPath = sanitized.getRequest().getPath().value();

        if (isSkipAuthPath(requestPath)) {
            return chain.filter(sanitized);
        }

        String authHeader = sanitized.getRequest().getHeaders().getFirst(AUTH_HEADER);
        if (authHeader == null || !authHeader.startsWith(TOKEN_PREFIX)) {
            return unauthorizedResponse(sanitized, "Missing or invalid authorization header");
        }

        String token = authHeader.substring(TOKEN_PREFIX.length());
        if (!validateToken(token)) {
            return unauthorizedResponse(sanitized, "Invalid or expired token");
        }

        String tokenBlacklistKey = TOKEN_BLACKLIST_PREFIX + token;
        return redisTemplate.hasKey(tokenBlacklistKey)
                .flatMap(isBlacklisted -> {
                    if (Boolean.TRUE.equals(isBlacklisted)) {
                        return unauthorizedResponse(sanitized, "Token has been revoked");
                    }

                    String userId = parseToken(token).getSubject();
                    ServerWebExchange authorized = sanitized.mutate()
                            .request(sanitized.getRequest().mutate()
                                    .headers(h -> h.set(USER_ID_HEADER, userId))
                                    .build())
                            .build();
                    return chain.filter(authorized);
                });
    }

    @Override
    public int getOrder() {
        return -100;
    }

    /**
     * 剥离外部传入的身份头。白名单路径同样执行，避免免认证接口把伪造身份传递给下游。
     */
    private ServerWebExchange stripIdentityHeaders(ServerWebExchange exchange) {
        ServerHttpRequest cleanedRequest = exchange.getRequest().mutate()
                .headers(headers -> {
                    headers.remove(USER_ID_HEADER);
                    headers.remove(INTERNAL_CALL_HEADER);
                })
                .build();
        return exchange.mutate().request(cleanedRequest).build();
    }

    private boolean isSkipAuthPath(String requestPath) {
        List<String> skipPaths = gatewayProperties.getSkipAuthPaths();
        if (skipPaths == null || skipPaths.isEmpty()) {
            return false;
        }
        return skipPaths.stream().anyMatch(pattern -> pathMatcher.match(pattern, requestPath));
    }

    /**
     * 验签并校验 Token 类型，拒绝使用 refresh token 访问业务接口。
     */
    private boolean validateToken(String token) {
        try {
            Claims claims = parseToken(token);
            return TYPE_ACCESS.equals(claims.get(CLAIM_TOKEN_TYPE, String.class));
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    private Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(gatewayProperties.getJwtSecret());
        return Keys.hmacShaKeyFor(keyBytes);
    }

    private Mono<Void> unauthorizedResponse(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        GatewayResponse<Void> errorResponse = GatewayResponse.error(401, message);
        try {
            byte[] bytes = objectMapper.writeValueAsBytes(errorResponse);
            DataBuffer buffer = response.bufferFactory().wrap(bytes);
            return response.writeWith(Mono.just(buffer));
        } catch (JsonProcessingException e) {
            return response.setComplete();
        }
    }
}
