package com.thinkboot.nacos.util;

import com.alibaba.nacos.api.config.ConfigService;
import com.alibaba.nacos.api.exception.NacosException;
import com.alibaba.nacos.api.naming.NamingService;
import com.alibaba.nacos.api.naming.pojo.Instance;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * NacosUtils 纯单元测试。
 *
 * <p>通过 mock 的 NamingService / ConfigService 验证全部委托方法与异常包装逻辑。
 * createNamingService / createConfigService 会调用 Nacos SDK 静态工厂，
 * 可能与真实服务端建立连接，属于集成范畴，故不在本单元测试中执行，
 * 仅以注释说明无法覆盖点。</p>
 */
class NacosUtilsTest {

    private NamingService namingService;
    private ConfigService configService;

    @BeforeEach
    void setUp() {
        namingService = mock(NamingService.class);
        configService = mock(ConfigService.class);
    }

    /** 构造仅设置 IP 的实例，供列表返回值使用。 */
    private static Instance instanceWithIp(String ip) {
        Instance instance = new Instance();
        instance.setIp(ip);
        return instance;
    }

    @Test
    void registerInstance_构造Instance并委托注册() throws NacosException {
        NacosUtils.registerInstance(namingService, "order-service", "10.0.0.1", 8080);

        ArgumentCaptor<Instance> captor = ArgumentCaptor.forClass(Instance.class);
        verify(namingService).registerInstance(eq("order-service"), captor.capture());
        Instance instance = captor.getValue();
        assertThat(instance.getIp()).isEqualTo("10.0.0.1");
        assertThat(instance.getPort()).isEqualTo(8080);
        assertThat(instance.getServiceName()).isEqualTo("order-service");
        assertThat(instance.isHealthy()).isTrue();
        assertThat(instance.getWeight()).isEqualTo(1.0);
    }

    @Test
    void registerInstance_抛出NacosException_包装为RuntimeException() throws NacosException {
        doThrow(new NacosException(500, "fail"))
                .when(namingService).registerInstance(anyString(), any(Instance.class));

        assertThatThrownBy(() -> NacosUtils.registerInstance(namingService, "svc", "10.0.0.1", 8080))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to register instance")
                .hasCauseInstanceOf(NacosException.class);
    }

    @Test
    void deregisterInstance_按服务名ip端口委托() throws NacosException {
        NacosUtils.deregisterInstance(namingService, "svc", "10.0.0.1", 8080);

        verify(namingService).deregisterInstance("svc", "10.0.0.1", 8080);
    }

    @Test
    void deregisterInstance_抛出NacosException_包装为RuntimeException() throws NacosException {
        doThrow(new NacosException(500, "fail"))
                .when(namingService).deregisterInstance(anyString(), anyString(), anyInt());

        assertThatThrownBy(() -> NacosUtils.deregisterInstance(namingService, "svc", "10.0.0.1", 8080))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to deregister instance")
                .hasCauseInstanceOf(NacosException.class);
    }

    @Test
    void getHealthyInstances_返回selectInstances结果() throws NacosException {
        List<Instance> instances = Arrays.asList(
                instanceWithIp("10.0.0.1"), instanceWithIp("10.0.0.2"));
        when(namingService.selectInstances("svc", true)).thenReturn(instances);

        assertThat(NacosUtils.getHealthyInstances(namingService, "svc")).isEqualTo(instances);
        verify(namingService).selectInstances("svc", true);
    }

