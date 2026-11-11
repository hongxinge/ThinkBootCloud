package com.thinkboot.mq.rabbitmq.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link RabbitMQProperties} 的默认值、getter/setter 以及前缀绑定测试。
 * 仅使用轻量 ApplicationContextRunner，不启动 Spring Boot 容器、不连 broker。
 */
class RabbitMQPropertiesTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(PropertiesConfiguration.class);

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(RabbitMQProperties.class)
    static class PropertiesConfiguration {
    }

    @Test
    void defaultValues() {
        RabbitMQProperties properties = new RabbitMQProperties();

        assertThat(properties.isEnable()).isFalse();
        assertThat(properties.getExchange()).isEqualTo("thinkboot.default.exchange");
        assertThat(properties.getQueuePrefix()).isEqualTo("thinkboot.");
        assertThat(properties.isEnableDelayMessage()).isFalse();
        assertThat(properties.getDelayMessageTtl()).isEqualTo(60000);
    }

    @Test
    void settersAndGettersRoundTrip() {
        RabbitMQProperties properties = new RabbitMQProperties();

        properties.setEnable(true);
        properties.setExchange("custom.exchange");
        properties.setQueuePrefix("custom.");
        properties.setEnableDelayMessage(true);
        properties.setDelayMessageTtl(1234);

        assertThat(properties.isEnable()).isTrue();
        assertThat(properties.getExchange()).isEqualTo("custom.exchange");
        assertThat(properties.getQueuePrefix()).isEqualTo("custom.");
        assertThat(properties.isEnableDelayMessage()).isTrue();
        assertThat(properties.getDelayMessageTtl()).isEqualTo(1234);
    }

    @Test
    void prefixAnnotationIsBoundToThinkbootNamespace() {
        ConfigurationProperties annotation = RabbitMQProperties.class.getAnnotation(ConfigurationProperties.class);

        assertThat(annotation).isNotNull();
        assertThat(annotation.prefix()).isEqualTo("thinkboot.mq.rabbitmq");
    }

    @Test
    void bindsAllPrefixedProperties() {
        contextRunner
                .withPropertyValues(
                        "thinkboot.mq.rabbitmq.enable=true",
                        "thinkboot.mq.rabbitmq.exchange=custom.exchange",
                        "thinkboot.mq.rabbitmq.queue-prefix=custom.",
                        "thinkboot.mq.rabbitmq.enable-delay-message=true",
                        "thinkboot.mq.rabbitmq.delay-message-ttl=3000")
                .run(context -> {
                    RabbitMQProperties properties = context.getBean(RabbitMQProperties.class);

                    assertThat(properties.isEnable()).isTrue();
                    assertThat(properties.getExchange()).isEqualTo("custom.exchange");
                    assertThat(properties.getQueuePrefix()).isEqualTo("custom.");
                    assertThat(properties.isEnableDelayMessage()).isTrue();
                    assertThat(properties.getDelayMessageTtl()).isEqualTo(3000);
                });
    }

    @Test
    void partialBindingKeepsRemainingDefaults() {
        contextRunner
                .withPropertyValues("thinkboot.mq.rabbitmq.enable=true")
                .run(context -> {
                    RabbitMQProperties properties = context.getBean(RabbitMQProperties.class);

                    assertThat(properties.isEnable()).isTrue();
                    assertThat(properties.getExchange()).isEqualTo("thinkboot.default.exchange");
                    assertThat(properties.getQueuePrefix()).isEqualTo("thinkboot.");
                    assertThat(properties.isEnableDelayMessage()).isFalse();
                    assertThat(properties.getDelayMessageTtl()).isEqualTo(60000);
                });
    }

    @Test
    void noPropertiesKeepsAllDefaults() {
        contextRunner.run(context -> {
            RabbitMQProperties properties = context.getBean(RabbitMQProperties.class);

            assertThat(properties.isEnable()).isFalse();
            assertThat(properties.getExchange()).isEqualTo("thinkboot.default.exchange");
            assertThat(properties.getQueuePrefix()).isEqualTo("thinkboot.");
            assertThat(properties.isEnableDelayMessage()).isFalse();
            assertThat(properties.getDelayMessageTtl()).isEqualTo(60000);
        });
    }
}
