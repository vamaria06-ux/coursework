package org.example.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.storage.CsvStorage;
import org.example.storage.DataStorage;
import org.example.storage.JsonStorage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;
import java.util.Locale;

@Configuration
public class StorageConfig {

    private final ObjectMapper objectMapper;

    public StorageConfig(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Bean
    public DataStorage dataStorage(
            @Value("${aggregator.storage.format}") String format,
            @Value("${aggregator.storage.file}") String file) {

        return createStorage(format, file);
    }

    public DataStorage createStorage(String format, String file) {
        if (format == null || file == null || file.isBlank()) {
            throw new IllegalArgumentException(
                    "Invalid storage configuration"
            );
        }

        Path path = Path.of(file);

        return switch (format.toLowerCase(Locale.ROOT)) {
            case "json" -> new JsonStorage(path, objectMapper);
            case "csv" -> new CsvStorage(path);
            default -> throw new IllegalArgumentException(
                    "Unsupported storage format: " + format
            );
        };
    }
}
