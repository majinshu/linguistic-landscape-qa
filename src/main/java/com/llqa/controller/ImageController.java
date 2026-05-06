package com.llqa.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/**
 * 按路径提供图片。若路径无扩展名（如 /uploads/row_1），则尝试常见扩展名（.png, .jpg, .jpeg, .gif），便于数据库只存 /uploads/row_1 时也能显示图片。
 */
@RestController
public class ImageController {

    private static final List<String> IMAGE_EXTENSIONS = List.of(".png", ".jpg", ".jpeg", ".gif", ".webp", ".bmp");

    @Value("${lingvis.upload-dir:./uploads}")
    private String uploadDir;

    @GetMapping("/uploads/{*path}")
    public ResponseEntity<Resource> serveImage(@PathVariable(required = false) String path) {
        if (path == null || path.startsWith(".")) {
            return ResponseEntity.notFound().build();
        }
        String relative = path.replace("..", "").replaceAll("^/+", "");
        Path base = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path file = base.resolve(relative).normalize();
        if (!file.startsWith(base)) {
            return ResponseEntity.notFound().build();
        }
        if (Files.isRegularFile(file)) {
            Resource res = new FileSystemResource(file);
            String contentType = probeContentType(file);
            if (contentType == null) contentType = "application/octet-stream";
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .body(res);
        }
        // 无扩展名时尝试常见图片扩展名
        if (!relative.contains(".")) {
            for (String ext : IMAGE_EXTENSIONS) {
                Path withExt = base.resolve(relative + ext).normalize();
                if (Files.isRegularFile(withExt) && withExt.startsWith(base)) {
                    Resource res = new FileSystemResource(withExt);
                    String contentType = probeContentType(withExt);
                    if (contentType == null) contentType = "application/octet-stream";
                    return ResponseEntity.ok()
                            .contentType(MediaType.parseMediaType(contentType))
                            .body(res);
                }
            }
        }
        return ResponseEntity.notFound().build();
    }

    private static String probeContentType(Path path) {
        try {
            String t = Files.probeContentType(path);
            if (t != null) return t;
        } catch (Exception ignored) {}
        String name = path.getFileName().toString().toLowerCase();
        if (name.endsWith(".png")) return "image/png";
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) return "image/jpeg";
        if (name.endsWith(".gif")) return "image/gif";
        if (name.endsWith(".webp")) return "image/webp";
        if (name.endsWith(".bmp")) return "image/bmp";
        return "application/octet-stream";
    }
}
