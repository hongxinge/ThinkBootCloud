package com.thinkboot.mq.rocketmq.example;

import com.thinkboot.mq.rocketmq.core.RocketMessageSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * RocketMQ 消息发送示例
 * 
 * 使用方式：
 * 在业务类中注入 RocketMessageSender，调用对应方法即可
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "thinkboot.mq.rocketmq", name = "enable", havingValue = "true")
public class ExampleMessageProducer {

    private final RocketMessageSender sender;

    /**
     * 发送普通消息示例
     */
    public void sendNormalMessage() {
        String destination = "test-topic";
        String message = "Hello RocketMQ!";
        sender.send(destination, message);
    }

    /**
     * 发送带 Tag 的消息示例
     */
    public void sendWithTag() {
        String destination = "test-topic";
        String message = "Hello RocketMQ with tag!";
        sender.send(destination, message, "TagA");
    }

    /**
     * 发送顺序消息示例
     */
    public void sendOrderlyMessage() {
        String destination = "order-topic";
        String message = "Order created: 1001";
        String hashKey = "1001";
        sender.sendOrderly(destination, message, hashKey);
    }

    /**
     * 发送延迟消息示例
     */
    public void sendDelayMessage() {
        String destination = "delay-topic";
        String message = "Delayed message";
        sender.sendDelay(destination, message, 3);
    }

    /**
     * 发送异步消息示例
     */
    public void sendAsyncMessage() {
        String destination = "async-topic";
        String message = "Async message";
        sender.sendAsync(destination, message);
    }

    /**
     * 发送单向消息示例
     */
    public void sendOnewayMessage() {
        String destination = "oneway-topic";
        String message = "Oneway message";
        sender.sendOneway(destination, message);
    }
}
