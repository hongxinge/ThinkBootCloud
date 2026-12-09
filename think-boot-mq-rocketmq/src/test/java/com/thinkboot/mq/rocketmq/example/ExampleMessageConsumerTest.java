package com.thinkboot.mq.rocketmq.example;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

@DisplayName("RocketMQ 消费者示例测试")
class ExampleMessageConsumerTest {

    @Test
    @DisplayName("收到消息时仅记录日志，不抛异常")
    void consumesMessageSafely() {
        ExampleMessageConsumer consumer = new ExampleMessageConsumer();

        assertDoesNotThrow(() -> consumer.onMessage("hello"));
        assertDoesNotThrow(() -> consumer.onMessage(""));
    }
}
