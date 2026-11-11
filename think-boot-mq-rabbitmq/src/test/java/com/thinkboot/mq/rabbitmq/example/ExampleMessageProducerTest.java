package com.thinkboot.mq.rabbitmq.example;

import com.thinkboot.mq.rabbitmq.core.RabbitMessageSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

/**
 * {@link ExampleMessageProducer} 只做参数转发，mock 发送器验证三个委托方法的实参。
 */
class ExampleMessageProducerTest {

    private RabbitMessageSender sender;
    private ExampleMessageProducer producer;

    @BeforeEach
    void setUp() {
        sender = mock(RabbitMessageSender.class);
        producer = new ExampleMessageProducer(sender);
    }

    @Test
    void sendOrderCreatedMessageUsesDefaultRoutingKey() {
        Object orderData = new Object();

        producer.sendOrderCreatedMessage(orderData);

        verify(sender).send("thinkboot.default.routing", orderData);
        verifyNoMoreInteractions(sender);
    }

    @Test
    void sendOrderTimeoutMessageSendsThirtyMinuteDelay() {
        Object orderData = new Object();

        producer.sendOrderTimeoutMessage(orderData);

        verify(sender).sendDelay("order.timeout", orderData, 30 * 60 * 1000L);
        verifyNoMoreInteractions(sender);
    }

    @Test
    void sendToCustomExchangeDelegatesAllArguments() {
        Object data = new Object();

        producer.sendToCustomExchange("custom.ex", "custom.rk", data);

        verify(sender).send("custom.ex", "custom.rk", data);
        verifyNoMoreInteractions(sender);
    }
}
