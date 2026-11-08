package com.thinkboot.common.idempotent;

import cn.hutool.core.util.IdUtil;
import com.thinkboot.common.exception.BusinessException;
import com.thinkboot.common.result.R;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/idempotent")
@ConditionalOnProperty(prefix = "thinkboot.core", name = "idempotent-enabled", havingValue = "true", matchIfMissing = true)
public class IdempotentController {

    /** Token 有效期上限，防止客户端申请超长存活的 Token 占满 Redis。 */
    private static final long MAX_TTL_SECONDS = 3600L;

    private final StringRedisTemplate stringRedisTemplate;
    private final long defaultTokenTtl;

    public IdempotentController(StringRedisTemplate stringRedisTemplate,
                                @Value("${thinkboot.core.idempotent-token-ttl:300}") long defaultTokenTtl) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.defaultTokenTtl = defaultTokenTtl;
    }

    /**
     * 生成幂等 Token。
     *
     * @param key 业务命名空间，必须与目标接口 {@code @Idempotent(key = "...")} 一致
     * @param ttl Token 有效期（秒），不传则使用 {@code thinkboot.core.idempotent-token-ttl}
     */
    @GetMapping("/token")
    public R<String> generateToken(@RequestParam(name = "key", required = false, defaultValue = "") String key,
                                   @RequestParam(name = "ttl", required = false) Long ttl) {
        long ttlSeconds = ttl == null ? defaultTokenTtl : ttl;
        if (ttlSeconds <= 0 || ttlSeconds > MAX_TTL_SECONDS) {
            return R.error(400, "Token 有效期必须在 1~" + MAX_TTL_SECONDS + " 秒之间");
        }

        String token = IdUtil.fastSimpleUUID();
        Boolean created = stringRedisTemplate.opsForValue()
                .setIfAbsent(IdempotentKeys.build(key, token), "1", ttlSeconds, TimeUnit.SECONDS);
        if (!Boolean.TRUE.equals(created)) {
            throw new BusinessException("幂等 Token 生成失败，请重试");
        }
        return R.success(token);
    }
}
