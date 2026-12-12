package com.thinkboot.gateway.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.cors.reactive.CorsWebFilter;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;

@DisplayName("网关 CORS 配置测试")
class GatewayConfigTest {

    @Test
    @DisplayName("默认来源为空时创建 CORS 过滤器")
    void createsCorsFilterWithDefaults() {
        GatewayProperties properties = new GatewayProperties();

        CorsWebFilter filter = new GatewayConfig().corsWebFilter(properties);

        assertNotNull(filter);
    }

    @Test
    @DisplayName("自定义来源列表时创建独立实例")
    void createsCorsFilterWithCustomOrigins() {
        GatewayProperties properties = new GatewayProperties();
        properties.setCorsAllowedOrigins(List.of("http://a.com", "http://b.com"));
        GatewayConfig config = new GatewayConfig();

        CorsWebFilter first = config.corsWebFilter(properties);
        CorsWebFilter second = config.corsWebFilter(properties);

        assertNotNull(first);
        assertNotSame(first, second);
    }
}
