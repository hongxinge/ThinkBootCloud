package com.thinkboot.common.idempotent;

import java.lang.annotation.*;

/**
 * 幂等性注解：标记接口自动进行防重复提交校验（基于 Redis + Token）。
 *
 * <p>使用方式：</p>
 * <ol>
 *   <li>调用 {@code GET /api/idempotent/token?key=<业务键>&ttl=<秒>} 获取 Token；
 *       {@code key} 必须与本注解的 {@link #key()} 一致，不使用业务键时两端都留空。</li>
 *   <li>请求头携带 {@code X-Idempotent-Token: <token>}。</li>
 *   <li>被本注解标记的接口自动校验；Token 在业务执行前原子删除，重复提交返回 HTTP 400 + 业务码 400。</li>
 * </ol>
 *
 * <p>业务方法抛出异常时，Token 会在 {@link #expire()} 指定的窗口内放回 Redis 以便重试；
 * 方法正常返回（包括以 {@code R.error(...)} 表达业务失败）则不归还 Token。</p>
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Idempotent {

    /**
     * 业务键前缀，用于隔离不同接口的 Token 空间；必须与获取 Token 时的 {@code key} 参数一致。
     */
    String key() default "";

    /**
     * 业务异常后的可重试窗口（秒）。Token 本身的有效期由获取接口的参数或
     * {@code thinkboot.core.idempotent-token-ttl} 配置决定。
     */
    long expire() default 60;

    /**
     * 重复提交时的错误提示信息。
     */
    String message() default "请勿重复提交";
}
