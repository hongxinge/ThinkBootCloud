package com.thinkboot.redis.example;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * CacheExampleService 纯单元测试。
 *
 * <p>直接 {@code new}、不经过 Spring 代理，因此 @Cacheable/@CachePut/@CacheEvict
 * 注解均不生效，测试的是类内部 mockDatabase 与 callCount 的真实逻辑，不依赖缓存中间件。</p>
 */
class CacheExampleServiceTest {

    private CacheExampleService service;

    @BeforeEach
    void setUp() {
        service = new CacheExampleService();
    }

    @Test
    void getById_已存在的id_返回对应值() {
        assertThat(service.getById("user:1")).isEqualTo("Alice");
        assertThat(service.getById("user:2")).isEqualTo("Bob");
    }

    @Test
    void getById_不存在的id_返回null() {
        assertThat(service.getById("user:999")).isNull();
    }

    @Test
    void update_覆盖已有id_返回新值且可被读取() {
        assertThat(service.update("user:1", "Alicia")).isEqualTo("Alicia");
        assertThat(service.getById("user:1")).isEqualTo("Alicia");
    }

    @Test
    void update_新增id_可被读取() {
        service.update("user:3", "Carol");
        assertThat(service.getById("user:3")).isEqualTo("Carol");
    }

    @Test
    void delete_删除后_读取为null() {
        service.delete("user:1");
        assertThat(service.getById("user:1")).isNull();
    }

    @Test
    void clearAllCache_清空全部数据() {
        service.clearAllCache();
        assertThat(service.getById("user:1")).isNull();
        assertThat(service.getById("user:2")).isNull();
    }

    @Test
    void getCallCount_每次getById递增() {
        assertThat(service.getCallCount()).isZero();

        service.getById("user:1");
        service.getById("user:2");
        service.getById("missing");

        // 无缓存代理时每次调用都会查询 mockDatabase，计数为 3
        assertThat(service.getCallCount()).isEqualTo(3L);
    }
}
