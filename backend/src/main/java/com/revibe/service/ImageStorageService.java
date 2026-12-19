package com.revibe.service;

import com.revibe.exception.BadRequestException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Saves uploaded product images into the uploads/ folder. We never trust the file name or the content type
 * sent by the browser: the real file signature (first bytes) decides the type, and the saved name is random.
 */
@Service
public class ImageStorageService {

    private static final int MAX_FILES = 8;
    private final Path uploadDir;

    public ImageStorageService(@Value("${app.upload.dir}") String dir) throws IOException {
        this.uploadDir = Paths.get(dir).toAbsolutePath().normalize();
        Files.createDirectories(uploadDir);
    }

    public List<String> store(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw new BadRequestException("Please choose at least one image.");
        }
        if (files.size() > MAX_FILES) {
            throw new BadRequestException("You can upload up to " + MAX_FILES + " images at a time.");
        }
        List<String> urls = new ArrayList<>();
        for (MultipartFile file : files) {
            urls.add(storeOne(file));
        }
        return urls;
    }

    private String storeOne(MultipartFile file) {
        if (file.isEmpty()) {
            throw new BadRequestException("One of the files is empty.");
        }
        try (InputStream in = file.getInputStream()) {
            byte[] head = in.readNBytes(12);
            String ext = detectExtension(head);
            if (ext == null) {
                throw new BadRequestException("Only JPG, PNG, WEBP or GIF images are allowed.");
            }
            String name = UUID.randomUUID() + "." + ext;
            Path target = uploadDir.resolve(name).normalize();
            if (!target.startsWith(uploadDir)) {
                throw new BadRequestException("Invalid file name.");
            }
            // re-open the stream because we consumed the first bytes
            try (InputStream full = file.getInputStream()) {
                Files.copy(full, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return "/uploads/" + name;
        } catch (IOException e) {
            throw new BadRequestException("Could not read the uploaded file.");
        }
    }

    private String detectExtension(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') {
            return "png";
        }
        if (b.length >= 6 && b[0] == 'G' && b[1] == 'I' && b[2] == 'F' && b[3] == '8') {
            return "gif";
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return "webp";
        }
        return null;
    }
}
