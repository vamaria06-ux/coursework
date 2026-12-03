package org.example.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.model.DataRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class WeatherMapperTest {

    private WeatherMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new WeatherMapper(new ObjectMapper());
    }

    @Test
    void shouldMapWeatherData() throws IOException {
        String json = """
                {
                  "current": {
                    "time": "2026-12-03T12:00",
                    "temperature_2m": 5.7
                  },
                  "current_units": {
                    "temperature_2m": "°C"
                  }
                }
                """;

        DataRecord result = mapper.map(json);

        assertEquals("open-meteo", result.source());
        assertEquals("temperature_2m", result.name());
        assertEquals("5.7", result.value());
        assertEquals("°C", result.unit());
        assertEquals(
                "2026-12-03T12:00",
                result.timestamp()
        );
    }

    @Test
    void shouldMapNegativeTemperature() throws IOException {
        String json = """
                {
                  "current": {
                    "time": "2026-12-03T08:00",
                    "temperature_2m": -12.5
                  },
                  "current_units": {
                    "temperature_2m": "°C"
                  }
                }
                """;

        DataRecord result = mapper.map(json);

        assertEquals("-12.5", result.value());
    }

    @Test
    void shouldRejectMissingCurrent() {
        String json = """
                {
                  "current_units": {
                    "temperature_2m": "°C"
                  }
                }
                """;

        assertThrows(
                IllegalArgumentException.class,
                () -> mapper.map(json)
        );
    }

    @Test
    void shouldRejectMissingTemperature() {
        String json = """
                {
                  "current": {
                    "time": "2026-12-03T12:00"
                  },
                  "current_units": {
                    "temperature_2m": "°C"
                  }
                }
                """;

        assertThrows(
                IllegalArgumentException.class,
                () -> mapper.map(json)
        );
    }

    @Test
    void shouldRejectInvalidJson() {
        assertThrows(
                IOException.class,
                () -> mapper.map("{invalid json")
        );
    }
}
