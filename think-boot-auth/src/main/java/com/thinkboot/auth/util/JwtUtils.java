package com.thinkboot.auth.util;

import com.thinkboot.auth.config.JwtProperties;
import com.thinkboot.auth.model.LoginUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Component
public class JwtUtils {

    /** Token 类型声明，用于隔离 access token 与 refresh token 的用途。 */
    public static final String CLAIM_TOKEN_TYPE = "type";
    public static final String TYPE_ACCESS = "access";
    public static final String TYPE_REFRESH = "refresh";

    private final JwtProperties jwtProperties;

    public JwtUtils(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
    }

    public String generateToken(String userId, Map<String, Object> claims) {
        return buildToken(userId, claims, TYPE_ACCESS, jwtProperties.getExpiration());
    }

    public String generateRefreshToken(String userId, Map<String, Object> claims) {
        return buildToken(userId, claims, TYPE_REFRESH, jwtProperties.getRefreshExpiration());
    }

    /**
     * 复制调用方传入的 claims 后再写入类型，避免修改调用方持有的 Map。
     */
    private String buildToken(String userId, Map<String, Object> claims, String type, long ttlMillis) {
        Map<String, Object> payload = claims == null ? new HashMap<>() : new HashMap<>(claims);
        payload.put(CLAIM_TOKEN_TYPE, type);
        return Jwts.builder()
                .claims(payload)
                .subject(userId)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + ttlMillis))
                .signWith(getSigningKey())
                .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 校验 access token：验签并确认类型为 access，拒绝 refresh token 访问业务接口。
     */
    public boolean validateToken(String token) {
        return hasType(token, TYPE_ACCESS);
    }

    /**
     * 校验 refresh token：验签并确认类型为 refresh，拒绝 access token 用于刷新。
     */
    public boolean validateRefreshToken(String token) {
        return hasType(token, TYPE_REFRESH);
    }

    private boolean hasType(String token, String expectedType) {
        try {
            return expectedType.equals(parseToken(token).get(CLAIM_TOKEN_TYPE, String.class));
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public String getUserId(String token) {
        return parseToken(token).getSubject();
    }

    public boolean isTokenExpired(String token) {
        try {
            Claims claims = parseToken(token);
            return claims.getExpiration().before(new Date());
        } catch (JwtException | IllegalArgumentException e) {
            return true;
        }
    }

    private SecretKey getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(jwtProperties.getSecret());
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public long getExpiration() {
        return jwtProperties.getExpiration();
    }

    public LoginUser parseLoginUser(String token) {
        Claims claims = parseToken(token);
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(claims.getSubject());
        loginUser.setToken(token);
        loginUser.setExpireTime(claims.getExpiration().getTime() / 1000);
        loginUser.setClaims(claims);
        return loginUser;
    }
}
