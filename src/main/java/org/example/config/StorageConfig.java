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

    @Bean
    public DataStorage dataStorage(
            @Value("${aggregator.storage.format}") String format,
            @Value("${aggregator.storage.file}") String file,
            ObjectMapper objectMapper) {
        Path path = Path.of(file);

        return switch (format.toLowerCase()) {
            case "json" -> new JsonStorage(path, objectMapper);
            case "csv" -> new CsvStorage(path);
            default ->  throw new IllegalArgumentException(
                    "Unsupported storage format: " + format
            );
        };
    }
}
