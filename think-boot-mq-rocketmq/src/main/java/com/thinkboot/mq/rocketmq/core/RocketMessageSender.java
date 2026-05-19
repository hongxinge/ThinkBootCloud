package com.thinkboot.mq.rocketmq.core;

import com.thinkboot.mq.rocketmq.config.RocketMQProperties;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;

@Slf4j
public class RocketMessageSender {

    private final RocketMQTemplate rocketMQTemplate;

    private final RocketMQProperties properties;

    public RocketMessageSender(RocketMQTemplate rocketMQTemplate, RocketMQProperties properties) {
        this.rocketMQTemplate = rocketMQTemplate;
        this.properties = properties;
    }

    public void send(String destination, Object payload) {
        log.info("RocketMQ send message, destination: {}", destination);
        try {
            rocketMQTemplate.convertAndSend(destination, payload);
            log.info("RocketMQ message sent successfully, destination: {}", destination);
        } catch (Exception e) {
            log.error("RocketMQ send message failed, destination: {}, error: {}", destination, e.getMessage(), e);
            throw e;
        }
    }

    public void send(String destination, Object payload, String tag) {
        String destWithTag = buildDestinationWithTag(destination, tag);
        log.info("RocketMQ send message with tag, destination: {}, tag: {}", destination, tag);
        try {
            rocketMQTemplate.convertAndSend(destWithTag, payload);
            log.info("RocketMQ message sent successfully, destination: {}, tag: {}", destination, tag);
        } catch (Exception e) {
            log.error("RocketMQ send message failed, destination: {}, tag: {}, error: {}", destination, tag, e.getMessage(), e);
            throw e;
        }
    }

    public void sendWithKey(String destination, Object payload, String keys) {
        log.info("RocketMQ send message with keys, destination: {}, keys: {}", destination, keys);
        Message<Object> message = MessageBuilder.withPayload(payload)
                .setHeader("KEYS", keys)
                .build();
        try {
            rocketMQTemplate.send(destination, message);
            log.info("RocketMQ message sent successfully with keys, destination: {}, keys: {}", destination, keys);
        } catch (Exception e) {
            log.error("RocketMQ send message with keys failed, destination: {}, keys: {}, error: {}", destination, keys, e.getMessage(), e);
            throw e;
        }
    }

    public void sendSync(String destination, Object payload, long timeout) {
        log.info("RocketMQ send sync message, destination: {}, timeout: {}ms", destination, timeout);
        try {
            rocketMQTemplate.syncSend(destination, payload, timeout);
            log.info("RocketMQ sync message sent successfully, destination: {}", destination);
        } catch (Exception e) {
            log.error("RocketMQ sync send message failed, destination: {}, error: {}", destination, e.getMessage(), e);
            throw e;
        }
    }

    public void sendAsync(String destination, Object payload) {
        log.info("RocketMQ send async message, destination: {}", destination);
        rocketMQTemplate.asyncSend(destination, payload, new SendCallback() {
            @Override
            public void onSuccess(SendResult sendResult) {
                log.info("RocketMQ async message sent successfully, destination: {}, msgId: {}", destination, sendResult.getMsgId());
            }

            @Override
            public void onException(Throwable e) {
                log.error("RocketMQ async message send failed, destination: {}, error: {}", destination, e.getMessage(), e);
            }
        });
    }

    public void sendOneway(String destination, Object payload) {
        log.info("RocketMQ send oneway message, destination: {}", destination);
        rocketMQTemplate.sendOneWay(destination, payload);
        log.info("RocketMQ oneway message sent, destination: {}", destination);
    }

    public void sendOnewayOrderly(String destination, Object payload, String hashKey) {
        log.info("RocketMQ send oneway orderly message, destination: {}, hashKey: {}", destination, hashKey);
        rocketMQTemplate.sendOneWayOrderly(destination, payload, hashKey);
        log.info("RocketMQ oneway orderly message sent, destination: {}, hashKey: {}", destination, hashKey);
    }

    public void sendDelay(String destination, Object payload, int delayLevel) {
        log.info("RocketMQ send delay message, destination: {}, delayLevel: {}", destination, delayLevel);
        Message<Object> message = MessageBuilder.withPayload(payload)
                .build();
        try {
            rocketMQTemplate.syncSend(destination, message, properties.getSendMessageTimeout(), delayLevel);
            log.info("RocketMQ delay message sent successfully, destination: {}, delayLevel: {}", destination, delayLevel);
        } catch (Exception e) {
            log.error("RocketMQ send delay message failed, destination: {}, error: {}", destination, e.getMessage(), e);
            throw e;
        }
    }

    public void sendDelay(String destination, Object payload) {
        sendDelay(destination, payload, properties.getDelayMessage().getDefaultDelayLevel());
    }

    public void sendOrderly(String destination, Object payload, String hashKey) {
        log.info("RocketMQ send orderly message, destination: {}, hashKey: {}", destination, hashKey);
        try {
            rocketMQTemplate.syncSendOrderly(destination, payload, hashKey);
            log.info("RocketMQ orderly message sent successfully, destination: {}, hashKey: {}", destination, hashKey);
        } catch (Exception e) {
            log.error("RocketMQ send orderly message failed, destination: {}, error: {}", destination, e.getMessage(), e);
            throw e;
        }
    }

    public <T> T sendAndReceive(String destination, Object payload, Class<T> responseType) {
        log.info("RocketMQ send and receive message, destination: {}", destination);
        try {
            T response = rocketMQTemplate.sendAndReceive(destination, payload, responseType);
            log.info("RocketMQ request-reply message completed, destination: {}", destination);
            return response;
        } catch (Exception e) {
            log.error("RocketMQ send and receive failed, destination: {}, error: {}", destination, e.getMessage(), e);
            throw e;
        }
    }

    public RocketMQTemplate getRocketMQTemplate() {
        return rocketMQTemplate;
    }

    private String buildDestinationWithTag(String destination, String tag) {
        if (tag == null || tag.isEmpty()) {
            return destination;
        }
        int colonIndex = destination.indexOf(':');
        if (colonIndex > 0) {
            return destination.substring(0, colonIndex) + ":" + tag;
        }
        return destination + ":" + tag;
    }
}
