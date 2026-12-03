package org.example.source;

import org.example.http.ApiHttpClient;
import org.example.mapper.BookMapper;
import org.example.model.DataRecord;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookSourceTest {

    private ApiHttpClient apiClient;
    private BookMapper mapper;
    private BookSource source;

    @BeforeEach
    void setUp() {
        apiClient = mock(ApiHttpClient.class);
        mapper = mock(BookMapper.class);

        source = new BookSource(apiClient, mapper);
    }

    @Test
    void shouldReturnCorrectSourceName() {
        assertEquals("open-library", source.getName());
    }

    @Test
    void shouldFetchBooks()
            throws IOException, InterruptedException {

        String url = "https://openlibrary.org/search.json"
                + "?q=the+hobbit"
                + "&limit=3"
                + "&fields=key,title,author_name,"
                + "first_publish_year,edition_count";

        String json = """
                {
                  "docs": [
                    {
                      "title": "The Hobbit"
                    }
                  ]
                }
                """;

        DataRecord record = new DataRecord(
                "open-library",
                "The Hobbit",
                "1937",
                "year",
                "2026-12-03T12:00:00"
        );

        when(apiClient.get(url)).thenReturn(json);
        when(mapper.map(json)).thenReturn(List.of(record));

        List<DataRecord> result = source.fetch(
                Map.of("q", "the hobbit")
        );

        assertEquals(List.of(record), result);

        verify(apiClient).get(url);
        verify(mapper).map(json);
    }

    @Test
    void shouldRejectMissingQuery() {
        assertThrows(
                IllegalArgumentException.class,
                () -> source.fetch(Map.of())
        );

        verifyNoInteractions(apiClient, mapper);
    }

    @Test
    void shouldRejectBlankQuery() {
        assertThrows(
                IllegalArgumentException.class,
                () -> source.fetch(Map.of("q", "   "))
        );

        verifyNoInteractions(apiClient, mapper);
    }

    @Test
    void shouldPropagateHttpError()
            throws IOException, InterruptedException {

        when(apiClient.get(anyString()))
                .thenThrow(new IOException("HTTP error: 503"));

        IOException exception = assertThrows(
                IOException.class,
                () -> source.fetch(
                        Map.of("q", "the hobbit")
                )
        );

        assertEquals(
                "HTTP error: 503",
                exception.getMessage()
        );

        verifyNoInteractions(mapper);
    }
}
