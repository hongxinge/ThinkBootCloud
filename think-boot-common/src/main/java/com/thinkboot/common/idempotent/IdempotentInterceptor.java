package com.thinkboot.common.idempotent;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.thinkboot.common.exception.BusinessException;
import com.thinkboot.common.result.R;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.concurrent.TimeUnit;

public class IdempotentInterceptor implements HandlerInterceptor {

    private static final String IDEMPOTENT_TOKEN_HEADER = "X-Idempotent-Token";
    private static final String ATTR_TOKEN_KEY = IdempotentInterceptor.class.getName() + ".tokenKey";
    private static final String ATTR_ANNOTATION = IdempotentInterceptor.class.getName() + ".annotation";

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    public IdempotentInterceptor(StringRedisTemplate stringRedisTemplate, ObjectMapper objectMapper) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        Idempotent idempotent = handlerMethod.getMethodAnnotation(Idempotent.class);
        if (idempotent == null) {
            return true;
        }

        String token = request.getHeader(IDEMPOTENT_TOKEN_HEADER);
        if (token == null || token.isBlank()) {
            writeResponse(response, R.error(400, "缺少幂等性 Token"));
            return false;
        }

        String key = IdempotentKeys.build(idempotent.key(), token);
        Boolean deleted = stringRedisTemplate.delete(key);
        // 只有明确删除成功才放行；Redis 返回 null / false 或抛异常时一律拒绝，避免幂等被绕过
        if (!Boolean.TRUE.equals(deleted)) {
            writeResponse(response, R.error(400, idempotent.message()));
            return false;
        }

        request.setAttribute(ATTR_TOKEN_KEY, key);
        request.setAttribute(ATTR_ANNOTATION, idempotent);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        if (ex == null) {
            return;
        }
        Object key = request.getAttribute(ATTR_TOKEN_KEY);
        Object annotation = request.getAttribute(ATTR_ANNOTATION);
        if (key instanceof String tokenKey && annotation instanceof Idempotent idempotent) {
            // 业务抛出时归还 Token，允许在 expire() 窗口内重试；正常完成（含返回业务错误码）不归还
            stringRedisTemplate.opsForValue().set(tokenKey, "1", idempotent.expire(), TimeUnit.SECONDS);
        }
    }

    private void writeResponse(HttpServletResponse response, R<?> r) {
        try {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write(objectMapper.writeValueAsString(r));
        } catch (Exception e) {
            throw new BusinessException("响应写入失败");
        }
    }
}
