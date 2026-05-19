package com.thinkboot.mq.rocketmq.config;

import com.thinkboot.mq.rocketmq.core.RocketMessageSender;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@AutoConfiguration
@ConditionalOnProperty(prefix = "thinkboot.mq.rocketmq", name = "enable", havingValue = "true")
@EnableConfigurationProperties(RocketMQProperties.class)
@Import(RocketMQInnerConfig.class)
@ComponentScan(basePackages = "com.thinkboot.mq.rocketmq")
public class RocketMQAutoConfiguration {
}

@Configuration
@ConditionalOnProperty(prefix = "thinkboot.mq.rocketmq", name = "enable", havingValue = "true")
class RocketMQInnerConfig {

    @Bean
    @ConditionalOnMissingBean
    public RocketMessageSender rocketMessageSender(RocketMQTemplate rocketMQTemplate, RocketMQProperties properties) {
        return new RocketMessageSender(rocketMQTemplate, properties);
    }
}
