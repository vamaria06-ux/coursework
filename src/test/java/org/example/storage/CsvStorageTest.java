
package org.example.storage;

import org.example.model.DataRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CsvStorageTest {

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
        Path file = tempDir.resolve("results.csv");
        CsvStorage storage = new CsvStorage(file);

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
        Path file = tempDir.resolve("results.csv");
        CsvStorage storage = new CsvStorage(file);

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
    void shouldThrowIOExceptionForInvalidHeaders()
            throws IOException {

        Path file = tempDir.resolve("broken.csv");

        Files.writeString(
                file,
                """
                        wrong,name,value,unit,timestamp
                        open-meteo,temperature,10,C,2026-12-01
                        """
        );

        CsvStorage storage = new CsvStorage(file);

        IOException exception = assertThrows(
                IOException.class,
                storage::readAll
        );

        assertEquals(
                "Invalid CSV headers",
                exception.getMessage()
        );
    }

    @Test
    void shouldReturnEmptyListForMissingFile()
            throws IOException {

        Path file = tempDir.resolve("missing.csv");
        CsvStorage storage = new CsvStorage(file);

        assertTrue(storage.readAll().isEmpty());
    }
}
