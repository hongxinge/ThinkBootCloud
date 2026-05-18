package com.thinkboot.mq.rocketmq.example;

import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * RocketMQ 消息消费示例
 * 
 * 使用方式：
 * 1. 在消费者类上添加 @RocketMQMessageListener 注解
 * 2. 实现 RocketMQListener<T> 接口，T 为消息类型
 * 3. 框架会自动注册消费者并监听对应 Topic
 */
@Slf4j
@Component
@RocketMQMessageListener(
        topic = "test-topic",
        consumerGroup = "test_consumer_group"
)
@ConditionalOnProperty(prefix = "thinkboot.mq.rocketmq", name = "enable", havingValue = "true")
public class ExampleMessageConsumer implements RocketMQListener<String> {

    @Override
    public void onMessage(String message) {
        log.info("Received RocketMQ message: {}", message);
    }
}
