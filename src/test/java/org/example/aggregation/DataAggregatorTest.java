package org.example.aggregation;

import org.example.model.DataRecord;
import org.example.model.PollRequest;
import org.example.registry.SourceRegistry;

import org.example.source.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DataAggregatorTest {

    private SourceRegistry registry;
    private DataAggregator aggregator;

    @BeforeEach
    void setUp() {
        registry = mock(SourceRegistry.class);
        aggregator = new DataAggregator(registry);
    }

    @Test
    void shouldAggregateOneSource()
            throws IOException, InterruptedException {

        DataSource source = mock(DataSource.class);

        PollRequest request = new PollRequest(
                "open-meteo",
                Map.of(
                        "latitude", "59.93",
                        "longitude", "30.31"
                )
        );

        DataRecord record = new DataRecord(
                "open-meteo",
                "temperature",
                "15",
                "C",
                "2026-12-03T12:00:00"
        );

        when(registry.getSource("open-meteo"))
                .thenReturn(source);

        when(source.fetch(request.parameters()))
                .thenReturn(List.of(record));

        List<DataRecord> result =
                aggregator.aggregate(List.of(request));

        assertEquals(1, result.size());
        assertEquals(record, result.getFirst());

        verify(registry).getSource("open-meteo");
        verify(source).fetch(request.parameters());
    }

    @Test
    void shouldCombineRecordsFromMultipleSources()
            throws IOException, InterruptedException {

        DataSource weatherSource = mock(DataSource.class);
        DataSource bookSource = mock(DataSource.class);

        PollRequest weatherRequest = new PollRequest(
                "open-meteo",
                Map.of("latitude", "59.93")
        );

        PollRequest bookRequest = new PollRequest(
                "open-library",
                Map.of("q", "the hobbit")
        );

        DataRecord weatherRecord = new DataRecord(
                "open-meteo",
                "temperature",
                "15",
                "C",
                "2026-12-03T12:00:00"
        );

        DataRecord bookRecord = new DataRecord(
                "open-library",
                "title",
                "The Hobbit",
                "",
                "2026-12-03T12:00:00"
        );

        when(registry.getSource("open-meteo"))
                .thenReturn(weatherSource);

        when(registry.getSource("open-library"))
                .thenReturn(bookSource);

        when(weatherSource.fetch(weatherRequest.parameters()))
                .thenReturn(List.of(weatherRecord));

        when(bookSource.fetch(bookRequest.parameters()))
                .thenReturn(List.of(bookRecord));

        List<DataRecord> result = aggregator.aggregate(
                List.of(weatherRequest, bookRequest)
        );

        assertEquals(
                List.of(weatherRecord, bookRecord),
                result
        );

        verify(weatherSource).fetch(weatherRequest.parameters());
        verify(bookSource).fetch(bookRequest.parameters());
    }

    @Test
    void shouldReturnEmptyListForNoRequests()
            throws IOException, InterruptedException {

        List<DataRecord> result =
                aggregator.aggregate(List.of());

        assertTrue(result.isEmpty());

        verifyNoInteractions(registry);
    }

    @Test
    void shouldPropagateIOException()
            throws IOException, InterruptedException {

        DataSource source = mock(DataSource.class);

        PollRequest request = new PollRequest(
                "open-meteo",
                Map.of("latitude", "59.93")
        );

        when(registry.getSource("open-meteo"))
                .thenReturn(source);

        when(source.fetch(request.parameters()))
                .thenThrow(new IOException("API unavailable"));

        IOException exception = assertThrows(
                IOException.class,
                () -> aggregator.aggregate(List.of(request))
        );

        assertEquals("API unavailable", exception.getMessage());

        verify(source).fetch(request.parameters());
    }
}
