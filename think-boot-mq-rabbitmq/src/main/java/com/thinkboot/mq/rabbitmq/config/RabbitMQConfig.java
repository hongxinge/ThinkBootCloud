package com.thinkboot.mq.rabbitmq.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ 拓扑：业务队列 + 独立的延迟队列 + 死信交换机/队列。
 *
 * <p>延迟消息采用「消息级 TTL + 死信」机制，不依赖 rabbitmq_delayed_message_exchange 插件：
 * 消息先进入无消费者的延迟队列，过期后由 DLX 路由到死信队列供业务消费，
 * 因此不会因队头阻塞影响普通消息。</p>
 */
@Configuration
@ConditionalOnProperty(prefix = "thinkboot.mq.rabbitmq", name = "enable", havingValue = "true")
public class RabbitMQConfig {

    public static final String DEAD_LETTER_ROUTING_KEY = "dlx.default.routing";

    private final RabbitMQProperties properties;

    public RabbitMQConfig(RabbitMQProperties properties) {
        this.properties = properties;
    }

    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        return template;
    }

    @Bean
    public DirectExchange defaultDirectExchange() {
        return new DirectExchange(properties.getExchange(), true, false);
    }

    @Bean
    public Queue defaultQueue() {
        return QueueBuilder.durable(properties.getQueuePrefix() + "default.queue").build();
    }

    @Bean
    public Binding defaultBinding(@Qualifier("defaultQueue") Queue defaultQueue,
                                  @Qualifier("defaultDirectExchange") DirectExchange defaultDirectExchange) {
        return BindingBuilder.bind(defaultQueue)
                .to(defaultDirectExchange)
                .with(properties.getQueuePrefix() + "default.routing");
    }

    @Bean
    public Queue delayQueue() {
        return QueueBuilder.durable(properties.getQueuePrefix() + "default.delay.queue")
                .withArgument("x-dead-letter-exchange", deadLetterExchangeName())
                .withArgument("x-dead-letter-routing-key", DEAD_LETTER_ROUTING_KEY)
                .build();
    }

    @Bean
    public Binding delayBinding(@Qualifier("delayQueue") Queue delayQueue,
                                @Qualifier("defaultDirectExchange") DirectExchange defaultDirectExchange) {
        return BindingBuilder.bind(delayQueue)
                .to(defaultDirectExchange)
                .with(properties.getQueuePrefix() + "default.delay.routing");
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(deadLetterExchangeName(), true, false);
    }

    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(properties.getQueuePrefix() + "default.dlq").build();
    }

    @Bean
    public Binding deadLetterBinding(@Qualifier("deadLetterQueue") Queue deadLetterQueue,
                                     @Qualifier("deadLetterExchange") DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(deadLetterQueue)
                .to(deadLetterExchange)
                .with(DEAD_LETTER_ROUTING_KEY);
    }

    private String deadLetterExchangeName() {
        return properties.getExchange() + ".dlx";
    }
}
