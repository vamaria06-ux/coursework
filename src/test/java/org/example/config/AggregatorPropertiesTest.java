
package org.example.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class AggregatorPropertiesTest {

    @Autowired
    private AggregatorProperties properties;

    @Test
    void shouldLoadDefaultConfiguration() {
        assertEquals(3, properties.threadCount());
        assertEquals(5, properties.intervalSeconds());

        assertEquals("json", properties.storage().format());
        assertEquals("append", properties.storage().mode());

        assertEquals(3, properties.sources().size());

        for (AggregatorProperties.Source source : properties.sources()) {
            assertNotNull(source.name());
            assertEquals(2, source.requests().size());

            for (AggregatorProperties.Request request : source.requests()) {
                assertFalse(request.parameters().isEmpty());
            }
        }
    }
}
