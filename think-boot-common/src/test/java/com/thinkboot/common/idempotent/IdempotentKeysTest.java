package com.thinkboot.common.idempotent;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("幂等 Token 键生成契约测试")
class IdempotentKeysTest {

    @Test
    @DisplayName("生成端与校验端对同一 Token 必须得到同一个键")
    void generatorAndInterceptorProduceSameKey() {
        assertEquals("idempotent:token-1", IdempotentKeys.build("", "token-1"));
        assertEquals(IdempotentKeys.build("", "token-1"), IdempotentKeys.build(null, "token-1"));
        assertEquals("idempotent:order:token-1", IdempotentKeys.build("order", "token-1"));
    }

    @Test
    @DisplayName("业务键为空时退化为无命名空间")
    void blankBusinessKeyFallsBackToNoNamespace() {
        assertEquals("idempotent:token-1", IdempotentKeys.build("   ", "token-1"));
    }

    @Test
    @DisplayName("空 Token 必须被拒绝，避免生成可被猜测的键")
    void blankTokenIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> IdempotentKeys.build("", null));
        assertThrows(IllegalArgumentException.class, () -> IdempotentKeys.build("", "  "));
    }
}
