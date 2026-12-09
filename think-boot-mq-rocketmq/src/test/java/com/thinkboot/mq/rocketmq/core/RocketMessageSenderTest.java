package com.thinkboot.mq.rocketmq.core;

import com.thinkboot.mq.rocketmq.config.RocketMQProperties;
import org.apache.rocketmq.client.producer.LocalTransactionState;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.client.producer.TransactionSendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.messaging.Message;

import java.lang.reflect.Type;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("RocketMQ 发送封装测试（模板全程 mock，不连 Broker）")
class RocketMessageSenderTest {

    private RocketMQTemplate template;
    private RocketMessageSender sender;

    @BeforeEach
    void setUp() {
        template = mock(RocketMQTemplate.class);
        sender = new RocketMessageSender(template, new RocketMQProperties());
    }

    @SuppressWarnings("rawtypes")
    private ArgumentCaptor<Message> messageCaptor() {
        return ArgumentCaptor.forClass(Message.class);
    }

    @Test
    @DisplayName("普通发送与带 Tag 发送使用正确的 destination")
    void sendsPlainAndTaggedMessages() {
        sender.send("topic", "payload");
        verify(template).convertAndSend("topic", "payload");

        sender.send("topic", "payload", "TagA");
        verify(template).convertAndSend("topic:TagA", "payload");
    }

    @Test
    @DisplayName("Tag 为空时保持原 destination，已有 Tag 时替换")
    void handlesEmptyAndExistingTag() {
        sender.send("topic", "p", null);
        sender.send("topic", "p", "");
        verify(template, times(2)).convertAndSend("topic", "p");

        sender.send("topic:OldTag", "p", "NewTag");
        verify(template).convertAndSend("topic:NewTag", "p");
    }

    @Test
    @DisplayName("普通发送失败时原异常重抛")
    void rethrowsPlainSendFailure() {
        RuntimeException boom = new RuntimeException("broker down");
        doThrow(boom).when(template).convertAndSend("topic", "payload");

        assertSame(boom, assertThrows(RuntimeException.class, () -> sender.send("topic", "payload")));
    }

    @Test
    @DisplayName("带 Key 发送写入 KEYS 消息头")
    void sendsMessageWithKeysHeader() {
        sender.sendWithKey("topic", "payload", "order-1");

        ArgumentCaptor<Message> captor = messageCaptor();
        verify(template).send(eq("topic"), captor.capture());
        assertThat(captor.getValue().getPayload()).isEqualTo("payload");
        assertThat(captor.getValue().getHeaders().get("KEYS")).isEqualTo("order-1");
    }

    @Test
    @DisplayName("带 Key 发送失败时原异常重抛")
    void rethrowsKeySendFailure() {
        RuntimeException boom = new RuntimeException("key failed");
        doThrow(boom).when(template).send(eq("topic"), any(Message.class));

        assertSame(boom, assertThrows(RuntimeException.class,
                () -> sender.sendWithKey("topic", "payload", "k")));
    }

    @Test
    @DisplayName("同步发送透传超时时间")
    void sendsSyncWithTimeout() {
        sender.sendSync("topic", "payload", 5000L);

        verify(template).syncSend("topic", "payload", 5000L);
    }

    @Test
    @DisplayName("同步发送失败时原异常重抛")
    void rethrowsSyncFailure() {
        RuntimeException boom = new RuntimeException("sync failed");
        doThrow(boom).when(template).syncSend("topic", "payload", 5000L);

        assertSame(boom, assertThrows(RuntimeException.class,
                () -> sender.sendSync("topic", "payload", 5000L)));
    }

    @Test
    @DisplayName("异步发送注册回调，成功与失败回调均不抛异常")
    void registersAsyncCallback() {
        sender.sendAsync("topic", "payload");

        ArgumentCaptor<SendCallback> callback = ArgumentCaptor.forClass(SendCallback.class);
        verify(template).asyncSend(eq("topic"), eq("payload"), callback.capture());

        SendResult result = mock(SendResult.class);
        when(result.getMsgId()).thenReturn("msg-001");
        assertDoesNotThrow(() -> callback.getValue().onSuccess(result));
        assertDoesNotThrow(() -> callback.getValue().onException(new RuntimeException("async failed")));
    }

