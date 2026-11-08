package com.thinkboot.mq.rocketmq.core;

import com.thinkboot.mq.rocketmq.config.RocketMQProperties;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.TransactionSendResult;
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
            log.info("RocketMQ message sent successfully, destination: {}", destWithTag);
        } catch (Exception e) {
            log.error("RocketMQ send message failed, destination: {}, tag: {}, error: {}", destination, tag, e.getMessage(), e);
            throw e;
        }
    }

    public void sendWithKey(String destination, Object payload, String keys) {
        Message<Object> message = MessageBuilder.withPayload(payload)
                .setHeader("KEYS", keys)
                .build();
        try {
            rocketMQTemplate.send(destination, message);
            log.info("RocketMQ message sent successfully with keys, destination: {}", destination);
        } catch (Exception e) {
            log.error("RocketMQ send message with keys failed, destination: {}, error: {}", destination, e.getMessage(), e);
            throw e;
        }
    }

    public void sendSync(String destination, Object payload, long timeout) {
        try {
            rocketMQTemplate.syncSend(destination, payload, timeout);
            log.info("RocketMQ sync message sent successfully, destination: {}", destination);
        } catch (Exception e) {
            log.error("RocketMQ sync send message failed, destination: {}, error: {}", destination, e.getMessage(), e);
            throw e;
        }
    }

    public void sendAsync(String destination, Object payload) {
        rocketMQTemplate.asyncSend(destination, payload, new org.apache.rocketmq.client.producer.SendCallback() {
            @Override
            public void onSuccess(org.apache.rocketmq.client.producer.SendResult sendResult) {
                log.info("RocketMQ async message sent successfully, destination: {}, msgId: {}", destination, sendResult.getMsgId());
            }

            @Override
            public void onException(Throwable e) {
                log.error("RocketMQ async message send failed, destination: {}, error: {}", destination, e.getMessage(), e);
            }
        });
    }

    public void sendOneway(String destination, Object payload) {
        rocketMQTemplate.sendOneWay(destination, payload);
        log.info("RocketMQ oneway message sent, destination: {}", destination);
    }

    public void sendOnewayOrderly(String destination, Object payload, String hashKey) {
        rocketMQTemplate.sendOneWayOrderly(destination, payload, hashKey);
        log.info("RocketMQ oneway orderly message sent, destination: {}", destination);
    }

    public void sendDelay(String destination, Object payload, int delayLevel) {
        Message<Object> message = MessageBuilder.withPayload(payload).build();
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
        try {
            rocketMQTemplate.syncSendOrderly(destination, payload, hashKey);
            log.info("RocketMQ orderly message sent successfully, destination: {}", destination);
        } catch (Exception e) {
            log.error("RocketMQ send orderly message failed, destination: {}, error: {}", destination, e.getMessage(), e);
            throw e;
        }
    }

    public <T> T sendAndReceive(String destination, Object payload, Class<T> responseType) {
        try {
            T response = rocketMQTemplate.sendAndReceive(destination, payload, responseType);
            log.info("RocketMQ request-reply message completed, destination: {}", destination);
            return response;
        } catch (Exception e) {
            log.error("RocketMQ send and receive failed, destination: {}, error: {}", destination, e.getMessage(), e);
            throw e;
        }
    }

    /**
     * 发送事务消息。使用方需自行注册 {@code RocketMQLocalTransactionListener}
     * 实现本地事务与回查逻辑，框架只负责封装发送入口。
     */
    public TransactionSendResult sendMessageInTransaction(String destination, Object payload, Object arg) {
        Message<Object> message = MessageBuilder.withPayload(payload).build();
        try {
            TransactionSendResult result = rocketMQTemplate.sendMessageInTransaction(destination, message, arg);
            log.info("RocketMQ transaction message sent, destination: {}, status: {}", destination, result.getLocalTransactionState());
            return result;
        } catch (Exception e) {
            log.error("RocketMQ transaction message failed, destination: {}, error: {}", destination, e.getMessage(), e);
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
