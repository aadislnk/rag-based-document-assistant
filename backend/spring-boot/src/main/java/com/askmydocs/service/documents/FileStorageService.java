
package com.askmydocs.service.documents;

import com.askmydocs.exceptions.FileStorageException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;

@Service
public class FileStorageService {

    private final Path storageDirectory;
    private final long maxFileSize;

    public FileStorageService(
            @Value("${app.storage.location}") String storageLocation,
            @Value("${app.storage.max-file-size}") DataSize maxFileSize
    ) {
        this.storageDirectory = Path.of(storageLocation)
                .toAbsolutePath()
                .normalize();

        this.maxFileSize = maxFileSize.toBytes();

        try {
            Files.createDirectories(this.storageDirectory);
        } catch (IOException e) {
            throw new FileStorageException(
                    "Could not initialize file storage directory.", e
            );
        }
    }

    public String store(MultipartFile file) {

        validateFile(file);

        String storageFilename =
                UUID.randomUUID() + ".pdf";

        Path targetPath = storageDirectory
                .resolve(storageFilename)
                .normalize();


        if (!targetPath.startsWith(storageDirectory)) {
            throw new FileStorageException("Invalid storage path.");
        }

        try (InputStream inputStream = file.getInputStream()) {

            Files.copy(inputStream, targetPath);

            return storageFilename;

        } catch (IOException e) {

            try {
                Files.deleteIfExists(targetPath);
            } catch (IOException ignored) {

            }

            throw new FileStorageException(
                    "Could not store the uploaded PDF.", e
            );
        }
    }

    public void delete(String storageFilename) {
        Path filePath = resolveStoragePath(storageFilename);

        try {
            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            throw new FileStorageException(
                    "Could not delete the stored PDF.", e
            );
        }
    }

    public byte[] read(String storageFilename) {
        Path filePath = resolveStoragePath(storageFilename);

        if (!Files.isRegularFile(filePath, LinkOption.NOFOLLOW_LINKS)) {
            throw new FileStorageException("Stored PDF is unavailable.");
        }

        try {
            return Files.readAllBytes(filePath);
        } catch (IOException e) {
            throw new FileStorageException(
                    "Could not read the stored PDF.", e
            );
        }
    }

    private Path resolveStoragePath(String storageFilename) {
        if (storageFilename == null ||
                !storageFilename.matches("^[a-fA-F0-9-]{36}\\.pdf$")) {
            throw new FileStorageException("Invalid storage filename.");
        }

        Path filePath = storageDirectory
                .resolve(storageFilename)
                .normalize();

        if (!filePath.startsWith(storageDirectory)) {
            throw new FileStorageException("Invalid storage path.");
        }

        return filePath;
    }

    private void validateFile(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new FileStorageException("Uploaded file is empty.");
        }

        if (file.getSize() > maxFileSize) {
            throw new FileStorageException(
                    "File exceeds the maximum allowed size."
            );
        }

        String originalFilename = file.getOriginalFilename();

        if (originalFilename == null ||
                !originalFilename.toLowerCase(Locale.ROOT).endsWith(".pdf")) {

            throw new FileStorageException(
                    "Only PDF files are allowed."
            );
        }

        try (InputStream inputStream = file.getInputStream()) {

            byte[] signature = inputStream.readNBytes(5);

            if (!new String(signature,
                    java.nio.charset.StandardCharsets.US_ASCII)
                    .equals("%PDF-")) {

                throw new FileStorageException(
                        "Uploaded file is not a valid PDF."
                );
            }

        } catch (IOException e) {
            throw new FileStorageException(
                    "Could not validate the uploaded PDF.", e
            );
        }
    }
}

