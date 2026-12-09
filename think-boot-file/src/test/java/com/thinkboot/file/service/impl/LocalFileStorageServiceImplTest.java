package com.thinkboot.file.service.impl;

import com.thinkboot.common.exception.BusinessException;
import com.thinkboot.file.config.FileProperties;
import com.thinkboot.file.model.FileUploadResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("本地文件存储实现测试")
class LocalFileStorageServiceImplTest {

    @TempDir
    Path tempDir;

    private FileProperties properties;
    private LocalFileStorageServiceImpl service;

    @BeforeEach
    void setUp() {
        properties = new FileProperties();
        properties.setLocalPath(tempDir.toString());
        properties.setBaseUrl("http://localhost:8080/files");
        properties.setAllowedExtensions("jpg,png");
        properties.setMaxFileSize(1);
        service = new LocalFileStorageServiceImpl(properties);
        service.init();
    }

    @Test
    @DisplayName("正常上传写入真实文件并返回 URL / 原名 / 大小 / 扩展名")
    void uploadsFileAndReturnsMetadata() {
        MockMultipartFile file = new MockMultipartFile("file", "照片.jpg", "image/jpeg", new byte[]{1, 2, 3});

        FileUploadResult result = service.upload(file);

        assertThat(result.getUrl()).matches("http://localhost:8080/files/\\d{8}/[a-f0-9]{32}\\.jpg");
        assertThat(result.getName()).isEqualTo("照片.jpg");
        assertThat(result.getSize()).isEqualTo(3L);
        assertThat(result.getType()).isEqualTo("jpg");
        assertTrue(Files.exists(resolveFromUrl(result.getUrl())));
    }

    @Test
    @DisplayName("指定业务目录时 URL 与落盘路径都带该目录")
    void uploadsIntoNamedDirectory() {
        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", new byte[]{9});

        FileUploadResult result = service.upload(file, "avatar");

        assertThat(result.getUrl()).contains("/avatar/").endsWith(".png");
        assertTrue(Files.exists(resolveFromUrl(result.getUrl())));
    }

    @Test
    @DisplayName("空文件 / null 文件被拒绝")
    void rejectsEmptyFile() {
        BusinessException nullFile = assertThrows(BusinessException.class, () -> service.upload(null));
        assertThat(nullFile.getMessage()).contains("上传文件不能为空");
        BusinessException empty = assertThrows(BusinessException.class,
                () -> service.upload(new MockMultipartFile("file", "a.jpg", "image/jpeg", new byte[0])));
        assertThat(empty.getMessage()).contains("上传文件不能为空");
    }

    @Test
    @DisplayName("非法目录名（穿越、分隔符、绝对路径）被拒绝")
    void rejectsUnsafeDirectory() {
        MockMultipartFile file = new MockMultipartFile("file", "a.jpg", "image/jpeg", new byte[]{1});
        for (String directory : new String[]{"../etc", "a/b", "a\\b", "/etc"}) {
            BusinessException ex = assertThrows(BusinessException.class, () -> service.upload(file, directory));
            assertThat(ex.getMessage()).contains("非法的存储目录名");
        }
    }

    @Test
    @DisplayName("超过配置大小被拒绝")
    void rejectsOversizedFile() {
        MockMultipartFile file = new MockMultipartFile("file", "a.jpg", "image/jpeg", new byte[1024 * 1024 + 1]);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.upload(file));

        assertThat(ex.getMessage()).contains("文件大小不能超过 1MB");
    }

    @Test
    @DisplayName("文件名为空 / 缺扩展名 / 扩展名不在白名单被拒绝")
    void rejectsInvalidFilenames() {
        BusinessException blank = assertThrows(BusinessException.class, () -> service.upload(
                new MockMultipartFile("file", "", "image/jpeg", new byte[]{1})));
        assertThat(blank.getMessage()).contains("文件名不能为空");

        BusinessException noExt = assertThrows(BusinessException.class, () -> service.upload(
                new MockMultipartFile("file", "noext", "image/jpeg", new byte[]{1})));
        assertThat(noExt.getMessage()).contains("文件名缺少扩展名");

        BusinessException notAllowed = assertThrows(BusinessException.class, () -> service.upload(
                new MockMultipartFile("file", "a.exe", "application/octet-stream", new byte[]{1})));
        assertThat(notAllowed.getMessage()).contains("不支持的文件类型");
    }

    @Test
    @DisplayName("大写扩展名按小写白名单放行")
    void acceptsUppercaseExtension() {
        MockMultipartFile file = new MockMultipartFile("file", "A.JPG", "image/jpeg", new byte[]{1});

        assertThat(service.upload(file).getType()).isEqualTo("JPG");
    }

    @Test
    @DisplayName("写盘 IOException 包装为业务异常")
    void wrapsTransferFailure() throws Exception {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getSize()).thenReturn(3L);
        when(file.getOriginalFilename()).thenReturn("a.jpg");
        doThrow(new IOException("磁盘已满")).when(file).transferTo(any(File.class));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.upload(file));

        assertThat(ex.getMessage()).contains("文件上传失败").contains("磁盘已满");
    }

    @Test
    @DisplayName("存储根目录无法创建时初始化失败")
    void failsWhenRootCannotBeCreated() throws Exception {
        Path blocker = Files.createFile(tempDir.resolve("blocker"));
        properties.setLocalPath(blocker.resolve("child").toString());

        BusinessException ex = assertThrows(BusinessException.class,
                () -> new LocalFileStorageServiceImpl(properties).init());

        assertThat(ex.getMessage()).contains("文件存储根目录创建失败");
    }

    @Test
    @DisplayName("删除：非本站 URL / 路径穿越 / 不存在文件 均返回 false")
    void rejectsUnsafeOrMissingDeleteTargets() {
        assertFalse(service.delete(null));
        assertFalse(service.delete("https://other.example.com/a.png"));
        assertFalse(service.delete(properties.getBaseUrl() + "/../secret.txt"));
        assertFalse(service.delete(properties.getBaseUrl() + "/..\\secret.txt"));
        assertFalse(service.delete(properties.getBaseUrl() + "/20261209/not-exist.png"));
    }

    @Test
    @DisplayName("删除：合法 URL 删除成功；非空目录触发 IOException 时安全返回 false")
    void deletesUploadedFileAndHandlesDirectory() throws Exception {
        FileUploadResult result = service.upload(
                new MockMultipartFile("file", "a.png", "image/png", new byte[]{1}));

        assertTrue(service.delete(result.getUrl()));
        assertFalse(Files.exists(resolveFromUrl(result.getUrl())));

        Path dir = Files.createDirectory(tempDir.resolve("not-empty"));
        Files.createFile(dir.resolve("child.txt"));
        assertFalse(service.delete(properties.getBaseUrl() + "/not-empty"));
    }

    private Path resolveFromUrl(String url) {
        return tempDir.resolve(url.substring(properties.getBaseUrl().length() + 1));
    }
}
