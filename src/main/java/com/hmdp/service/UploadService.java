package com.hmdp.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface UploadService {
    String upload(MultipartFile file) throws IOException;
    void delete(String name) throws IOException;
    void requireOwned(String name);
}