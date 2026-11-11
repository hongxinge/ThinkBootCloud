package com.thinkboot.redis.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.ListOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.ValueOperations;

import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * RedisUtils 纯单元测试。
 *
 * <p>RedisUtils 通过 {@code private static RedisTemplate} 暴露静态方法，该字段由
 * {@code @PostConstruct init()} 赋值；纯 {@code new} 不会触发 init()，必须显式调用。
 * 静态字段会在用例之间共享，因此每个用例（@BeforeEach）都向其中重新注入一个
 * 全新的 mock 模板，保证用例互不污染。全程只操作 mock，不连接 Redis。</p>
 */
class RedisUtilsTest {

    private RedisTemplate<String, Object> redisTemplate;
    private ValueOperations<String, Object> valueOps;
    private ListOperations<String, Object> listOps;
    private HashOperations<String, Object, Object> hashOps;
    private SetOperations<String, Object> setOps;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        redisTemplate = mock(RedisTemplate.class);
        valueOps = mock(ValueOperations.class);
        listOps = mock(ListOperations.class);
        hashOps = mock(HashOperations.class);
        setOps = mock(SetOperations.class);

        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(redisTemplate.opsForList()).thenReturn(listOps);
        // opsForHash 为泛型方法，显式指定 HK/HV 为 Object，避免类型推断歧义
        when(redisTemplate.<Object, Object>opsForHash()).thenReturn(hashOps);
        when(redisTemplate.opsForSet()).thenReturn(setOps);

        // 每个用例重新 new + init()，重新注入静态字段
        new RedisUtils(redisTemplate).init();
    }

    @Test
    void set_带超时_委托opsForValue() {
        RedisUtils.set("k", "v", 30L, TimeUnit.SECONDS);

        verify(valueOps).set("k", "v", 30L, TimeUnit.SECONDS);
    }

    @Test
    void set_不带超时_委托opsForValue() {
        RedisUtils.set("k", "v");

        verify(valueOps).set("k", "v");
    }

    @Test
    void get_返回opsForValue的值() {
        when(valueOps.get("k")).thenReturn("v");

        assertThat(RedisUtils.get("k")).isEqualTo("v");
        verify(valueOps).get("k");
    }

    @Test
    void delete_返回模板删除结果() {
        when(redisTemplate.delete("k")).thenReturn(true);

        assertThat(RedisUtils.delete("k")).isTrue();
        verify(redisTemplate).delete("k");
    }

    @Test
    void hasKey_返回模板判断结果() {
        when(redisTemplate.hasKey("k")).thenReturn(true);

        assertThat(RedisUtils.hasKey("k")).isTrue();
        verify(redisTemplate).hasKey("k");
    }

    @Test
    void expire_返回模板设置结果() {
        when(redisTemplate.expire("k", 10L, TimeUnit.MINUTES)).thenReturn(true);

        assertThat(RedisUtils.expire("k", 10L, TimeUnit.MINUTES)).isTrue();
        verify(redisTemplate).expire("k", 10L, TimeUnit.MINUTES);
    }

    @Test
    void getExpire_固定使用秒为单位() {
        when(redisTemplate.getExpire("k", TimeUnit.SECONDS)).thenReturn(42L);

        assertThat(RedisUtils.getExpire("k")).isEqualTo(42L);
        verify(redisTemplate).getExpire("k", TimeUnit.SECONDS);
    }

    @Test
    void increment_按delta自增并返回结果() {
        when(valueOps.increment("counter", 5L)).thenReturn(6L);

        assertThat(RedisUtils.increment("counter", 5L)).isEqualTo(6L);
        verify(valueOps).increment("counter", 5L);
    }

    @Test
    void decrement_委托increment传入负delta() {
        when(valueOps.increment("counter", -3L)).thenReturn(7L);

        assertThat(RedisUtils.decrement("counter", 3L)).isEqualTo(7L);
        // 关键：decrement(key, delta) 实际调用 increment(key, -delta)
        verify(valueOps).increment("counter", -3L);
    }

    @Test
    void setCacheList_委托rightPushAll展开元素() {
        List<Object> values = Arrays.<Object>asList("a", "b");

        RedisUtils.setCacheList("listKey", values);

        // 源码为 rightPushAll(key, value.toArray())，等价于逐个元素传入
        verify(listOps).rightPushAll("listKey", "a", "b");
    }

    @Test
    void getCacheList_返回range全量结果() {
        List<Object> expected = Arrays.<Object>asList("a", "b");
        when(listOps.range("listKey", 0L, -1L)).thenReturn(expected);

        assertThat(RedisUtils.getCacheList("listKey")).isEqualTo(expected);
        verify(listOps).range("listKey", 0L, -1L);
    }

    @Test
    void setCacheMap_非null时委托putAll() {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("f1", "v1");

        RedisUtils.setCacheMap("mapKey", value);

        verify(hashOps).putAll("mapKey", value);
    }

    @Test
    void setCacheMap_传入null时不委托() {
        RedisUtils.setCacheMap("mapKey", null);

        verifyNoInteractions(hashOps);
    }

    @Test
    void getCacheMap_返回entries结果() {
        Map<Object, Object> expected = new HashMap<>();
        expected.put("f1", "v1");
        when(hashOps.entries("mapKey")).thenReturn(expected);

        assertThat(RedisUtils.getCacheMap("mapKey")).isEqualTo(expected);
        verify(hashOps).entries("mapKey");
    }

    @Test
    void setCacheSet_非null时委托add展开元素() {
        Set<Object> value = new LinkedHashSet<Object>(Arrays.asList("x", "y"));

        RedisUtils.setCacheSet("setKey", value);

        // 源码为 add(key, value.toArray())，LinkedHashSet 保证顺序为 x、y
        verify(setOps).add("setKey", "x", "y");
    }

    @Test
    void setCacheSet_传入null时不委托() {
        RedisUtils.setCacheSet("setKey", null);

        verifyNoInteractions(setOps);
    }

    @Test
    void getCacheSet_返回members结果() {
        Set<Object> expected = new LinkedHashSet<Object>(Arrays.asList("x", "y"));
        when(setOps.members("setKey")).thenReturn(expected);

        assertThat(RedisUtils.getCacheSet("setKey")).isEqualTo(expected);
        verify(setOps).members("setKey");
    }

    // 说明：RedisUtils 其余方法均为对 RedisTemplate 的直接委托，无分支逻辑；
    // 静态方法依赖的静态字段已在每个用例重新注入，无需额外清理。
}
