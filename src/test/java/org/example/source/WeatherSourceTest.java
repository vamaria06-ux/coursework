package org.example.source;

import org.example.http.ApiHttpClient;
import org.example.mapper.WeatherMapper;
import org.example.model.DataRecord;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WeatherSourceTest {

    private ApiHttpClient apiClient;
    private WeatherMapper mapper;
    private WeatherSource source;

    @BeforeEach
    void setUp() {
        apiClient = mock(ApiHttpClient.class);
        mapper = mock(WeatherMapper.class);

        source = new WeatherSource(apiClient, mapper);
    }

    @Test
    void shouldReturnCorrectSourceName() {
        assertEquals("open-meteo", source.getName());
    }

    @Test
    void shouldFetchWeather()
            throws IOException, InterruptedException {

        Map<String, String> parameters = Map.of(
                "latitude", "59.93",
                "longitude", "30.31"
        );

        String url = "https://api.open-meteo.com/v1/forecast"
                + "?latitude=59.93"
                + "&longitude=30.31"
                + "&current=temperature_2m";

        String json = """
                {
                  "current": {
                    "temperature_2m": 5.7
                  }
                }
                """;

        DataRecord record = new DataRecord(
                "open-meteo",
                "temperature_2m",
                "5.7",
                "°C",
                "2026-12-03T12:00"
        );

        when(apiClient.get(url)).thenReturn(json);
        when(mapper.map(json)).thenReturn(record);

        List<DataRecord> result = source.fetch(parameters);

        assertEquals(List.of(record), result);

        verify(apiClient).get(url);
        verify(mapper).map(json);
    }

    @Test
    void shouldRejectMissingCoordinates() {
        assertThrows(
                IllegalArgumentException.class,
                () -> source.fetch(
                        Map.of("latitude", "59.93")
                )
        );

        verifyNoInteractions(apiClient, mapper);
    }


    @Test
    void shouldEncodeCoordinates()
            throws IOException, InterruptedException {

        String url = "https://api.open-meteo.com/v1/forecast"
                + "?latitude=59.93"
                + "&longitude=30%2B31"
                + "&current=temperature_2m";

        String json = "{}";

        DataRecord record = new DataRecord(
                "open-meteo",
                "temperature_2m",
                "5.7",
                "°C",
                "2026-12-03T12:00"
        );

        when(apiClient.get(url)).thenReturn(json);
        when(mapper.map(json)).thenReturn(record);

        List<DataRecord> result = source.fetch(Map.of(
                "latitude", "59.93",
                "longitude", "30+31"
        ));

        assertEquals(List.of(record), result);

        verify(apiClient).get(url);
        verify(mapper).map(json);
    }


    @Test
    void shouldPropagateHttpError()
            throws IOException, InterruptedException {

        when(apiClient.get(anyString()))
                .thenThrow(new IOException("HTTP error: 500"));

        IOException exception = assertThrows(
                IOException.class,
                () -> source.fetch(Map.of(
                        "latitude", "59.93",
                        "longitude", "30.31"
                ))
        );

        assertEquals(
                "HTTP error: 500",
                exception.getMessage()
        );

        verifyNoInteractions(mapper);
    }
}
