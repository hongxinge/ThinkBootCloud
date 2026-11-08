package com.thinkboot.redis.util;

import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * 基于 Redisson 的分布式锁工具。
 *
 * <p>本类是 Spring Bean（构造器注入 {@link RedissonClient}），不是静态工具类；
 * 所有时间参数的单位均为<b>毫秒</b>，例如等待 3 秒应传 {@code 3000}。</p>
 */
@Component
public class DistributedLock {

    private final RedissonClient redissonClient;

    public DistributedLock(RedissonClient redissonClient) {
        this.redissonClient = redissonClient;
    }

    /**
     * @param lockKey   锁名称
     * @param waitTime  获取锁的最长等待时间（毫秒）
     * @param leaseTime 锁持有时间（毫秒），到期自动释放
     */
    public boolean tryLock(String lockKey, long waitTime, long leaseTime) {
        RLock lock = redissonClient.getLock(lockKey);
        try {
            return lock.tryLock(waitTime, leaseTime, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    public void unlock(String lockKey) {
        RLock lock = redissonClient.getLock(lockKey);
        if (lock.isHeldByCurrentThread()) {
            lock.unlock();
        }
    }

    /**
     * 在锁内执行有返回值的业务逻辑，获取锁失败时抛出运行时异常。
     *
     * @param lockKey   锁名称
     * @param waitTime  获取锁的最长等待时间（毫秒）
     * @param leaseTime 锁持有时间（毫秒）
     */
    public <T> T executeWithLock(String lockKey, long waitTime, long leaseTime, Supplier<T> action) {
        RLock lock = redissonClient.getLock(lockKey);
        boolean acquired = false;
        try {
            acquired = lock.tryLock(waitTime, leaseTime, TimeUnit.MILLISECONDS);
            if (acquired) {
                return action.get();
            } else {
                throw new RuntimeException("Failed to acquire lock: " + lockKey);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Lock acquisition interrupted", e);
        } finally {
            if (acquired && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /**
     * 在锁内执行无返回值的业务逻辑，时间参数单位同为毫秒。
     */
    public void executeWithLock(String lockKey, long waitTime, long leaseTime, Runnable action) {
        executeWithLock(lockKey, waitTime, leaseTime, () -> {
            action.run();
            return null;
        });
    }
}
