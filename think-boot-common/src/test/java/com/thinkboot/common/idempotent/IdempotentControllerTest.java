package com.thinkboot.common.idempotent;

import com.thinkboot.common.exception.BusinessException;
import com.thinkboot.common.result.R;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("幂等 Token 端点测试")
class IdempotentControllerTest {

    @SuppressWarnings("unchecked")
    private final ValueOperations<String, String> valueOps = mock(ValueOperations.class);
    private final StringRedisTemplate template = mock(StringRedisTemplate.class);

    private IdempotentController controller;

    @BeforeEach
    void setUp() {
        when(template.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class)))
                .thenReturn(true);
        controller = new IdempotentController(template, 300L);
    }

    @Test
    @DisplayName("不传 ttl 时使用配置默认值 300 秒")
    void usesDefaultTtl() {
        R<String> result = controller.generateToken("order", null);

        assertEquals(200, result.getCode());
        assertThat(result.getData()).matches("[a-f0-9]{32}");
        ArgumentCaptor<String> key = ArgumentCaptor.forClass(String.class);
        verify(valueOps).setIfAbsent(key.capture(), anyString(), anyLong(), any(TimeUnit.class));
        assertThat(key.getValue()).startsWith("idempotent:order:");
        verify(valueOps).setIfAbsent(anyString(), org.mockito.ArgumentMatchers.eq("1"),
                org.mockito.ArgumentMatchers.eq(300L), org.mockito.ArgumentMatchers.eq(TimeUnit.SECONDS));
    }

    @Test
    @DisplayName("显式 ttl 生效，边界值 1 与 3600 允许")
    void acceptsExplicitTtl() {
        R<String> result = controller.generateToken("", 60L);

        assertEquals(200, result.getCode());
        verify(valueOps).setIfAbsent(anyString(), org.mockito.ArgumentMatchers.eq("1"),
                org.mockito.ArgumentMatchers.eq(60L), org.mockito.ArgumentMatchers.eq(TimeUnit.SECONDS));

        assertEquals(200, controller.generateToken("", 1L).getCode());
        assertEquals(200, controller.generateToken("", 3600L).getCode());
    }

    @Test
    @DisplayName("ttl 越界返回业务码 400，不访问 Redis")
    void rejectsInvalidTtl() {
        for (Long ttl : new Long[]{0L, -1L, 3601L}) {
            R<String> result = controller.generateToken("order", ttl);
            assertEquals(400, result.getCode());
            assertThat(result.getMessage()).contains("1~3600");
        }
        verify(valueOps, org.mockito.Mockito.never())
                .setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class));
    }

    @Test
    @DisplayName("SETNX 失败或返回 null 时抛业务异常")
    void failsWhenSetIfAbsentUnsuccessful() {
        for (Boolean created : new Boolean[]{false, null}) {
            when(valueOps.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class)))
                    .thenReturn(created);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> controller.generateToken("order", 60L));

            assertThat(ex.getMessage()).contains("幂等 Token 生成失败");
        }
    }
}
