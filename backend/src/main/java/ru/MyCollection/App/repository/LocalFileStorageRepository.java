package ru.MyCollection.App.repository;


import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Repository;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.UUID;


@Repository
@Transactional
public class LocalFileStorageRepository {
    private final Path uploadDirectory;

    public LocalFileStorageRepository(
            @Value("${app.upload.dir}") String uploadDir
    ) {
        this.uploadDirectory = Paths.get(uploadDir)
                .toAbsolutePath()
                .normalize();
        try {
            Files.createDirectories(uploadDirectory);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Не удалось создать директорию для файлов", e
            );
        }
    }

    public String save(MultipartFile file) throws IOException {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Файл пустой");
        }

        String originalFilename = file.getOriginalFilename();

        String extension = "";

        if (originalFilename != null) {
            String cleanName = originalFilename.replace("\\", "/");
            int dotIndex = cleanName.lastIndexOf('.');

            if (dotIndex >= 0) {
                extension = cleanName.substring(dotIndex)
                        .toLowerCase(Locale.ROOT);
            }
        }

        String storedFilename = UUID.randomUUID() + extension;

        Path destination = uploadDirectory
                .resolve(storedFilename)
                .normalize();

        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, destination);
        }

        return storedFilename;
    }

    public void delete(String filename) throws IOException {
        Path filePath = uploadDirectory.resolve(filename).normalize();
        if (!filePath.startsWith(uploadDirectory) || filePath.equals(uploadDirectory)) {
            throw new IllegalArgumentException("Invalid file path");
        }
        Files.deleteIfExists(filePath);
    }

    public Resource load(String filename) throws IOException {

        Path filePath = uploadDirectory
                .resolve(filename)
                .normalize();

        if (!filePath.startsWith(uploadDirectory)) {
            throw new IllegalArgumentException("Некорректный путь к файлу");
        }

        Resource resource = new UrlResource(filePath.toUri());

        if (!resource.exists() || !resource.isReadable()) {
            throw new IOException("Файл не найден");
        }

        return resource;
    }

    public String getContentType(String filename) throws IOException {

        Path filePath = uploadDirectory.resolve(filename).normalize();

        String contentType = Files.probeContentType(filePath);

        return contentType != null
                ? contentType
                : "application/octet-stream";
    }

}
