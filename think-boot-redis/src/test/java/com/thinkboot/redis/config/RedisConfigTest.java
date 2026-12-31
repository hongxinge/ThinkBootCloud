package com.thinkboot.redis.config;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * RedisConfig 纯单元测试。
 *
 * <p>仅调用 redisTemplate(...) 工厂方法并断言序列化器配置，传入 mock 的
 * RedisConnectionFactory，不启动容器、不连接 Redis 实例。</p>
 */
class RedisConfigTest {

    @Test
    void redisTemplate_返回非null实例() {
        RedisTemplate<String, Object> template =
                new RedisConfig().redisTemplate(mock(RedisConnectionFactory.class));

        assertThat(template).isNotNull();
    }

    @Test
    void redisTemplate_key与hashKey使用StringRedisSerializer() {
        RedisTemplate<String, Object> template =
                new RedisConfig().redisTemplate(mock(RedisConnectionFactory.class));

        assertThat(template.getKeySerializer()).isInstanceOf(StringRedisSerializer.class);
        assertThat(template.getHashKeySerializer()).isInstanceOf(StringRedisSerializer.class);
    }

    @Test
    void redisTemplate_value与hashValue使用Jackson3JsonRedisSerializer() {
        RedisTemplate<String, Object> template =
                new RedisConfig().redisTemplate(mock(RedisConnectionFactory.class));

        assertThat(template.getValueSerializer()).isInstanceOf(GenericJacksonJsonRedisSerializer.class);
        assertThat(template.getHashValueSerializer()).isInstanceOf(GenericJacksonJsonRedisSerializer.class);
    }

    // 说明：RedisConfig 内部的 createJacksonSerializer() 为 private，仅通过
    // redisTemplate(...) 的返回值间接验证其产物类型，不单独反射调用。
}
