package com.thinkboot.mq.rocketmq.config;

import com.thinkboot.mq.rocketmq.core.RocketMessageSender;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(RocketMQProperties.class)
@ConditionalOnProperty(prefix = "thinkboot.mq.rocketmq", name = "enable", havingValue = "true")
@ComponentScan(basePackages = "com.thinkboot.mq.rocketmq")
public class RocketMQConfig {

    @Bean
    @ConditionalOnMissingBean
    public RocketMessageSender rocketMessageSender(RocketMQTemplate rocketMQTemplate, RocketMQProperties properties) {
        return new RocketMessageSender(rocketMQTemplate, properties);
    }
}
