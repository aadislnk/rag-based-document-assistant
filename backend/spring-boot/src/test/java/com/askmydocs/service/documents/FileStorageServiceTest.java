package com.askmydocs.service.documents;

import com.askmydocs.exceptions.FileStorageException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.util.unit.DataSize;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FileStorageServiceTest {

    private static final String STORAGE_FILENAME =
            "550e8400-e29b-41d4-a716-446655440000.pdf";

    @TempDir
    Path storageDirectory;

    @Test
    void readsStoredPdfByInternalStorageFilename() throws Exception {
        byte[] pdf = "%PDF-test".getBytes();
        Files.write(storageDirectory.resolve(STORAGE_FILENAME), pdf);
        FileStorageService fileStorageService = new FileStorageService(
                storageDirectory.toString(),
                DataSize.ofMegabytes(20)
        );

        assertArrayEquals(pdf, fileStorageService.read(STORAGE_FILENAME));
    }

    @Test
    void rejectsPathsThatAreNotGeneratedStorageFilenames() {
        FileStorageService fileStorageService = new FileStorageService(
                storageDirectory.toString(),
                DataSize.ofMegabytes(20)
        );

        assertThrows(
                FileStorageException.class,
                () -> fileStorageService.read("..\\outside.pdf")
        );
    }
}
