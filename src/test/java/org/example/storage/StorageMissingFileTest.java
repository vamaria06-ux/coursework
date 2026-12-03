package org.example.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class StorageMissingFileTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldReturnEmptyListForMissingJsonFile()
            throws IOException {

        Path path = tempDir.resolve("missing.json");

        DataStorage storage =
                new JsonStorage(path, new ObjectMapper());

        assertFalse(Files.exists(path));
        assertTrue(storage.readAll().isEmpty());
    }

    @Test
    void shouldReturnEmptyListForMissingCsvFile()
            throws IOException {

        Path path = tempDir.resolve("missing.csv");

        DataStorage storage = new CsvStorage(path);

        assertFalse(Files.exists(path));
        assertTrue(storage.readAll().isEmpty());
    }
}
