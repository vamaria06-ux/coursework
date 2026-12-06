package org.example.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.model.DataRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StorageOverwriteTest {

    @TempDir
    Path tempDir;

    private DataRecord createRecord(String source) {
        return new DataRecord(
                source,
                "temperature",
                "15",
                "C",
                "2026-12-03T12:00:00"
        );
    }

    private void checkOverwrite(DataStorage storage)
            throws IOException {

        DataRecord oldRecord =
                createRecord("open-meteo");

        DataRecord newRecord =
                createRecord("open-library");

        // Сначала файл содержит старые данные.
        storage.save(
                List.of(oldRecord),
                WriteMode.APPEND
        );

        assertEquals(1, storage.readAll().size());

        // Начинается новая сессия с OVERWRITE.
        storage.save(
                List.of(),
                WriteMode.OVERWRITE
        );

        assertTrue(storage.readAll().isEmpty());

        // Затем приходят новые данные.
        storage.save(
                List.of(newRecord),
                WriteMode.APPEND
        );

        List<DataRecord> result = storage.readAll();

        assertEquals(1, result.size());
        assertEquals(
                "open-library",
                result.getFirst().source()
        );

        // Старой записи больше быть не должно.
        assertFalse(result.contains(oldRecord));
    }

    @Test
    void shouldOverwriteJsonStorage()
            throws IOException {

        DataStorage storage = new JsonStorage(
                tempDir.resolve("results.json"),
                new ObjectMapper()
        );

        checkOverwrite(storage);
    }

    @Test
    void shouldOverwriteCsvStorage()
            throws IOException {

        DataStorage storage = new CsvStorage(
                tempDir.resolve("results.csv")
        );

        checkOverwrite(storage);
    }
}
