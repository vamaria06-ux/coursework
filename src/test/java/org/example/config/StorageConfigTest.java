package org.example.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.storage.CsvStorage;
import org.example.storage.DataStorage;
import org.example.storage.JsonStorage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StorageConfigTest {

    private final StorageConfig config =
            new StorageConfig(new ObjectMapper());

    @Test
    void shouldCreateJsonStorage() {
        DataStorage storage =
                config.createStorage("json", "data/test.json");

        assertInstanceOf(JsonStorage.class, storage);
    }

    @Test
    void shouldCreateCsvStorage() {
        DataStorage storage =
                config.createStorage("csv", "data/test.csv");

        assertInstanceOf(CsvStorage.class, storage);
    }

    @Test
    void shouldRejectUnknownFormat() {
        assertThrows(
                IllegalArgumentException.class,
                () -> config.createStorage("xml", "data/test.xml")
        );
    }

    @Test
    void shouldRejectEmptyFilePath() {
        assertThrows(
                IllegalArgumentException.class,
                () -> config.createStorage("json", "")
        );
    }
}
