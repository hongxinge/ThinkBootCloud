package com.thinkboot.common.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.ComponentScan;

/**
 * common 模块自动装配入口。
 *
 * <p>统一扫描 {@code com.thinkboot.common}，使全局异常处理、幂等端点与拦截器配置不依赖
 * 使用方 {@code @SpringBootApplication} 主类所在的包即可注册（开箱即用）。</p>
 */
@AutoConfiguration
@ComponentScan(basePackages = "com.thinkboot.common")
public class ThinkBootCommonAutoConfiguration {
}
