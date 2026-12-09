package com.thinkboot.core.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@DisplayName("Web MVC 配置测试")
class WebMvcConfigTest {

    @Test
    @DisplayName("日期序列化与反序列化使用统一格式")
    void serializesJavaTimeWithFrameworkPattern() throws Exception {
        ObjectMapper mapper = new WebMvcConfig(new CoreProperties())
                .mappingJackson2HttpMessageConverter().getObjectMapper();

        assertThat(mapper.writeValueAsString(LocalDateTime.of(2026, 1, 2, 3, 4, 5)))
                .isEqualTo("\"2026-01-02 03:04:05\"");
        assertThat(mapper.writeValueAsString(LocalDate.of(2026, 1, 2)))
                .isEqualTo("\"2026-01-02\"");
        assertThat(mapper.writeValueAsString(LocalTime.of(3, 4, 5)))
                .isEqualTo("\"03:04:05\"");

        assertEquals(LocalDateTime.of(2026, 1, 2, 3, 4, 5),
                mapper.readValue("\"2026-01-02 03:04:05\"", LocalDateTime.class));
        assertEquals(LocalDate.of(2026, 1, 2), mapper.readValue("\"2026-01-02\"", LocalDate.class));
        assertEquals(LocalTime.of(3, 4, 5), mapper.readValue("\"03:04:05\"", LocalTime.class));
    }

    @Test
    @DisplayName("null 字段不序列化，未知字段不报错")
    void appliesNonNullAndIgnoresUnknownProperties() throws Exception {
        ObjectMapper mapper = new WebMvcConfig(new CoreProperties())
                .mappingJackson2HttpMessageConverter().getObjectMapper();

        assertThat(mapper.writeValueAsString(new Dto())).isEqualTo("{\"a\":\"x\"}");
        Dto dto = assertDoesNotThrow(() ->
                mapper.readValue("{\"a\":\"y\",\"unknown\":1}", Dto.class));
        assertEquals("y", dto.a);
    }

    @Test
    @DisplayName("消息转换器注册自建的 Jackson 转换器，时间模块可用")
    void registersJacksonConverterAndTimeModule() {
        WebMvcConfig config = new WebMvcConfig(new CoreProperties());
        List<HttpMessageConverter<?>> converters = new ArrayList<>();
        config.configureMessageConverters(converters);

        assertThat(converters).hasSize(1);
        assertThat(converters.get(0)).isInstanceOf(MappingJackson2HttpMessageConverter.class);
        assertNotNull(config.timeModule());
        assertThat(config.mappingJackson2HttpMessageConverter())
                .isNotSameAs(config.mappingJackson2HttpMessageConverter());
    }

    @Test
    @DisplayName("默认开启 CORS，允许所有来源与约定方法")
    void registersDefaultCorsConfig() {
        WebMvcConfig config = new WebMvcConfig(new CoreProperties());
        CorsRegistry registry = new CorsRegistry();
        config.addCorsMappings(registry);

        CorsConfiguration cors = corsConfigurations(registry).get("/**");
        assertNotNull(cors);
        assertThat(cors.getAllowedOriginPatterns()).containsExactly("*");
        assertThat(cors.getAllowedMethods()).containsExactly("GET", "POST", "PUT", "DELETE", "OPTIONS");
        assertThat(cors.getAllowedHeaders()).containsExactly("*");
        assertThat(cors.getAllowCredentials()).isTrue();
        assertThat(cors.getMaxAge()).isEqualTo(3600L);
    }

    @Test
    @DisplayName("自定义来源列表覆盖通配，关闭开关后不注册")
    void respectsConfiguredOriginsAndDisableSwitch() {
        CoreProperties properties = new CoreProperties();
        properties.setCorsAllowedOrigins(List.of("http://a.com", "http://b.com"));
        CorsRegistry custom = new CorsRegistry();
        new WebMvcConfig(properties).addCorsMappings(custom);
        assertThat(corsConfigurations(custom).get("/**").getAllowedOriginPatterns())
                .containsExactly("http://a.com", "http://b.com");

        properties.setEnableCors(false);
        CorsRegistry disabled = new CorsRegistry();
        new WebMvcConfig(properties).addCorsMappings(disabled);
        assertThat(corsConfigurations(disabled)).isEmpty();
    }

    @SuppressWarnings("unchecked")
    private Map<String, CorsConfiguration> corsConfigurations(CorsRegistry registry) {
        return ReflectionTestUtils.invokeMethod(registry, "getCorsConfigurations");
    }

    /** 用于验证 NON_NULL 与忽略未知字段的简单对象。 */
    public static class Dto {
        public String a = "x";
        public String b;
    }
}
