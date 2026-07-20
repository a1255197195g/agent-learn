package com.example.ssechat.service;

import java.io.InputStream;

public interface FileStorageService {
    /** 上传文件，返回可访问的完整URL */
    String upload(String storageKey, InputStream content, long size, String contentType);
    /** 按storageKey删除文件 */
    void delete(String storageKey);
}
