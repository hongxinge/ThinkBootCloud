package com.thinkboot.common.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.thinkboot.common.exception.GlobalExceptionHandler;
import com.thinkboot.common.idempotent.IdempotentConfig;
import com.thinkboot.common.idempotent.IdempotentController;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.data.redis.core.StringRedisTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

@DisplayName("common 模块自动装配契约测试")
class AutoConfigurationContractTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(ThinkBootCommonAutoConfiguration.class)
            .withPropertyValues("thinkboot.core.idempotent-token-ttl=300")
            .withBean(StringRedisTemplate.class, () -> mock(StringRedisTemplate.class))
            .withBean(ObjectMapper.class, ObjectMapper::new);

    @Test
    @DisplayName("不依赖使用方主类包位置即可注册全局异常、幂等端点与拦截器配置")
    void registersCoreBeansWithoutApplicationPackageAssumption() {
        runner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).hasSingleBean(GlobalExceptionHandler.class);
            assertThat(context).hasSingleBean(IdempotentController.class);
            assertThat(context).hasSingleBean(IdempotentConfig.class);
        });
    }
}
