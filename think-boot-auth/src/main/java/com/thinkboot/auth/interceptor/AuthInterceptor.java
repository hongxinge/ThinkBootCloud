package com.thinkboot.auth.interceptor;

import com.thinkboot.auth.annotation.IgnoreAuth;
import com.thinkboot.auth.config.JwtProperties;
import com.thinkboot.auth.context.UserContext;
import com.thinkboot.auth.model.LoginUser;
import com.thinkboot.auth.util.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.List;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private static final String USER_ID_HEADER = "X-User-Id";
    private static final String INTERNAL_CALL_HEADER = "X-Internal-Call";

    private final JwtUtils jwtUtils;
    private final JwtProperties jwtProperties;
    private final AntPathMatcher pathMatcher;

    public AuthInterceptor(JwtUtils jwtUtils, JwtProperties jwtProperties) {
        this.jwtUtils = jwtUtils;
        this.jwtProperties = jwtProperties;
        this.pathMatcher = new AntPathMatcher();
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        String requestUri = request.getRequestURI();
        if (isSkipPath(requestUri)) {
            return true;
        }

        IgnoreAuth methodAnnotation = handlerMethod.getMethodAnnotation(IgnoreAuth.class);
        IgnoreAuth classAnnotation = handlerMethod.getBeanType().getAnnotation(IgnoreAuth.class);

        if (methodAnnotation != null || classAnnotation != null) {
            return true;
        }

        String userId = request.getHeader(USER_ID_HEADER);
        String internalCall = request.getHeader(INTERNAL_CALL_HEADER);

        if (userId != null && !userId.isEmpty()) {
            LoginUser loginUser = new LoginUser();
            loginUser.setUserId(userId);
            if ("true".equalsIgnoreCase(internalCall)) {
                loginUser.setToken(null);
                loginUser.setExpireTime(0L);
            } else {
                loginUser.setToken(extractToken(request));
                loginUser.setExpireTime(jwtUtils.getExpiration() / 1000);
            }
            UserContext.setCurrentUser(loginUser);
            return true;
        }

        String token = extractToken(request);

        if (token == null || token.isEmpty()) {
            sendUnauthorizedResponse(response, "未登录或Token缺失");
            return false;
        }

        if (!jwtUtils.validateToken(token)) {
            sendUnauthorizedResponse(response, "Token无效或已过期，请重新登录");
            return false;
        }

        LoginUser loginUser = jwtUtils.parseLoginUser(token);
        UserContext.setCurrentUser(loginUser);

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        UserContext.clear();
    }

    /**
     * 从请求头中提取 Token（仅支持 Header 传递，避免 Token 泄露到访问日志/Referer）
     */
    private String extractToken(HttpServletRequest request) {
        String tokenHeader = jwtProperties.getTokenHeader();
        String tokenPrefix = jwtProperties.getTokenPrefix();

        String authHeader = request.getHeader(tokenHeader);
        if (authHeader != null && authHeader.startsWith(tokenPrefix)) {
            return authHeader.substring(tokenPrefix.length());
        }

        return null;
    }

    private boolean isSkipPath(String requestUri) {
        List<String> skipPaths = jwtProperties.getSkipPaths();
        if (skipPaths == null || skipPaths.isEmpty()) {
            return false;
        }

        return skipPaths.stream().anyMatch(pattern -> pathMatcher.match(pattern, requestUri));
    }

    private void sendUnauthorizedResponse(HttpServletResponse response, String message) throws Exception {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        // 与统一响应 R 格式保持一致（含 timestamp 字段），message 为固定文案，无注入风险
        response.getWriter().write("{\"code\":401,\"message\":\"" + message + "\",\"timestamp\":" + System.currentTimeMillis() + "}");
    }
}
