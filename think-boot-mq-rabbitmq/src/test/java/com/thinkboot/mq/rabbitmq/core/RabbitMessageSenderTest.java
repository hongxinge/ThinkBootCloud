package com.thinkboot.mq.rabbitmq.core;

import com.thinkboot.mq.rabbitmq.config.RabbitMQProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

/**
 * {@link RabbitMessageSender} 的纯单元测试：RabbitTemplate 全部 mock，
 * 不连接 broker；延迟消息通过后置处理器捕获 lambda 后手工应用到 Message 上验证。
 */
class RabbitMessageSenderTest {

    private RabbitTemplate template;
    private RabbitMQProperties properties;
    private RabbitMessageSender sender;

    @BeforeEach
    void setUp() {
        template = mock(RabbitTemplate.class);
        properties = new RabbitMQProperties();
        sender = new RabbitMessageSender(template, properties);
    }

    @Test
    void sendWithRoutingKeyUsesConfiguredExchange() {
        Object payload = new Object();

        sender.send("order.created", payload);

        verify(template).convertAndSend("thinkboot.default.exchange", "order.created", payload);
        verifyNoMoreInteractions(template);
    }

    @Test
    void sendWithExplicitExchangePassesAllArguments() {
        Object payload = "payload";

        sender.send("custom.exchange", "custom.rk", payload);

        verify(template).convertAndSend("custom.exchange", "custom.rk", payload);
        verifyNoMoreInteractions(template);
    }

    @Test
    void sendHonoursCustomExchangeProperty() {
        properties.setExchange("my.exchange");

        sender.send("rk", "msg");

        verify(template).convertAndSend("my.exchange", "rk", "msg");
    }

    @Test
    void sendRethrowsTemplateException() {
        AmqpException failure = new AmqpException("broker down");
        // 使用具体值 stub，避免 convertAndSend 多个 3 参重载在匹配器推断下产生歧义
        doThrow(failure).when(template).convertAndSend("thinkboot.default.exchange", "rk", "msg");

        assertThatThrownBy(() -> sender.send("rk", "msg")).isSameAs(failure);
    }

    @Test
    void sendWithExplicitExchangeRethrowsTemplateException() {
        AmqpException failure = new AmqpException("broker down");
        doThrow(failure).when(template).convertAndSend("ex", "rk", "msg");

        assertThatThrownBy(() -> sender.send("ex", "rk", "msg")).isSameAs(failure);
    }

    @Test
    void sendDelayWhenDisabledThrowsAndNeverCallsTemplate() {
        assertThatThrownBy(() -> sender.sendDelay("rk", "msg", 1000L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("enable-delay-message=true");

        verifyNoInteractions(template);
    }

    @Test
    void sendDelayUsesCustomTtlAndOriginalRoutingKeyHeader() {
        properties.setEnableDelayMessage(true);
        Object payload = "payload";

        sender.sendDelay("original.rk", payload, 5000L);

        ArgumentCaptor<MessagePostProcessor> captor = ArgumentCaptor.forClass(MessagePostProcessor.class);
        verify(template).convertAndSend(
                eq("thinkboot.default.exchange"),
                eq("thinkboot.default.delay.routing"),
                eq(payload),
                captor.capture());

        Message message = new Message("body".getBytes(StandardCharsets.UTF_8), new MessageProperties());
        Message processed = captor.getValue().postProcessMessage(message);

        assertThat(processed).isSameAs(message);
        assertThat(processed.getMessageProperties().getExpiration()).isEqualTo("5000");
        assertThat(processed.getMessageProperties().getHeaders())
                .containsEntry("x-original-routing-key", "original.rk");
    }

    @Test
    void sendDelayFallsBackToDefaultTtlWhenDelayIsZero() {
        properties.setEnableDelayMessage(true);

        sender.sendDelay("rk", "msg", 0L);

        assertThat(capturedExpiration("rk")).isEqualTo("60000");
    }

    @Test
    void sendDelayFallsBackToDefaultTtlWhenDelayIsNegative() {
        properties.setEnableDelayMessage(true);

        sender.sendDelay("rk", "msg", -1L);

        assertThat(capturedExpiration("rk")).isEqualTo("60000");
    }

    @Test
    void sendDelayUsesConfiguredTtlWhenDelayIsNotPositive() {
        properties.setEnableDelayMessage(true);
        properties.setDelayMessageTtl(1234);

        sender.sendDelay("rk", "msg", 0L);

        assertThat(capturedExpiration("rk")).isEqualTo("1234");
    }

    @Test
    void sendDelayTargetsDelayRoutingKeyWithConfiguredExchangeAndPrefix() {
        properties.setEnableDelayMessage(true);
        properties.setExchange("my.exchange");
        properties.setQueuePrefix("p.");

        sender.sendDelay("rk", "msg", 1000L);

        verify(template).convertAndSend(
                eq("my.exchange"),
                eq("p.default.delay.routing"),
                eq("msg"),
                any(MessagePostProcessor.class));
    }

    @Test
    void sendDelayRethrowsTemplateException() {
        properties.setEnableDelayMessage(true);
        AmqpException failure = new AmqpException("broker down");
        doThrow(failure).when(template)
                .convertAndSend(anyString(), anyString(), any(), any(MessagePostProcessor.class));

        assertThatThrownBy(() -> sender.sendDelay("rk", "msg", 1000L)).isSameAs(failure);
    }

    /** 捕获延迟消息后置处理器，应用后返回其写入的 expiration。 */
    private String capturedExpiration(String routingKey) {
        ArgumentCaptor<MessagePostProcessor> captor = ArgumentCaptor.forClass(MessagePostProcessor.class);
        verify(template).convertAndSend(anyString(), anyString(), any(), captor.capture());

        Message message = new Message(new byte[0], new MessageProperties());
        Message processed = captor.getValue().postProcessMessage(message);

        assertThat(processed.getMessageProperties().getHeaders())
                .containsEntry("x-original-routing-key", routingKey);
        return processed.getMessageProperties().getExpiration();
    }
}
