
package org.example.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.model.DataRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JsonStorageTest {

    @TempDir
    Path tempDir;

    private DataRecord createRecord(String name) {
        return new DataRecord(
                "open-meteo",
                name,
                "10",
                "C",
                "2026-12-01T12:00:00"
        );
    }

    @Test
    void shouldAppendRecords() throws IOException {
        Path file = tempDir.resolve("results.json");

        JsonStorage storage =
                new JsonStorage(file, new ObjectMapper());

        storage.save(
                List.of(createRecord("temperature")),
                WriteMode.OVERWRITE
        );

        storage.save(
                List.of(createRecord("humidity")),
                WriteMode.APPEND
        );

        List<DataRecord> records = storage.readAll();

        assertEquals(2, records.size());
        assertEquals("temperature", records.get(0).name());
        assertEquals("humidity", records.get(1).name());
    }

    @Test
    void shouldOverwriteRecords() throws IOException {
        Path file = tempDir.resolve("results.json");

        JsonStorage storage =
                new JsonStorage(file, new ObjectMapper());

        storage.save(
                List.of(createRecord("temperature")),
                WriteMode.OVERWRITE
        );

        storage.save(
                List.of(createRecord("humidity")),
                WriteMode.OVERWRITE
        );

        List<DataRecord> records = storage.readAll();

        assertEquals(1, records.size());
        assertEquals("humidity", records.getFirst().name());
    }

    @Test
    void shouldThrowIOExceptionForInvalidJson()
            throws IOException {

        Path file = tempDir.resolve("broken.json");

        Files.writeString(file, "{invalid json}");

        JsonStorage storage =
                new JsonStorage(file, new ObjectMapper());

        assertThrows(
                IOException.class,
                storage::readAll
        );
    }

    @Test
    void shouldReadRecordsBySource() throws IOException {
        Path file = tempDir.resolve("filtered.json");

        DataStorage storage =
                new JsonStorage(file, new ObjectMapper());

        DataRecord weather = createRecord("temperature");

        DataRecord book = new DataRecord(
                "open-library",
                "Harry Potter",
                "1",
                "book",
                "2026-12-01T12:00:00"
        );

        storage.save(
                List.of(weather, book),
                WriteMode.OVERWRITE
        );

        List<DataRecord> result =
                storage.readBySource("open-meteo");

        assertEquals(1, result.size());
        assertEquals("temperature", result.getFirst().name());
    }

    @Test
    void shouldReadAllWhenSourceIsNull() throws IOException {
        Path file = tempDir.resolve("all.json");

        DataStorage storage =
                new JsonStorage(file, new ObjectMapper());

        storage.save(
                List.of(
                        createRecord("temperature"),
                        createRecord("humidity")
                ),
                WriteMode.OVERWRITE
        );

        List<DataRecord> records = storage.readBySource(null);

        assertEquals(2, records.size());
    }
}