    @Test
    void getHealthyInstances_抛出NacosException_包装为RuntimeException() throws NacosException {
        when(namingService.selectInstances(anyString(), anyBoolean()))
                .thenThrow(new NacosException(500, "fail"));

        assertThatThrownBy(() -> NacosUtils.getHealthyInstances(namingService, "svc"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to get healthy instances")
                .hasCauseInstanceOf(NacosException.class);
    }

    @Test
    void getHealthyInstanceIps_返回实例的IP列表() throws NacosException {
        when(namingService.selectInstances("svc", true)).thenReturn(Arrays.asList(
                instanceWithIp("10.0.0.1"), instanceWithIp("10.0.0.2")));

        assertThat(NacosUtils.getHealthyInstanceIps(namingService, "svc"))
                .containsExactly("10.0.0.1", "10.0.0.2");
    }

    @Test
    void getHealthyInstanceIps_无健康实例_返回空列表() throws NacosException {
        when(namingService.selectInstances("svc", true)).thenReturn(Collections.emptyList());

        assertThat(NacosUtils.getHealthyInstanceIps(namingService, "svc")).isEmpty();
    }

    @Test
    void getHealthyInstanceIps_底层异常_包装为RuntimeException() throws NacosException {
        when(namingService.selectInstances(anyString(), anyBoolean()))
                .thenThrow(new NacosException(500, "fail"));

        // getHealthyInstanceIps 内部复用 getHealthyInstances，异常同样被包装后传播
        assertThatThrownBy(() -> NacosUtils.getHealthyInstanceIps(namingService, "svc"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to get healthy instances");
    }

    @Test
    void getConfig_使用5000毫秒超时并返回内容() throws NacosException {
        when(configService.getConfig("app.yml", "DEFAULT_GROUP", 5000L)).thenReturn("content");

        assertThat(NacosUtils.getConfig(configService, "app.yml", "DEFAULT_GROUP"))
                .isEqualTo("content");
        // 关键：读配置超时固定为 5000ms
        verify(configService).getConfig("app.yml", "DEFAULT_GROUP", 5000L);
    }

    @Test
    void getConfig_抛出NacosException_包装为RuntimeException() throws NacosException {
        when(configService.getConfig(anyString(), anyString(), anyLong()))
                .thenThrow(new NacosException(500, "fail"));

        assertThatThrownBy(() -> NacosUtils.getConfig(configService, "app.yml", "DEFAULT_GROUP"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to get config")
                .hasMessageContaining("app.yml")
                .hasCauseInstanceOf(NacosException.class);
    }

    @Test
    void publishConfig_返回发布结果() throws NacosException {
        when(configService.publishConfig("app.yml", "DEFAULT_GROUP", "k=v")).thenReturn(true);

        assertThat(NacosUtils.publishConfig(configService, "app.yml", "DEFAULT_GROUP", "k=v"))
                .isTrue();
        verify(configService).publishConfig("app.yml", "DEFAULT_GROUP", "k=v");
    }

    @Test
    void publishConfig_抛出NacosException_包装为RuntimeException() throws NacosException {
        when(configService.publishConfig(anyString(), anyString(), anyString()))
                .thenThrow(new NacosException(500, "fail"));

        assertThatThrownBy(() -> NacosUtils.publishConfig(configService, "app.yml", "DEFAULT_GROUP", "k=v"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to publish config")
                .hasCauseInstanceOf(NacosException.class);
    }

    @Test
    void removeConfig_返回删除结果() throws NacosException {
        when(configService.removeConfig("app.yml", "DEFAULT_GROUP")).thenReturn(true);

        assertThat(NacosUtils.removeConfig(configService, "app.yml", "DEFAULT_GROUP")).isTrue();
        verify(configService).removeConfig("app.yml", "DEFAULT_GROUP");
    }

    @Test
    void removeConfig_抛出NacosException_包装为RuntimeException() throws NacosException {
        when(configService.removeConfig(anyString(), anyString()))
                .thenThrow(new NacosException(500, "fail"));

        assertThatThrownBy(() -> NacosUtils.removeConfig(configService, "app.yml", "DEFAULT_GROUP"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to remove config")
                .hasCauseInstanceOf(NacosException.class);
    }

    @Test
    void isServiceHealthy_存在健康实例_返回true() throws NacosException {
        when(namingService.selectInstances("svc", true))
                .thenReturn(Collections.singletonList(instanceWithIp("10.0.0.1")));

        assertThat(NacosUtils.isServiceHealthy(namingService, "svc")).isTrue();
    }

    @Test
    void isServiceHealthy_无健康实例_返回false() throws NacosException {
        when(namingService.selectInstances("svc", true)).thenReturn(Collections.emptyList());

        assertThat(NacosUtils.isServiceHealthy(namingService, "svc")).isFalse();
    }

    @Test
    void isServiceHealthy_抛出NacosException_返回false而非抛异常() throws NacosException {
        when(namingService.selectInstances("svc", true))
                .thenThrow(new NacosException(500, "fail"));

        // 健康检查分支吞掉异常并返回 false
        assertThat(NacosUtils.isServiceHealthy(namingService, "svc")).isFalse();
    }

    // 无法覆盖点：createNamingService(String)、createNamingService(String, String)、
    // createConfigService(String) 内部直接调用 NamingFactory / ConfigFactory 静态工厂，
    // 会创建真实客户端并可能发起网络连接，不属于纯单元测试范围，故不编写用例。
}
