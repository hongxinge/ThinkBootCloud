package com.thinkboot.redis.config;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * RedissonConfig 纯单元测试。
 *
 * <p>三个 Bean 方法的成功路径最终都会调用 Redisson.create(config) 并可能连接 Redis，
 * 属于集成路径，绝对不在单元测试中执行。本类仅覆盖 cluster / sentinel 模式在
 * 调用 Redisson.create 之前就会抛出的参数校验分支：缺少必要配置时方法首部即抛
 * IllegalStateException，不会创建任何客户端。</p>
 *
 * <p>single 模式没有任何前置参数校验，进入方法即会构造 Config 并调用
 * Redisson.create，因此不为该模式编写任何用例。</p>
 */
class RedissonConfigTest {

    @Test
    void redissonClientCluster_缺少nodeAddresses_抛IllegalStateException() {
        RedissonConfig config = new RedissonConfig();
        // 纯 new 下 @Value 字段未注入，nodeAddresses 为 null，方法首部即抛异常
        assertThatThrownBy(() -> config.redissonClientCluster())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("node-addresses");
    }

    @Test
    void redissonClientSentinel_缺少masterName_抛IllegalStateException() {
        RedissonConfig config = new RedissonConfig();
        // masterName 为 null，方法第一行即抛异常
        assertThatThrownBy(() -> config.redissonClientSentinel())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sentinel.master");
    }

    @Test
    void redissonClientSentinel_有masterName但缺少nodeAddresses_抛IllegalStateException() {
        RedissonConfig config = new RedissonConfig();
        ReflectionTestUtils.setField(config, "masterName", "mymaster");
        // nodeAddresses 仍为 null，走到第二条参数校验分支
        assertThatThrownBy(() -> config.redissonClientSentinel())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("node-addresses");
    }

    // 无法覆盖点：single 模式成功路径，以及 cluster/sentinel 配置齐全后的成功路径，
    // 均会执行 Redisson.create(config) 连接 Redis，纯单元测试不执行。
}
