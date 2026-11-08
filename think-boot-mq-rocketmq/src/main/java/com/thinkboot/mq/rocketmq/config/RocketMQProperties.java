package com.thinkboot.mq.rocketmq.config;

import jakarta.annotation.PostConstruct;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * RocketMQ 框架增强配置。
 *
 * <p>生产者参数（producerGroup、重试次数、消息大小等）由 RocketMQ 原生
 * {@code rocketmq.producer.*} / {@code rocketmq.name-server} 配置控制，
 * 本类只保留框架真正读取的项，避免「配置了却不生效」的假开关。</p>
 */
@Data
@ConfigurationProperties(prefix = "thinkboot.mq.rocketmq")
public class RocketMQProperties {

    private boolean enable = false;

    /** 同步发送/延迟发送超时（毫秒），由 RocketMessageSender 读取。 */
    private long sendMessageTimeout = 3000;

    private DelayMessage delayMessage = new DelayMessage();

    @Data
    public static class DelayMessage {
        /** 默认延迟级别，对应 RocketMQ 服务端延迟等级表。 */
        private int defaultDelayLevel = 3;
    }

    @PostConstruct
    public void validate() {
        if (sendMessageTimeout <= 0) {
            throw new IllegalArgumentException("thinkboot.mq.rocketmq.send-message-timeout must be positive");
        }
        if (delayMessage.getDefaultDelayLevel() <= 0) {
            throw new IllegalArgumentException("thinkboot.mq.rocketmq.delay-message.default-delay-level must be positive");
        }
    }
}
