package com.thinkboot.sentinel.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/**
 * Sentinel 模块自动装配入口。
 *
 * <p>限流/降级参数全部使用 Spring Cloud Alibaba 原生配置（{@code spring.cloud.alibaba.sentinel.*}），
 * 包括规则数据源；框架只提供统一的 429 响应处理，不再重复定义一套不生效的属性。</p>
 */
@Configuration
@ComponentScan(basePackages = "com.thinkboot.sentinel")
public class ThinkBootSentinelAutoConfiguration {
}
