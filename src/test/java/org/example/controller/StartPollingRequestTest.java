
package org.example.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.model.StartPollingRequest;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class StartPollingRequestTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void shouldReadEmptyRequest() throws IOException {
        StartPollingRequest request = mapper.readValue(
                "{}",
                StartPollingRequest.class
        );

        assertNull(request.n());
        assertNull(request.t());
        assertNull(request.format());
        assertNull(request.file());
        assertNull(request.mode());
        assertNull(request.sources());
    }

    @Test
    void shouldReadCustomParameters() throws IOException {
        String json = """
                {
                  "n": 2,
                  "t": 10,
                  "format": "csv",
                  "mode": "append",
                  "sources": [
                    {
                      "name": "open-library",
                      "requests": [
                        {
                          "parameters": {
                            "q": "the hobbit"
                          }
                        }
                      ]
                    }
                  ]
                }
                """;

        StartPollingRequest request = mapper.readValue(
                json,
                StartPollingRequest.class
        );

        assertEquals(2, request.n());
        assertEquals(10L, request.t());
        assertEquals("csv", request.format());
        assertEquals("append", request.mode());

        assertEquals(
                "open-library",
                request.sources().getFirst().name()
        );

        assertEquals(
                "the hobbit",
                request.sources().getFirst()
                        .requests().getFirst()
                        .parameters().get("q")
        );
    }
}
