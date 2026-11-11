package com.thinkboot.mq.rabbitmq.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * 直接调用 {@link RabbitMQConfig} 的各个 @Bean 方法验证拓扑声明。
 * Queue / Exchange / Binding 都是纯 POJO，构造过程不会连接 RabbitMQ。
 */
class RabbitMQConfigTest {

    private RabbitMQProperties properties;
    private RabbitMQConfig config;

    @BeforeEach
    void setUp() {
        properties = new RabbitMQProperties();
        config = new RabbitMQConfig(properties);
    }

    @Test
    void messageConverterIsJackson2Json() {
        MessageConverter converter = config.messageConverter();

        assertThat(converter).isInstanceOf(Jackson2JsonMessageConverter.class);
        // 每次调用都返回新的实例（无状态，可安全暴露为 @Bean）
        assertThat(config.messageConverter()).isNotSameAs(converter);
    }

    @Test
    void rabbitTemplateUsesJsonConverterAndGivenConnectionFactory() {
        ConnectionFactory connectionFactory = mock(ConnectionFactory.class);

        RabbitTemplate template = config.rabbitTemplate(connectionFactory);

        assertThat(template).isNotNull();
        assertThat(template.getMessageConverter()).isInstanceOf(Jackson2JsonMessageConverter.class);
        assertThat(template.getConnectionFactory()).isSameAs(connectionFactory);
    }

    @Test
    void defaultExchangeUsesConfiguredNameAndIsDurable() {
        DirectExchange exchange = config.defaultDirectExchange();

        assertThat(exchange.getName()).isEqualTo("thinkboot.default.exchange");
        assertThat(exchange.isDurable()).isTrue();
        assertThat(exchange.isAutoDelete()).isFalse();
        assertThat(exchange.getType()).isEqualTo("direct");
    }

    @Test
    void defaultQueueNameIsBuiltFromPrefix() {
        Queue queue = config.defaultQueue();

        assertThat(queue.getName()).isEqualTo("thinkboot.default.queue");
        assertThat(queue.isDurable()).isTrue();
    }

    @Test
    void delayQueueDeclaresDeadLetterArguments() {
        Queue queue = config.delayQueue();

        assertThat(queue.getName()).isEqualTo("thinkboot.default.delay.queue");
        assertThat(queue.isDurable()).isTrue();
        assertThat(queue.getArguments())
                .containsEntry("x-dead-letter-exchange", "thinkboot.default.exchange.dlx")
                .containsEntry("x-dead-letter-routing-key", RabbitMQConfig.DEAD_LETTER_ROUTING_KEY);
    }

    @Test
    void deadLetterQueueNameIsBuiltFromPrefix() {
        Queue queue = config.deadLetterQueue();

        assertThat(queue.getName()).isEqualTo("thinkboot.default.dlq");
        assertThat(queue.isDurable()).isTrue();
    }

    @Test
    void deadLetterExchangeNameIsDerivedFromExchange() {
        DirectExchange exchange = config.deadLetterExchange();

        assertThat(exchange.getName()).isEqualTo("thinkboot.default.exchange.dlx");
        assertThat(exchange.isDurable()).isTrue();
        assertThat(exchange.isAutoDelete()).isFalse();
    }

    @Test
    void defaultBindingRoutesDefaultQueueToDefaultExchange() {
        Binding binding = config.defaultBinding(config.defaultQueue(), config.defaultDirectExchange());

        assertThat(binding.getDestination()).isEqualTo("thinkboot.default.queue");
        assertThat(binding.getExchange()).isEqualTo("thinkboot.default.exchange");
        assertThat(binding.getRoutingKey()).isEqualTo("thinkboot.default.routing");
        assertThat(binding.getDestinationType()).isEqualTo(Binding.DestinationType.QUEUE);
    }

    @Test
    void delayBindingRoutesDelayQueueToDefaultExchange() {
        Binding binding = config.delayBinding(config.delayQueue(), config.defaultDirectExchange());

        assertThat(binding.getDestination()).isEqualTo("thinkboot.default.delay.queue");
        assertThat(binding.getExchange()).isEqualTo("thinkboot.default.exchange");
        assertThat(binding.getRoutingKey()).isEqualTo("thinkboot.default.delay.routing");
        assertThat(binding.getDestinationType()).isEqualTo(Binding.DestinationType.QUEUE);
    }

    @Test
    void deadLetterBindingUsesFixedRoutingKey() {
        Binding binding = config.deadLetterBinding(config.deadLetterQueue(), config.deadLetterExchange());

        assertThat(binding.getDestination()).isEqualTo("thinkboot.default.dlq");
        assertThat(binding.getExchange()).isEqualTo("thinkboot.default.exchange.dlx");
        assertThat(binding.getRoutingKey()).isEqualTo("dlx.default.routing");
        assertThat(RabbitMQConfig.DEAD_LETTER_ROUTING_KEY).isEqualTo("dlx.default.routing");
    }

    @Test
    void customExchangeAndPrefixChangeAllGeneratedNames() {
        properties.setExchange("custom.ex");
        properties.setQueuePrefix("c.");
        RabbitMQConfig custom = new RabbitMQConfig(properties);

        assertThat(custom.defaultDirectExchange().getName()).isEqualTo("custom.ex");
        assertThat(custom.defaultQueue().getName()).isEqualTo("c.default.queue");
        assertThat(custom.delayQueue().getName()).isEqualTo("c.default.delay.queue");
        assertThat(custom.deadLetterQueue().getName()).isEqualTo("c.default.dlq");
        assertThat(custom.deadLetterExchange().getName()).isEqualTo("custom.ex.dlx");
        assertThat(custom.delayQueue().getArguments())
                .containsEntry("x-dead-letter-exchange", "custom.ex.dlx");
        assertThat(custom.defaultBinding(custom.defaultQueue(), custom.defaultDirectExchange()).getRoutingKey())
                .isEqualTo("c.default.routing");
        assertThat(custom.delayBinding(custom.delayQueue(), custom.defaultDirectExchange()).getRoutingKey())
                .isEqualTo("c.default.delay.routing");
        // 死信绑定的 routingKey 是常量，不随前缀变化
        assertThat(custom.deadLetterBinding(custom.deadLetterQueue(), custom.deadLetterExchange()).getRoutingKey())
                .isEqualTo("dlx.default.routing");
    }
}