    @Test
    @DisplayName("单向发送与单向顺序发送委托给模板")
    void delegatesOnewaySends() {
        sender.sendOneway("topic", "payload");
        sender.sendOnewayOrderly("topic", "payload", "hash-1");

        verify(template).sendOneWay("topic", "payload");
        verify(template).sendOneWayOrderly("topic", "payload", "hash-1");
    }

    @Test
    @DisplayName("延迟发送使用配置的超时与显式延迟级别")
    void sendsDelayWithExplicitLevel() {
        sender.sendDelay("topic", "payload", 5);

        ArgumentCaptor<Message> captor = messageCaptor();
        verify(template).syncSend(eq("topic"), captor.capture(), eq(3000L), eq(5));
        assertThat(captor.getValue().getPayload()).isEqualTo("payload");
    }

    @Test
    @DisplayName("延迟级别缺省时取配置默认值 3")
    void usesDefaultDelayLevel() {
        sender.sendDelay("topic", "payload");

        verify(template).syncSend(eq("topic"), any(Message.class), eq(3000L), eq(3));
    }

    @Test
    @DisplayName("延迟发送失败时原异常重抛")
    void rethrowsDelayFailure() {
        RuntimeException boom = new RuntimeException("delay failed");
        doThrow(boom).when(template).syncSend(eq("topic"), any(Message.class), eq(3000L), eq(3));

        assertSame(boom, assertThrows(RuntimeException.class, () -> sender.sendDelay("topic", "payload")));
    }

    @Test
    @DisplayName("顺序发送使用 hashKey")
    void sendsOrderly() {
        sender.sendOrderly("topic", "payload", "order-1");

        verify(template).syncSendOrderly("topic", "payload", "order-1");
    }

    @Test
    @DisplayName("顺序发送失败时原异常重抛")
    void rethrowsOrderlyFailure() {
        RuntimeException boom = new RuntimeException("orderly failed");
        doThrow(boom).when(template).syncSendOrderly("topic", "payload", "order-1");

        assertSame(boom, assertThrows(RuntimeException.class,
                () -> sender.sendOrderly("topic", "payload", "order-1")));
    }

    @Test
    @DisplayName("请求应答发送返回业务响应")
    void sendsAndReceives() {
        doReturn("reply").when(template)
                .sendAndReceive(eq("topic"), eq("payload"), eq((Type) String.class));

        assertThat(sender.<String>sendAndReceive("topic", "payload", String.class)).isEqualTo("reply");
    }

    @Test
    @DisplayName("请求应答失败时原异常重抛")
    void rethrowsRequestReplyFailure() {
        RuntimeException boom = new RuntimeException("reply failed");
        doThrow(boom).when(template)
                .sendAndReceive(eq("topic"), eq("payload"), eq((Type) String.class));

        assertSame(boom, assertThrows(RuntimeException.class,
                () -> sender.sendAndReceive("topic", "payload", String.class)));
    }

    @Test
    @DisplayName("事务消息返回 TransactionSendResult")
    void sendsTransactionMessage() {
        TransactionSendResult txResult = mock(TransactionSendResult.class);
        when(txResult.getLocalTransactionState()).thenReturn(LocalTransactionState.COMMIT_MESSAGE);
        doReturn(txResult).when(template)
                .sendMessageInTransaction(eq("topic"), any(Message.class), eq("arg"));

        assertSame(txResult, sender.sendMessageInTransaction("topic", "payload", "arg"));
    }

    @Test
    @DisplayName("事务消息失败时原异常重抛")
    void rethrowsTransactionFailure() {
        RuntimeException boom = new RuntimeException("tx failed");
        doThrow(boom).when(template)
                .sendMessageInTransaction(eq("topic"), any(Message.class), eq("arg"));

        assertSame(boom, assertThrows(RuntimeException.class,
                () -> sender.sendMessageInTransaction("topic", "payload", "arg")));
    }

    @Test
    @DisplayName("暴露底层模板供高级用法")
    void exposesTemplate() {
        assertSame(template, sender.getRocketMQTemplate());
    }
}
