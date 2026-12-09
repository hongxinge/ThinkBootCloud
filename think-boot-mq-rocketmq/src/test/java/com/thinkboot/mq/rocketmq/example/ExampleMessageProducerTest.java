package com.thinkboot.mq.rocketmq.example;

import com.thinkboot.mq.rocketmq.core.RocketMessageSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@DisplayName("RocketMQ 生产者示例测试")
class ExampleMessageProducerTest {

    private RocketMessageSender sender;
    private ExampleMessageProducer producer;

    @BeforeEach
    void setUp() {
        sender = mock(RocketMessageSender.class);
        producer = new ExampleMessageProducer(sender);
    }

    @Test
    @DisplayName("六个示例方法委托到正确的发送 API 与参数")
    void delegatesAllExampleMethods() {
        producer.sendNormalMessage();
        verify(sender).send("test-topic", "Hello RocketMQ!");

        producer.sendWithTag();
        verify(sender).send("test-topic", "Hello RocketMQ with tag!", "TagA");

        producer.sendOrderlyMessage();
        verify(sender).sendOrderly("order-topic", "Order created: 1001", "1001");

        producer.sendDelayMessage();
        verify(sender).sendDelay("delay-topic", "Delayed message", 3);

        producer.sendAsyncMessage();
        verify(sender).sendAsync("async-topic", "Async message");

        producer.sendOnewayMessage();
        verify(sender).sendOneway("oneway-topic", "Oneway message");
    }
}
