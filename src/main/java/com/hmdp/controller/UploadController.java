package com.hmdp.controller;

import com.hmdp.dto.Result;
import com.hmdp.service.UploadService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/upload")
@RequiredArgsConstructor
public class UploadController {
    private final UploadService uploads;

    @PostMapping("/blog")
    public Result<String> uploadImage(@RequestParam("file") MultipartFile file) throws IOException {
        return Result.ok(uploads.upload(file));
    }

    @DeleteMapping("/blog/delete")
    public Result<Void> deleteBlogImg(@RequestParam String name) throws IOException {
        uploads.delete(name);
        return Result.ok();
    }
}