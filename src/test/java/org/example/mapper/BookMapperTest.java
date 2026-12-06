package org.example.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.model.DataRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BookMapperTest {

    private BookMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new BookMapper(new ObjectMapper());
    }

    @Test
    void shouldMapBookWithAllFields() throws IOException {
        String json = """
                {
                  "docs": [
                    {
                      "title": "The Hobbit",
                      "author_name": ["J. R. R. Tolkien"],
                      "first_publish_year": 1937
                    }
                  ]
                }
                """;

        List<DataRecord> result = mapper.map(json);

        assertEquals(1, result.size());

        DataRecord record = result.getFirst();

        assertEquals("open-library", record.source());
        assertEquals(
                "The Hobbit - J. R. R. Tolkien",
                record.name()
        );
        assertEquals("1937", record.value());
        assertEquals("year", record.unit());

        assertDoesNotThrow(
                () -> Instant.parse(record.timestamp())
        );
    }

    @Test
    void shouldUseUnknownForMissingFields()
            throws IOException {

        String json = """
                {
                  "docs": [
                    {}
                  ]
                }
                """;

        List<DataRecord> result = mapper.map(json);

        assertEquals(1, result.size());

        DataRecord record = result.getFirst();

        assertEquals(
                "Unknown - Unknown",
                record.name()
        );
        assertEquals("Unknown", record.value());
    }

    @Test
    void shouldReturnEmptyListForEmptyDocs()
            throws IOException {

        String json = """
                {
                  "docs": []
                }
                """;

        List<DataRecord> result = mapper.map(json);

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldRejectDocsThatIsNotArray() {
        String json = """
                {
                  "docs": "invalid"
                }
                """;

        IOException exception = assertThrows(
                IOException.class,
                () -> mapper.map(json)
        );

        assertEquals(
                "Field 'docs' must be an array",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectInvalidJson() {
        String json = "{invalid json";

        assertThrows(
                IOException.class,
                () -> mapper.map(json)
        );
    }

    @Test
    void shouldMapMultipleBooks() throws IOException {
        String json = """
                {
                  "docs": [
                    {
                      "title": "The Hobbit",
                      "author_name": ["Tolkien"],
                      "first_publish_year": 1937
                    },
                    {
                      "title": "Dune",
                      "author_name": ["Frank Herbert"],
                      "first_publish_year": 1965
                    }
                  ]
                }
                """;

        List<DataRecord> result = mapper.map(json);

        assertEquals(2, result.size());

        assertEquals(
                "The Hobbit - Tolkien",
                result.get(0).name()
        );

        assertEquals(
                "Dune - Frank Herbert",
                result.get(1).name()
        );

        assertEquals("1937", result.get(0).value());
        assertEquals("1965", result.get(1).value());
    }
}
