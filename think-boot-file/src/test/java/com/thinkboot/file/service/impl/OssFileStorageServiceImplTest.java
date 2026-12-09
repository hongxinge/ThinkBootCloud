package com.thinkboot.file.service.impl;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.thinkboot.common.exception.BusinessException;
import com.thinkboot.file.config.FileProperties;
import com.thinkboot.file.model.FileUploadResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedConstruction;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("OSS 文件存储实现测试（客户端全程 mock，不连阿里云）")
class OssFileStorageServiceImplTest {

    private FileProperties properties;
    private OSS ossClient;

    @BeforeEach
    void setUp() {
        properties = new FileProperties();
        properties.setAllowedExtensions("jpg,png");
        properties.setMaxFileSize(1);
        FileProperties.Oss oss = properties.getOss();
        oss.setEndpoint("oss-cn-beijing.aliyuncs.com");
        oss.setAccessKeyId("id");
        oss.setAccessKeySecret("secret");
        oss.setBucketName("bucket");
        oss.setDomain("https://cdn.example.com");
        ossClient = mock(OSS.class);
    }

    /** 拦截构造器，避免创建真实 OSS 客户端。 */
    private <T> T withMockedClient(java.util.function.Function<OssFileStorageServiceImpl, T> action) {
        try (MockedConstruction<OSSClientBuilder> ignored = mockConstruction(OSSClientBuilder.class,
                (mock, context) -> when(mock.build(anyString(), anyString(), anyString())).thenReturn(ossClient))) {
            return action.apply(new OssFileStorageServiceImpl(properties));
        }
    }

    @Test
    @DisplayName("正常上传：对象键按日期目录生成，URL 使用自定义域名")
    void uploadsWithCustomDomain() {
        FileUploadResult result = withMockedClient(service -> service.upload(
                new MockMultipartFile("file", "a.png", "image/png", new byte[]{1, 2})));

        assertThat(result.getUrl()).matches("https://cdn\\.example\\.com/\\d{8}/[a-f0-9]{32}\\.png");
        assertThat(result.getName()).isEqualTo("a.png");
        assertThat(result.getSize()).isEqualTo(2L);
        assertThat(result.getType()).isEqualTo("png");

        ArgumentCaptor<String> key = ArgumentCaptor.forClass(String.class);
        verify(ossClient).putObject(eq("bucket"), key.capture(), any(InputStream.class));
        assertThat(key.getValue()).matches("\\d{8}/[a-f0-9]{32}\\.png");
    }

    @Test
    @DisplayName("未配置 domain 时使用 bucket.endpoint 拼接，指定业务目录写入对象键")
    void usesDefaultDomainAndDirectory() {
        properties.getOss().setDomain("");

        FileUploadResult result = withMockedClient(service -> service.upload(
                new MockMultipartFile("file", "a.jpg", "image/jpeg", new byte[]{1}), "avatar"));

        assertThat(result.getUrl()).startsWith("https://bucket.oss-cn-beijing.aliyuncs.com/avatar/");
        ArgumentCaptor<String> key = ArgumentCaptor.forClass(String.class);
        verify(ossClient).putObject(eq("bucket"), key.capture(), any(InputStream.class));
        assertThat(key.getValue()).startsWith("avatar/").endsWith(".jpg");
    }

    @Test
    @DisplayName("空文件、非法目录、超大小、无扩展名、不在白名单均拒绝")
    void rejectsInvalidInputs() {
        MockMultipartFile empty = new MockMultipartFile("file", "a.png", "image/png", new byte[0]);
        MockMultipartFile ok = new MockMultipartFile("file", "a.png", "image/png", new byte[]{1});
        MockMultipartFile oversized = new MockMultipartFile("file", "a.png", "image/png", new byte[1024 * 1024 + 1]);
        MockMultipartFile blankName = new MockMultipartFile("file", "", "image/png", new byte[]{1});
        MockMultipartFile noExt = new MockMultipartFile("file", "noext", "image/png", new byte[]{1});
        MockMultipartFile badExt = new MockMultipartFile("file", "a.exe", "application/octet-stream", new byte[]{1});

        try (MockedConstruction<OSSClientBuilder> ignored = mockConstruction(OSSClientBuilder.class,
                (mock, context) -> when(mock.build(anyString(), anyString(), anyString())).thenReturn(ossClient))) {
            OssFileStorageServiceImpl service = new OssFileStorageServiceImpl(properties);

            assertThat(assertThrows(BusinessException.class, () -> service.upload(null)).getMessage())
                    .contains("上传文件不能为空");
            assertThat(assertThrows(BusinessException.class, () -> service.upload(empty)).getMessage())
                    .contains("上传文件不能为空");
            assertThat(assertThrows(BusinessException.class, () -> service.upload(ok, "../etc")).getMessage())
                    .contains("非法的存储目录名");
            assertThat(assertThrows(BusinessException.class, () -> service.upload(oversized)).getMessage())
                    .contains("文件大小不能超过 1MB");
            assertThat(assertThrows(BusinessException.class, () -> service.upload(blankName)).getMessage())
                    .contains("文件名不能为空");
            assertThat(assertThrows(BusinessException.class, () -> service.upload(noExt)).getMessage())
                    .contains("文件名缺少扩展名");
            assertThat(assertThrows(BusinessException.class, () -> service.upload(badExt)).getMessage())
                    .contains("不支持的文件类型");
        }
    }

    @Test
    @DisplayName("读取文件流 IOException 包装为业务异常")
    void wrapsInputStreamFailure() throws Exception {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getSize()).thenReturn(3L);
        when(file.getOriginalFilename()).thenReturn("a.png");
        when(file.getInputStream()).thenThrow(new IOException("读取失败"));

        try (MockedConstruction<OSSClientBuilder> ignored = mockConstruction(OSSClientBuilder.class,
                (mock, context) -> when(mock.build(anyString(), anyString(), anyString())).thenReturn(ossClient))) {
            OssFileStorageServiceImpl service = new OssFileStorageServiceImpl(properties);
            assertThat(assertThrows(BusinessException.class, () -> service.upload(file)).getMessage())
                    .contains("文件上传失败").contains("读取失败");
        }
    }

    @Test
    @DisplayName("删除：非本站 URL 与穿越路径返回 false，合法路径调用 OSS 删除")
    void deletesOnlySafeObjectKeys() {
        withMockedClient(service -> {
            assertFalse(service.delete(null));
            assertFalse(service.delete("https://other.example.com/a.png"));
            assertFalse(service.delete("https://cdn.example.com/../secret.txt"));
            assertTrue(service.delete("https://cdn.example.com/20261209/a.png"));
            return null;
        });

        verify(ossClient).deleteObject("bucket", "20261209/a.png");
    }

    @Test
    @DisplayName("OSS 删除抛异常时安全返回 false")
    void swallowsOssDeleteFailure() {
        doThrow(new RuntimeException("OSS 不可用")).when(ossClient).deleteObject(eq("bucket"), anyString());

        withMockedClient(service -> {
            assertFalse(service.delete("https://cdn.example.com/20261209/a.png"));
            return null;
        });
    }

    @Test
    @DisplayName("shutdown 关闭客户端")
    void shutsDownClient() {
        withMockedClient(service -> {
            assertDoesNotThrow(service::shutdown);
            return null;
        });

        verify(ossClient).shutdown();
    }
}
