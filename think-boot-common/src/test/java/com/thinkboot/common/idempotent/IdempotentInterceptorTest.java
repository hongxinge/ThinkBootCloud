package com.thinkboot.common.idempotent;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.thinkboot.common.exception.BusinessException;
import com.thinkboot.common.result.R;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("幂等拦截器测试")
class IdempotentInterceptorTest {

    @SuppressWarnings("unchecked")
    private final ValueOperations<String, String> valueOps = mock(ValueOperations.class);
    private final StringRedisTemplate template = mock(StringRedisTemplate.class);

    private IdempotentInterceptor interceptor;
    private HandlerMethod annotated;
    private HandlerMethod plain;

    @BeforeEach
    void setUp() throws Exception {
        interceptor = new IdempotentInterceptor(template, new ObjectMapper());
        annotated = new HandlerMethod(new Controller(),
                Controller.class.getMethod("annotated"));
        plain = new HandlerMethod(new Controller(), Controller.class.getMethod("plain"));
        when(template.opsForValue()).thenReturn(valueOps);
    }

    @Test
    @DisplayName("非 HandlerMethod 与无注解方法直接放行")
    void passesThroughNonAnnotatedHandlers() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertTrue(interceptor.preHandle(request, response, "字符串 handler"));
        assertTrue(interceptor.preHandle(request, response, plain));
        verify(template, org.mockito.Mockito.never()).delete(anyString());
    }

    @Test
    @DisplayName("缺少 Token 返回 HTTP 400 与业务码 400")
    void rejectsMissingToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request, response, annotated));

        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(response.getContentType()).isEqualTo("application/json;charset=UTF-8");
        R<?> body = new ObjectMapper().readValue(response.getContentAsString(), R.class);
        assertThat(body.getCode()).isEqualTo(400);
        assertThat(body.getMessage()).isEqualTo("缺少幂等性 Token");
    }

    @Test
    @DisplayName("删除 Token 成功才放行，并写入重试所需属性")
    void acceptsWhenTokenDeleted() {
        when(template.delete(anyString())).thenReturn(true);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Idempotent-Token", "tok-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertTrue(interceptor.preHandle(request, response, annotated));

        verify(template).delete(IdempotentKeys.build("order", "tok-1"));
        assertThat(request.getAttribute(IdempotentInterceptor.class.getName() + ".tokenKey"))
                .isEqualTo(IdempotentKeys.build("order", "tok-1"));
        assertThat(request.getAttribute(IdempotentInterceptor.class.getName() + ".annotation"))
                .isNotNull();
    }

    @Test
    @DisplayName("删除返回 false 或 null 一律拒绝（fail-closed）")
    void rejectsWhenTokenNotDeleted() throws Exception {
        for (Boolean result : new Boolean[]{false, null}) {
            when(template.delete(anyString())).thenReturn(result);
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.addHeader("X-Idempotent-Token", "tok-1");
            MockHttpServletResponse response = new MockHttpServletResponse();

            assertFalse(interceptor.preHandle(request, response, annotated));

            assertThat(response.getStatus()).isEqualTo(400);
            assertThat(response.getContentAsString()).contains("请勿重复提交");
        }
    }

    @Test
    @DisplayName("业务异常时在 expire 窗口内归还 Token；正常完成不归还")
    void returnsTokenOnlyOnException() {
        when(template.delete(anyString())).thenReturn(true);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Idempotent-Token", "tok-1");
        interceptor.preHandle(request, new MockHttpServletResponse(), annotated);
        String key = IdempotentKeys.build("order", "tok-1");

        interceptor.afterCompletion(request, new MockHttpServletResponse(), annotated, null);
        verifyNoInteractions(valueOps);

        interceptor.afterCompletion(request, new MockHttpServletResponse(), annotated,
                new RuntimeException("业务失败"));
        verify(valueOps).set(key, "1", 60, TimeUnit.SECONDS);
    }

    @Test
    @DisplayName("没有重试属性时 afterCompletion 不操作 Redis")
    void ignoresRequestWithoutRetryAttributes() {
        interceptor.afterCompletion(new MockHttpServletRequest(),
                new MockHttpServletResponse(), annotated, new RuntimeException("失败"));

        verifyNoInteractions(valueOps);
    }

    @Test
    @DisplayName("响应写入失败包装为业务异常")
    void wrapsResponseWriteFailure() throws Exception {
        when(template.delete(anyString())).thenReturn(false);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Idempotent-Token", "tok-1");
        jakarta.servlet.http.HttpServletResponse response = mock(jakarta.servlet.http.HttpServletResponse.class);
        when(response.getWriter()).thenThrow(new IOException("连接断开"));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> interceptor.preHandle(request, response, annotated));

        assertThat(ex.getMessage()).contains("响应写入失败");
    }

    /** 用于构造真实 HandlerMethod 的目标类。 */
    public static class Controller {
        @Idempotent(key = "order")
        public void annotated() {
        }

        public void plain() {
        }
    }
}
