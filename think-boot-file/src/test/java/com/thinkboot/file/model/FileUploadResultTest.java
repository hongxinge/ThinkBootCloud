package com.thinkboot.file.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@DisplayName("文件上传结果模型测试")
class FileUploadResultTest {

    @Test
    @DisplayName("初始字段均为空")
    void defaultsAreNull() {
        FileUploadResult result = new FileUploadResult();

        assertNull(result.getUrl());
        assertNull(result.getName());
        assertNull(result.getSize());
        assertNull(result.getType());
    }

    @Test
    @DisplayName("四个字段读写往返")
    void settersAndGetters() {
        FileUploadResult result = new FileUploadResult();
        result.setUrl("http://localhost:8080/files/20261209/a.png");
        result.setName("原始名.png");
        result.setSize(128L);
        result.setType("png");

        assertEquals("http://localhost:8080/files/20261209/a.png", result.getUrl());
        assertEquals("原始名.png", result.getName());
        assertEquals(128L, result.getSize());
        assertEquals("png", result.getType());
    }
}
