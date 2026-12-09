package com.thinkboot.mq.rocketmq.config;

import com.thinkboot.mq.rocketmq.core.RocketMessageSender;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;

@DisplayName("RocketMQ 自动装配契约测试")
class RocketMQAutoConfigurationTest {

    @Test
    @DisplayName("自动配置仅在 enable=true 时生效，登记属性与内部配置")
    void declaresOptInCondition() {
        ConditionalOnProperty condition = RocketMQAutoConfiguration.class
                .getAnnotation(ConditionalOnProperty.class);

        assertNotNull(condition);
        assertThat(condition.prefix()).isEqualTo("thinkboot.mq.rocketmq");
        assertThat(condition.name()).containsExactly("enable");
        assertThat(condition.havingValue()).isEqualTo("true");
        assertThat(condition.matchIfMissing()).isFalse();
        assertThat(RocketMQAutoConfiguration.class.isAnnotationPresent(AutoConfiguration.class)).isTrue();
        assertThat(RocketMQAutoConfiguration.class.isAnnotationPresent(Import.class)).isTrue();
        assertThat(RocketMQAutoConfiguration.class
                .getAnnotation(EnableConfigurationProperties.class).value())
                .containsExactly(RocketMQProperties.class);
    }

    @Test
    @DisplayName("内部配置用模板与属性创建发送器")
    void innerConfigCreatesSender() {
        RocketMQTemplate template = mock(RocketMQTemplate.class);
        RocketMQProperties properties = new RocketMQProperties();

        RocketMessageSender result = new RocketMQInnerConfig()
                .rocketMessageSender(template, properties);

        assertNotNull(result);
        assertSame(template, result.getRocketMQTemplate());
    }
}
