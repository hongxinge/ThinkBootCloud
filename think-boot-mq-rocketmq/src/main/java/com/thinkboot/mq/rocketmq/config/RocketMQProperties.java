package com.thinkboot.mq.rocketmq.config;

import jakarta.annotation.PostConstruct;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "thinkboot.mq.rocketmq")
public class RocketMQProperties {

    private boolean enable = false;

    private String producerGroup = "thinkboot_default_producer_group";

    private long sendMessageTimeout = 3000;

    private int compressMessageBodyThreshold = 4096;

    private int retryTimesWhenSendFailed = 2;

    private int retryTimesWhenSendAsyncFailed = 2;

    private boolean retryNextServer = false;

    private int maxMessageSize = 4194304;

    private Trace trace = new Trace();

    private DelayMessage delayMessage = new DelayMessage();

    @Data
    public static class Trace {
        private boolean enabled = false;
        private String topic = "RMQ_SYS_TRACE_TOPIC";
    }

    @Data
    public static class DelayMessage {
        private boolean enabled = false;
        private int defaultDelayLevel = 3;
    }

    @PostConstruct
    public void validate() {
        if (maxMessageSize <= 0) {
            throw new IllegalArgumentException("thinkboot.mq.rocketmq.max-message-size must be positive");
        }
        if (sendMessageTimeout <= 0) {
            throw new IllegalArgumentException("thinkboot.mq.rocketmq.send-message-timeout must be positive");
        }
    }
}
