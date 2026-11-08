package com.thinkboot.core.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("core 配置属性测试")
class CorePropertiesTest {

    private CoreProperties coreProperties;

    @BeforeEach
    void setUp() {
        coreProperties = new CoreProperties();
    }

    @Test
    void testDefaultValues() {
        assertTrue(coreProperties.isEnableCors());
        assertTrue(coreProperties.isEnableTraceId());
        assertFalse(coreProperties.isXssFilterEnabled());
        assertNotNull(coreProperties.getCorsAllowedOrigins());
        assertTrue(coreProperties.getCorsAllowedOrigins().isEmpty());
    }

    @Test
    void testSetEnableCors() {
        coreProperties.setEnableCors(false);
        assertFalse(coreProperties.isEnableCors());
    }

    @Test
    void testSetEnableTraceId() {
        coreProperties.setEnableTraceId(false);
        assertFalse(coreProperties.isEnableTraceId());
    }

    @Test
    void testSetXssFilterEnabled() {
        coreProperties.setXssFilterEnabled(true);
        assertTrue(coreProperties.isXssFilterEnabled());
    }

    @Test
    void testSetCorsAllowedOrigins() {
        coreProperties.setCorsAllowedOrigins(List.of("http://localhost:3000", "http://example.com"));
        assertEquals(2, coreProperties.getCorsAllowedOrigins().size());
        assertTrue(coreProperties.getCorsAllowedOrigins().contains("http://localhost:3000"));
        assertTrue(coreProperties.getCorsAllowedOrigins().contains("http://example.com"));
    }

    @Test
    void testCorsOriginsAreMutableForConfigurationBinding() {
        coreProperties.getCorsAllowedOrigins().add("http://localhost:8080");
        assertEquals(1, coreProperties.getCorsAllowedOrigins().size());
    }

    @Test
    void testIndependentInstances() {
        CoreProperties another = new CoreProperties();
        another.setEnableCors(false);
        assertTrue(coreProperties.isEnableCors());
    }
}
