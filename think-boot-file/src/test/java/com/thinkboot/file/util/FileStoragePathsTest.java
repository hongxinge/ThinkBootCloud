package com.thinkboot.file.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("文件存储路径安全校验测试")
class FileStoragePathsTest {

    @Test
    @DisplayName("合法业务目录与空目录放行")
    void acceptsSafeDirectories() {
        assertTrue(FileStoragePaths.isSafeDirectory(null));
        assertTrue(FileStoragePaths.isSafeDirectory(""));
        assertTrue(FileStoragePaths.isSafeDirectory("avatar"));
        assertTrue(FileStoragePaths.isSafeDirectory("user_2026-01"));
    }

    @Test
    @DisplayName("目录穿越、绝对路径与分隔符一律拒绝")
    void rejectsTraversalDirectories() {
        assertFalse(FileStoragePaths.isSafeDirectory("../etc"));
        assertFalse(FileStoragePaths.isSafeDirectory("a/b"));
        assertFalse(FileStoragePaths.isSafeDirectory("/etc"));
        assertFalse(FileStoragePaths.isSafeDirectory("a\\b"));
        assertFalse(FileStoragePaths.isSafeDirectory(".."));
    }

    @Test
    @DisplayName("由 URL 反推的相对路径不得越出存储根")
    void rejectsUnsafeRelativePaths() {
        assertTrue(FileStoragePaths.isSafeRelativePath("20261108/abc.png"));
        assertFalse(FileStoragePaths.isSafeRelativePath("../secret.txt"));
        assertFalse(FileStoragePaths.isSafeRelativePath("/etc/passwd"));
        assertFalse(FileStoragePaths.isSafeRelativePath("..\\secret.txt"));
        assertFalse(FileStoragePaths.isSafeRelativePath(""));
        assertFalse(FileStoragePaths.isSafeRelativePath(null));
    }
}
