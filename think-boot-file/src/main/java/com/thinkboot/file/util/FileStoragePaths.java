package com.thinkboot.file.util;

import java.util.regex.Pattern;

/**
 * 文件存储路径校验：阻挡目录穿越与非法路径片段。
 */
public final class FileStoragePaths {

    private static final Pattern SAFE_DIRECTORY = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    private FileStoragePaths() {
    }

    /**
     * 业务目录只允许字母、数字、下划线与短横线，禁止路径分隔符与 {@code ..}。
     */
    public static boolean isSafeDirectory(String directory) {
        return directory == null || directory.isEmpty() || SAFE_DIRECTORY.matcher(directory).matches();
    }

    /**
     * 由 URL 反推的相对路径必须位于存储根之下。
     */
    public static boolean isSafeRelativePath(String relativePath) {
        return relativePath != null
                && !relativePath.isBlank()
                && !relativePath.contains("..")
                && !relativePath.contains("\\")
                && !relativePath.startsWith("/");
    }
}
