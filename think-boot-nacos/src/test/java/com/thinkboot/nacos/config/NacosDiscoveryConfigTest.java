package com.thinkboot.nacos.config;

import com.alibaba.cloud.nacos.NacosDiscoveryProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * NacosDiscoveryConfig 纯单元测试。
 *
 * <p>构造器依赖 NacosDiscoveryProperties，@Value 字段在纯 {@code new} 下不会被解析，
 * 因此用 ReflectionTestUtils 注入，并显式调用 @PostConstruct 的 customizeMetadata()。
 * 全程使用 mock，不启动 Spring 容器、不连接 Nacos。</p>
 */
@SuppressWarnings({"unchecked", "rawtypes"})
class NacosDiscoveryConfigTest {

    private NacosDiscoveryProperties properties;
    private NacosDiscoveryConfig config;

    @BeforeEach
    void setUp() {
        properties = mock(NacosDiscoveryProperties.class);
        config = new NacosDiscoveryConfig(properties);
        // 注入 4 个 @Value 字段（含默认值占位符的字段）
        ReflectionTestUtils.setField(config, "applicationName", "order-service");
        ReflectionTestUtils.setField(config, "version", "2.3.4");
        ReflectionTestUtils.setField(config, "description", "Order Service");
        ReflectionTestUtils.setField(config, "region", "cn-shenzhen");
    }

    @Test
    void customizeMetadata_metadata为null_新建Map并写入4项() {
        when(properties.getMetadata()).thenReturn(null);

        config.customizeMetadata();

        // 使用 raw 类型 captor，避免泛型容器与方法入参之间的泛型推断歧义
        ArgumentCaptor<Map> captor = ArgumentCaptor.forClass(Map.class);
        verify(properties).setMetadata(captor.capture());
        @SuppressWarnings("unchecked")
        Map<String, String> metadata = captor.getValue();
        assertThat(metadata)
                .containsEntry("version", "2.3.4")
                .containsEntry("description", "Order Service")
                .containsEntry("region", "cn-shenzhen")
                .containsEntry("management.context-path", "/actuator")
                .hasSize(4);
    }

    @Test
    void customizeMetadata_metadata非null_沿用原Map追加且保留自定义项() {
        Map<String, String> existing = new HashMap<>();
        existing.put("custom", "keep");
        existing.put("version", "old");
        when(properties.getMetadata()).thenReturn(existing);

        config.customizeMetadata();

        // 非 null 分支直接复用原 Map，不调用 setMetadata
        verify(properties, never()).setMetadata(any());
        assertThat(existing)
                .containsEntry("custom", "keep")
                .containsEntry("version", "2.3.4") // put 会覆盖原有同名键
                .containsEntry("description", "Order Service")
                .containsEntry("region", "cn-shenzhen")
                .containsEntry("management.context-path", "/actuator");
    }

    @Test
    void 类上的条件注解_配置值符合预期() {
        ConditionalOnProperty conditional =
                NacosDiscoveryConfig.class.getAnnotation(ConditionalOnProperty.class);

        assertThat(conditional).isNotNull();
        assertThat(conditional.value()).containsExactly("spring.cloud.nacos.discovery.enabled");
        assertThat(conditional.havingValue()).isEqualTo("true");
        assertThat(conditional.matchIfMissing()).isTrue();
    }

    // 说明：未使用 ApplicationContextRunner 验证 enabled=false 时不注册 Bean。
    // 该路径需要解析 @Value 占位符并构造 NacosDiscoveryProperties（存在框架依赖），
    // 属于集成/上下文测试范畴且为可选要求；此处改用注解元数据反射验证条件配置来源，
    // 保持纯单元测试、零容器、零网络。
}
