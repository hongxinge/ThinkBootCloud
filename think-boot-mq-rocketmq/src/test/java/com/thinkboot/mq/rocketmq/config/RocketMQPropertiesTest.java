package com.thinkboot.mq.rocketmq.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RocketMQPropertiesTest {

    private RocketMQProperties properties;

    @BeforeEach
    void setUp() {
        properties = new RocketMQProperties();
    }

    @Test
    void testDefaultValues() {
        assertFalse(properties.isEnable());
        assertEquals("thinkboot_default_producer_group", properties.getProducerGroup());
        assertEquals(3000, properties.getSendMessageTimeout());
        assertEquals(4096, properties.getCompressMessageBodyThreshold());
        assertEquals(2, properties.getRetryTimesWhenSendFailed());
        assertEquals(2, properties.getRetryTimesWhenSendAsyncFailed());
        assertFalse(properties.isRetryNextServer());
        assertEquals(4194304, properties.getMaxMessageSize());
    }

    @Test
    void testTraceDefaultValues() {
        assertFalse(properties.getTrace().isEnabled());
        assertEquals("RMQ_SYS_TRACE_TOPIC", properties.getTrace().getTopic());
    }

    @Test
    void testDelayMessageDefaultValues() {
        assertFalse(properties.getDelayMessage().isEnabled());
        assertEquals(3, properties.getDelayMessage().getDefaultDelayLevel());
    }

    @Test
    void testSetValues() {
        properties.setEnable(true);
        properties.setProducerGroup("test_group");
        properties.setSendMessageTimeout(5000);
        properties.setRetryTimesWhenSendFailed(3);
        properties.setMaxMessageSize(8192);

        assertTrue(properties.isEnable());
        assertEquals("test_group", properties.getProducerGroup());
        assertEquals(5000, properties.getSendMessageTimeout());
        assertEquals(3, properties.getRetryTimesWhenSendFailed());
        assertEquals(8192, properties.getMaxMessageSize());
    }

    @Test
    void testSetTraceValues() {
        properties.getTrace().setEnabled(true);
        properties.getTrace().setTopic("CUSTOM_TRACE_TOPIC");

        assertTrue(properties.getTrace().isEnabled());
        assertEquals("CUSTOM_TRACE_TOPIC", properties.getTrace().getTopic());
    }

    @Test
    void testSetDelayMessageValues() {
        properties.getDelayMessage().setEnabled(true);
        properties.getDelayMessage().setDefaultDelayLevel(5);

        assertTrue(properties.getDelayMessage().isEnabled());
        assertEquals(5, properties.getDelayMessage().getDefaultDelayLevel());
    }

    @Test
    void testValidateMaxMessageSize() {
        properties.setMaxMessageSize(-1);
        assertThrows(IllegalArgumentException.class, properties::validate);
    }

    @Test
    void testValidateSendMessageTimeout() {
        properties.setSendMessageTimeout(0);
        assertThrows(IllegalArgumentException.class, properties::validate);
    }
}
