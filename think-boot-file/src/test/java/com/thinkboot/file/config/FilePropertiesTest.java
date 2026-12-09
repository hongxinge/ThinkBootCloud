package com.thinkboot.file.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@DisplayName("文件存储配置属性测试")
class FilePropertiesTest {

    @Test
    @DisplayName("默认值面向本地存储开箱即用")
    void defaultValues() {
        FileProperties properties = new FileProperties();

        assertEquals("local", properties.getStorageType());
        assertEquals("/data/files", properties.getLocalPath());
        assertEquals("http://localhost:8080/files", properties.getBaseUrl());
        assertEquals(10, properties.getMaxFileSize());
        assertThat(properties.getAllowedExtensions()).contains("jpg", "png", "pdf");
        assertNotNull(properties.getOss());
    }

    @Test
    @DisplayName("所有属性可读写，OSS 子配置独立")
    void settersAndNestedConfig() {
        FileProperties properties = new FileProperties();
        properties.setStorageType("oss");
        properties.setLocalPath("/tmp/files");
        properties.setBaseUrl("https://cdn.example.com/files");
        properties.setAllowedExtensions("png,pdf");
        properties.setMaxFileSize(3);
        FileProperties.Oss oss = new FileProperties.Oss();
        oss.setEndpoint("oss-cn-beijing.aliyuncs.com");
        oss.setAccessKeyId("id");
        oss.setAccessKeySecret("secret");
        oss.setBucketName("bucket");
        oss.setDomain("https://cdn.example.com");
        properties.setOss(oss);

        assertEquals("oss", properties.getStorageType());
        assertEquals("/tmp/files", properties.getLocalPath());
        assertEquals("https://cdn.example.com/files", properties.getBaseUrl());
        assertEquals("png,pdf", properties.getAllowedExtensions());
        assertEquals(3, properties.getMaxFileSize());
        assertEquals("bucket", properties.getOss().getBucketName());
        assertEquals("oss-cn-beijing.aliyuncs.com", properties.getOss().getEndpoint());
        assertThat(new FileProperties().getOss()).isNotSameAs(oss);
    }

    @Test
    @DisplayName("thinkboot.file.* 前缀与嵌套 OSS 配置可正确绑定")
    void bindsFromConfigurationProperties() {
        new ApplicationContextRunner()
                .withUserConfiguration(Config.class)
                .withPropertyValues(
                        "thinkboot.file.storage-type=oss",
                        "thinkboot.file.local-path=/tmp/x",
                        "thinkboot.file.base-url=https://cdn.example.com",
                        "thinkboot.file.allowed-extensions=png",
                        "thinkboot.file.max-file-size=5",
                        "thinkboot.file.oss.endpoint=oss-cn-beijing.aliyuncs.com",
                        "thinkboot.file.oss.access-key-id=id",
                        "thinkboot.file.oss.access-key-secret=secret",
                        "thinkboot.file.oss.bucket-name=bucket",
                        "thinkboot.file.oss.domain=https://cdn.example.com")
                .run(ctx -> {
                    FileProperties properties = ctx.getBean(FileProperties.class);
                    assertEquals("oss", properties.getStorageType());
                    assertEquals("/tmp/x", properties.getLocalPath());
                    assertEquals(5, properties.getMaxFileSize());
                    assertEquals("png", properties.getAllowedExtensions());
                    assertEquals("bucket", properties.getOss().getBucketName());
                    assertEquals("https://cdn.example.com", properties.getOss().getDomain());
                });
    }

    @Configuration
    @EnableConfigurationProperties(FileProperties.class)
    static class Config {
    }
}
