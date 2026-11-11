package com.thinkboot.redis.util;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * DistributedLock 纯单元测试。
 *
 * <p>所有时间参数单位均为毫秒，验证时统一校验 {@link TimeUnit#MILLISECONDS}。
 * InterruptedException 分支会给当前线程设置中断标志，@AfterEach 统一调用
 * {@link Thread#interrupted()} 清除，避免污染后续用例。全程使用 mock，不连接 Redisson。</p>
 */
class DistributedLockTest {

    private RedissonClient redissonClient;
    private RLock lock;
    private DistributedLock distributedLock;

    @BeforeEach
    void setUp() {
        redissonClient = mock(RedissonClient.class);
        lock = mock(RLock.class);
        when(redissonClient.getLock(anyString())).thenReturn(lock);
        distributedLock = new DistributedLock(redissonClient);
    }

    @AfterEach
    void clearInterruptFlag() {
        // 清除被测中断分支遗留的线程中断标志
        Thread.interrupted();
    }

    @Test
    void tryLock_获取成功_返回true且使用毫秒单位() throws Exception {
        when(lock.tryLock(100L, 200L, TimeUnit.MILLISECONDS)).thenReturn(true);

        assertThat(distributedLock.tryLock("order:1", 100L, 200L)).isTrue();
        verify(redissonClient).getLock("order:1");
        verify(lock).tryLock(100L, 200L, TimeUnit.MILLISECONDS);
    }

    @Test
    void tryLock_获取失败_返回false() throws Exception {
        when(lock.tryLock(100L, 200L, TimeUnit.MILLISECONDS)).thenReturn(false);

        assertThat(distributedLock.tryLock("order:1", 100L, 200L)).isFalse();
        verify(lock).tryLock(100L, 200L, TimeUnit.MILLISECONDS);
    }

    @Test
    void tryLock_被中断_返回false并置中断标志() throws Exception {
        when(lock.tryLock(100L, 200L, TimeUnit.MILLISECONDS))
                .thenThrow(new InterruptedException("interrupted"));

        assertThat(distributedLock.tryLock("order:1", 100L, 200L)).isFalse();
        assertThat(Thread.currentThread().isInterrupted()).isTrue();
    }

    @Test
    void unlock_当前线程持有锁_执行解锁() {
        when(lock.isHeldByCurrentThread()).thenReturn(true);

        distributedLock.unlock("order:1");

        verify(lock).unlock();
    }

    @Test
    void unlock_当前线程未持有锁_不解锁() {
        when(lock.isHeldByCurrentThread()).thenReturn(false);

        distributedLock.unlock("order:1");

        verify(lock, never()).unlock();
    }

    @Test
    void executeWithLock_Supplier成功_返回业务结果并解锁() throws Exception {
        when(lock.tryLock(100L, 200L, TimeUnit.MILLISECONDS)).thenReturn(true);
        when(lock.isHeldByCurrentThread()).thenReturn(true);
        AtomicBoolean called = new AtomicBoolean(false);
        Supplier<String> action = () -> {
            called.set(true);
            return "ok";
        };

        assertThat(distributedLock.executeWithLock("order:1", 100L, 200L, action))
                .isEqualTo("ok");
        assertThat(called).isTrue();
        verify(lock).tryLock(100L, 200L, TimeUnit.MILLISECONDS);
        verify(lock).unlock();
    }

    @Test
    void executeWithLock_获取锁失败_抛异常且action不执行() throws Exception {
        when(lock.tryLock(100L, 200L, TimeUnit.MILLISECONDS)).thenReturn(false);
        AtomicBoolean called = new AtomicBoolean(false);
        Supplier<String> action = () -> {
            called.set(true);
            return "ok";
        };

        assertThatThrownBy(() -> distributedLock.executeWithLock("order:1", 100L, 200L, action))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to acquire lock")
                .hasMessageContaining("order:1");
        assertThat(called).isFalse();
        verify(lock, never()).unlock();
    }

    @Test
    void executeWithLock_被中断_抛运行时异常且置中断标志() throws Exception {
        when(lock.tryLock(100L, 200L, TimeUnit.MILLISECONDS))
                .thenThrow(new InterruptedException("interrupted"));
        AtomicBoolean called = new AtomicBoolean(false);
        Supplier<String> action = () -> {
            called.set(true);
            return "ok";
        };

        assertThatThrownBy(() -> distributedLock.executeWithLock("order:1", 100L, 200L, action))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Lock acquisition interrupted")
                .hasCauseInstanceOf(InterruptedException.class);
        assertThat(called).isFalse();
        assertThat(Thread.currentThread().isInterrupted()).isTrue();
        verify(lock, never()).unlock();
    }

    @Test
    void executeWithLock_action自身抛异常_仍然解锁() throws Exception {
        when(lock.tryLock(100L, 200L, TimeUnit.MILLISECONDS)).thenReturn(true);
        when(lock.isHeldByCurrentThread()).thenReturn(true);
        Supplier<String> action = () -> {
            throw new IllegalStateException("boom");
        };

        assertThatThrownBy(() -> distributedLock.executeWithLock("order:1", 100L, 200L, action))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("boom");
        // finally 中仍按持有状态解锁
        verify(lock).unlock();
    }

    @Test
    void executeWithLock_Runnable_委托执行并解锁() throws Exception {
        when(lock.tryLock(100L, 200L, TimeUnit.MILLISECONDS)).thenReturn(true);
        when(lock.isHeldByCurrentThread()).thenReturn(true);
        Runnable action = mock(Runnable.class);

        distributedLock.executeWithLock("order:1", 100L, 200L, action);

        // Runnable 被包装为 Supplier 委托执行
        verify(action).run();
        verify(lock).unlock();
    }

    // 说明：RedissonClient 与 RLock 均为 mock，未覆盖真实 Redisson 网络行为；
    // 该部分属于集成测试范畴，不在纯单元测试范围内。
}
