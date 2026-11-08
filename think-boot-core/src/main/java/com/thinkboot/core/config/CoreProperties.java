package com.thinkboot.core.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * core 模块配置属性。
 *
 * <p>说明：上传大小限制使用 Spring Boot 原生 {@code spring.servlet.multipart.*}；
 * 幂等开关由 {@code @ConditionalOnProperty(thinkboot.core.idempotent-enabled)} 读取，
 * 二者均不再在此定义冗余字段。</p>
 */
@Data
@ConfigurationProperties(prefix = "thinkboot.core")
public class CoreProperties {
    private boolean enableCors = true;
    private List<String> corsAllowedOrigins = new ArrayList<>();
    private boolean xssFilterEnabled = false;
    private boolean enableTraceId = true;
}
