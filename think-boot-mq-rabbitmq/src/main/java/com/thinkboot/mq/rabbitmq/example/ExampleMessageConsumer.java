package com.thinkboot.mq.rabbitmq.example;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 消息消费示例：队列名与 {@code RabbitMQConfig} 声明的队列一致。
 */
@Slf4j
@Component
public class ExampleMessageConsumer {

    @RabbitListener(queues = "thinkboot.default.queue")
    public void handleOrderCreated(Object orderData) {
        log.info("收到订单创建消息: {}", orderData);
    }

    /**
     * 延迟消息到期后由死信交换机路由到此队列。
     */
    @RabbitListener(queues = "thinkboot.default.dlq")
    public void handleOrderTimeout(Object orderData) {
        log.info("收到订单超时消息: {}", orderData);
    }
}
