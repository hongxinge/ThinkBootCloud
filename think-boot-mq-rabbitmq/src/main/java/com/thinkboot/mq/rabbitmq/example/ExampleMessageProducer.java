package com.thinkboot.mq.rabbitmq.example;

import com.thinkboot.mq.rabbitmq.core.RabbitMessageSender;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 消息发送示例：routingKey 与 {@code RabbitMQConfig} 声明的绑定保持一致。
 */
@Service
@RequiredArgsConstructor
public class ExampleMessageProducer {

    private final RabbitMessageSender messageSender;

    /**
     * 示例：发送普通消息到业务队列 thinkboot.default.queue
     */
    public void sendOrderCreatedMessage(Object orderData) {
        messageSender.send("thinkboot.default.routing", orderData);
    }

    /**
     * 示例：发送延迟消息，30 分钟后进入死信队列 thinkboot.default.dlq
     */
    public void sendOrderTimeoutMessage(Object orderData) {
        messageSender.sendDelay("order.timeout", orderData, 30 * 60 * 1000L);
    }

    /**
     * 示例：发送到自定义交换机
     */
    public void sendToCustomExchange(String exchange, String routingKey, Object data) {
        messageSender.send(exchange, routingKey, data);
    }
}
