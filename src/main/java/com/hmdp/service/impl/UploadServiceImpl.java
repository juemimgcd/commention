package com.hmdp.service.impl;

import com.hmdp.service.UploadService;
import com.hmdp.utils.UserHolder;
import javax.imageio.IIOException;
import javax.imageio.ImageIO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.awt.image.BufferedImage;
import java.io.EOFException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.regex.Pattern;

import static org.springframework.http.HttpStatus.*;

@Service
public class UploadServiceImpl implements UploadService {
    private static final Pattern IMAGE = Pattern.compile("/blogs/([1-9][0-9]*)/[0-9a-f-]{36}[.](jpg|png)");
    private final Path root;

    public UploadServiceImpl(@Value("${hmdp.upload-dir}") Path dir) throws IOException {
        root = Files.createDirectories(dir).toRealPath();
    }

    @Override
    public String upload(MultipartFile file) throws IOException {
        if (file.getSize() > 2 * 1024 * 1024) throw new ResponseStatusException(PAYLOAD_TOO_LARGE, "图片超限");
        if (file.isEmpty()) throw new ResponseStatusException(BAD_REQUEST, "空图片");
        try (var input = file.getInputStream(); var stream = ImageIO.createImageInputStream(input)) {
            var readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw new ResponseStatusException(BAD_REQUEST, "无法识别图片");
            var reader = readers.next();
            String format;
            BufferedImage image;
            try {
                reader.setInput(stream);
                format = reader.getFormatName();
                if (!"png".equalsIgnoreCase(format) && !"jpeg".equalsIgnoreCase(format)) {
                    throw new ResponseStatusException(BAD_REQUEST, "仅支持 PNG 或 JPEG");
                }
                if ((long) reader.getWidth(0) * reader.getHeight(0) > 12_000_000) {
                    throw new ResponseStatusException(BAD_REQUEST, "图片超过 1200 万像素");
                }
                image = reader.read(0);
            } catch (IIOException | EOFException error) {
                throw new ResponseStatusException(BAD_REQUEST, "图片损坏或不完整", error);
            } finally {
                reader.dispose();
            }

            String suffix = "png".equalsIgnoreCase(format) ? ".png" : ".jpg";
            String name = "/blogs/" + UserHolder.getUser().getId() + "/" + UUID.randomUUID() + suffix;
            Path target = path(name);
            Files.createDirectories(target.getParent());
            try (var output = Files.newOutputStream(target, java.nio.file.StandardOpenOption.CREATE_NEW)) {
                if (!ImageIO.write(image, format, output)) throw new IOException("缺少图片编码器");
            }
            return name;
        }
    }

    private Path path(String name) {
        var match = IMAGE.matcher(name);
        if (!match.matches()) throw new ResponseStatusException(BAD_REQUEST, "图片路径无效");
        if (!match.group(1).equals(UserHolder.getUser().getId().toString())) {
            throw new ResponseStatusException(FORBIDDEN, "无权操作该图片");
        }
        Path target = root.resolve(name.substring(1));
        if (Files.isSymbolicLink(root.resolve("blogs")) || Files.isSymbolicLink(target.getParent())
                || Files.isSymbolicLink(target)) {
            throw new ResponseStatusException(FORBIDDEN, "不允许符号链接");
        }
        return target;
    }

    @Override
    public void requireOwned(String name) {
        if (!Files.isRegularFile(path(name))) throw new ResponseStatusException(BAD_REQUEST, "图片不存在");
    }

    @Override
    public void delete(String name) throws IOException {
        Files.deleteIfExists(path(name));
    }
}