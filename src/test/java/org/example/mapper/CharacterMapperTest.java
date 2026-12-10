package org.example.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.model.DataRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CharacterMapperTest {

    private CharacterMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new CharacterMapper(new ObjectMapper());
    }

    @Test
    void shouldMapCharacterWithAllFields()
            throws IOException {

        String json = """
                {
                  "results": [
                    {
                      "name": "Rick Sanchez",
                      "status": "Alive",
                      "species": "Human",
                      "origin": {
                        "name": "Earth (C-137)"
                      }
                    }
                  ]
                }
                """;

        List<DataRecord> result = mapper.map(json);

        assertEquals(1, result.size());

        DataRecord record = result.getFirst();

        assertEquals("rick-morty", record.source());
        assertEquals("Rick Sanchez", record.name());
        assertEquals("Alive", record.value());
        assertEquals(
                "Human; origin =Earth (C-137)",
                record.unit()
        );

        assertDoesNotThrow(
                () -> Instant.parse(record.timestamp())
        );
    }

    @Test
    void shouldMapMultipleCharacters()
            throws IOException {

        String json = """
                {
                  "results": [
                    {
                      "name": "Rick",
                      "status": "Alive",
                      "species": "Human",
                      "origin": {
                        "name": "Earth"
                      }
                    },
                    {
                      "name": "Morty",
                      "status": "Alive",
                      "species": "Human",
                      "origin": {
                        "name": "Earth"
                      }
                    }
                  ]
                }
                """;

        List<DataRecord> result = mapper.map(json);

        assertEquals(2, result.size());
        assertEquals("Rick", result.get(0).name());
        assertEquals("Morty", result.get(1).name());
    }

    @Test
    void shouldUseUnknownForMissingFields()
            throws IOException {

        String json = """
                {
                  "results": [
                    {}
                  ]
                }
                """;

        List<DataRecord> result = mapper.map(json);

        assertEquals(1, result.size());

        DataRecord record = result.get(0);

        assertEquals("Unknown", record.name());
        assertEquals("Unknown", record.value());
        assertEquals(
                "Unknown; origin =Unknown",
                record.unit()
        );
    }

    @Test
    void shouldReturnEmptyListForEmptyResults()
            throws IOException {

        String json = """
                {
                  "results": []
                }
                """;

        List<DataRecord> result = mapper.map(json);

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldRejectResultsThatIsNotArray() {
        String json = """
                {
                  "results": "invalid"
                }
                """;

        IOException exception = assertThrows(
                IOException.class,
                () -> mapper.map(json)
        );

        assertEquals(
                "Field 'results' must be an array",
                exception.getMessage()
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
