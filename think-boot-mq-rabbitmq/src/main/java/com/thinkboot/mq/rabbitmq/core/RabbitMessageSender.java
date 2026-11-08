package com.thinkboot.mq.rabbitmq.core;

import com.thinkboot.mq.rabbitmq.config.RabbitMQProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "thinkboot.mq.rabbitmq", name = "enable", havingValue = "true")
public class RabbitMessageSender {

    private final RabbitTemplate rabbitTemplate;
    private final RabbitMQProperties properties;

    public RabbitMessageSender(RabbitTemplate rabbitTemplate, RabbitMQProperties properties) {
        this.rabbitTemplate = rabbitTemplate;
        this.properties = properties;
    }

    public void send(String routingKey, Object message) {
        try {
            rabbitTemplate.convertAndSend(properties.getExchange(), routingKey, message);
            log.info("[RabbitMQ] 发送消息成功: exchange={}, routingKey={}", properties.getExchange(), routingKey);
        } catch (AmqpException e) {
            log.error("[RabbitMQ] 发送消息失败: exchange={}, routingKey={}", properties.getExchange(), routingKey, e);
            throw e;
        }
    }

    /**
     * 发送延迟消息（消息级 TTL + 死信机制）。
     *
     * @param routingKey 业务标识，会写入消息头 {@code x-original-routing-key} 供死信消费者识别；
     *                   消息实际投递到框架声明的延迟队列
     * @param delayMillis 延迟毫秒数，小于等于 0 时使用 {@code delay-message-ttl} 默认值
     */
    public void sendDelay(String routingKey, Object message, long delayMillis) {
        if (!properties.isEnableDelayMessage()) {
            throw new IllegalStateException("延迟消息未启用，请配置 thinkboot.mq.rabbitmq.enable-delay-message=true");
        }
        long delay = delayMillis <= 0 ? properties.getDelayMessageTtl() : delayMillis;
        String delayRoutingKey = properties.getQueuePrefix() + "default.delay.routing";
        try {
            rabbitTemplate.convertAndSend(
                    properties.getExchange(),
                    delayRoutingKey,
                    message,
                    (MessagePostProcessor) msg -> {
                        msg.getMessageProperties().setExpiration(String.valueOf(delay));
                        msg.getMessageProperties().setHeader("x-original-routing-key", routingKey);
                        return msg;
                    });
            log.info("[RabbitMQ] 发送延迟消息成功: routingKey={}, delay={}ms", routingKey, delay);
        } catch (AmqpException e) {
            log.error("[RabbitMQ] 发送延迟消息失败: routingKey={}, delay={}ms", routingKey, delay, e);
            throw e;
        }
    }

    public void send(String exchange, String routingKey, Object message) {
        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, message);
            log.info("[RabbitMQ] 发送消息成功: exchange={}, routingKey={}", exchange, routingKey);
        } catch (AmqpException e) {
            log.error("[RabbitMQ] 发送消息失败: exchange={}, routingKey={}", exchange, routingKey, e);
            throw e;
        }
    }
}
