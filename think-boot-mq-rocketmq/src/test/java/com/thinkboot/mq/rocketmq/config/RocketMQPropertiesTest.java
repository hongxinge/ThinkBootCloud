package com.thinkboot.mq.rocketmq.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("RocketMQ 配置属性测试")
class RocketMQPropertiesTest {

    private RocketMQProperties properties;

    @BeforeEach
    void setUp() {
        properties = new RocketMQProperties();
    }

    @Test
    void testDefaultValues() {
        assertFalse(properties.isEnable());
        assertEquals(3000, properties.getSendMessageTimeout());
        assertEquals(3, properties.getDelayMessage().getDefaultDelayLevel());
    }

    @Test
    void testSetEnable() {
        properties.setEnable(true);
        assertTrue(properties.isEnable());
    }

    @Test
    void testSetSendMessageTimeout() {
        properties.setSendMessageTimeout(5000);
        assertEquals(5000, properties.getSendMessageTimeout());
    }

    @Test
    void testSetDefaultDelayLevel() {
        properties.getDelayMessage().setDefaultDelayLevel(5);
        assertEquals(5, properties.getDelayMessage().getDefaultDelayLevel());
    }

    @Test
    void testValidateAcceptsDefaults() {
        assertDoesNotThrow(properties::validate);
    }

    @Test
    void testValidateRejectsNonPositiveTimeout() {
        properties.setSendMessageTimeout(0);
        assertThrows(IllegalArgumentException.class, properties::validate);
    }

    @Test
    void testValidateRejectsNonPositiveDelayLevel() {
        properties.getDelayMessage().setDefaultDelayLevel(0);
        assertThrows(IllegalArgumentException.class, properties::validate);
    }

    @Test
    void testIndependentInstances() {
        RocketMQProperties another = new RocketMQProperties();
        another.setEnable(true);
        assertFalse(properties.isEnable());
    }
}
