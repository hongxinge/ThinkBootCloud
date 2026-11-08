package com.thinkboot.common.idempotent;

/**
 * 幂等 Token 的 Redis 键生成规则。
 *
 * <p>Token 生成端（{@link IdempotentController}）与校验端（{@link IdempotentInterceptor}）
 * 必须共用此方法，避免两处拼接规则不一致导致校验恒失败。</p>
 */
public final class IdempotentKeys {

    private static final String PREFIX = "idempotent:";

    private IdempotentKeys() {
    }

    /**
     * @param businessKey 业务命名空间，与 {@code @Idempotent(key = "...")} 保持一致；为空表示不区分业务
     * @param token       客户端携带的幂等 Token
     */
    public static String build(String businessKey, String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("幂等 Token 不能为空");
        }
        String namespace = businessKey == null ? "" : businessKey.trim();
        return PREFIX + (namespace.isEmpty() ? "" : namespace + ":") + token;
    }
}
