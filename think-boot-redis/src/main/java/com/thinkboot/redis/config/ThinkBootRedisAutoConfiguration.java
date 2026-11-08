package com.thinkboot.redis.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;

/**
 * redis 模块自动装配入口。
 *
 * <p>统一扫描 {@code com.thinkboot.redis}，保证 {@code RedisUtils}、{@code DistributedLock}
 * 等工具不依赖使用方主类包位置即可注册；扫描时排除示例类，避免把演示代码注入生产应用。</p>
 */
@AutoConfiguration
@ComponentScan(
        basePackages = "com.thinkboot.redis",
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.REGEX,
                pattern = "com\\.thinkboot\\.redis\\.example\\..*"))
public class ThinkBootRedisAutoConfiguration {
}
