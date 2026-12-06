
package org.example.config;

import org.example.model.PollRequest;
import org.example.model.StartPollingRequest;
import org.example.storage.WriteMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PollingSettingsResolverTest {

    private PollingSettingsResolver resolver;

    @BeforeEach
    void setUp() {
        AggregatorProperties defaults =
                new AggregatorProperties(
                        3,
                        5,
                        new AggregatorProperties.Storage(
                                "json",
                                "data/results.json",
                                "append"
                        ),
                        List.of(

                                new AggregatorProperties.Source(
                                        "open-meteo",
                                        List.of(
                                                new AggregatorProperties.Request(
                                                        Map.of(
                                                                "latitude", "59.93",
                                                                "longitude", "30.31"
                                                        )
                                                ),
                                                new AggregatorProperties.Request(
                                                        Map.of(
                                                                "latitude", "55.75",
                                                                "longitude", "37.62"
                                                        )
                                                )
                                        )
                                ),

                                new AggregatorProperties.Source(
                                        "open-library",
                                        List.of(
                                                defaultRequest(
                                                        "q", "harry potter"),
                                                defaultRequest(
                                                        "q", "the hobbit")
                                        )
                                ),
                                new AggregatorProperties.Source(
                                        "rick-morty",
                                        List.of(
                                                defaultRequest(
                                                        "name", "rick"),
                                                defaultRequest(
                                                        "name", "morty")
                                        )
                                )
                        )
                );

        resolver = new PollingSettingsResolver(defaults);
    }

    private AggregatorProperties.Request defaultRequest(
            String key,
            String value) {

        return new AggregatorProperties.Request(
                Map.of(key, value)
        );
    }

    private StartPollingRequest request(
            Integer n,
            Long t,
            String format,
            String file,
            String mode,
            List<StartPollingRequest.SourceRequest> sources) {

        return new StartPollingRequest(
                n, t, format, file, mode, sources
        );
    }

    @Test
    void shouldUseDefaultsForEmptyRequest() {
        PollingSettingsResolver.ResolvedSettings settings =
                resolver.resolve(
                        request(null, null, null, null, null, null)
                );

        assertEquals(3, settings.n());
        assertEquals(5L, settings.t());
        assertEquals("json", settings.format());
        assertEquals("data/results.json", settings.file());
        assertEquals(WriteMode.APPEND, settings.mode());

        assertEquals(6, settings.requests().size());
    }

    @Test
    void shouldOverrideSelectedSettings() {
        StartPollingRequest input = request(
                2,
                10L,
                "csv",
                "data/custom.csv",
                "overwrite",
                null
        );

        PollingSettingsResolver.ResolvedSettings settings =
                resolver.resolve(input);

        assertEquals(2, settings.n());
        assertEquals(10L, settings.t());
        assertEquals("csv", settings.format());
        assertEquals("data/custom.csv", settings.file());
        assertEquals(WriteMode.OVERWRITE, settings.mode());

        assertEquals(6, settings.requests().size());
    }

    @Test
    void shouldReplaceSourceParameters() {
        StartPollingRequest.SourceRequest source =
                new StartPollingRequest.SourceRequest(
                        "open-library",
                        List.of(
                                new StartPollingRequest.ParameterRequest(
                                        Map.of("q", "dune")
                                )
                        )
                );

        StartPollingRequest input = request(
                null, null, null, null, null,
                List.of(source)
        );

        PollingSettingsResolver.ResolvedSettings settings =
                resolver.resolve(input);

        List<PollRequest> bookRequests =
                settings.requests().stream()
                        .filter(r ->
                                r.sourceName().equals("open-library"))
                        .toList();

        assertEquals(1, bookRequests.size());
        assertEquals(
                "dune",
                bookRequests.getFirst().parameters().get("q")
        );

        assertEquals(5, settings.requests().size());
    }

    @Test
    void shouldRejectInvalidThreadCount() {
        StartPollingRequest input = request(
                -1, null, null, null, null, null
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> resolver.resolve(input)
        );
    }

    @Test
    void shouldRejectInvalidInterval() {
        StartPollingRequest input = request(
                null, -1L, null, null, null, null
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> resolver.resolve(input)
        );
    }

    @Test
    void shouldRejectInvalidFormat() {
        StartPollingRequest input = request(
                null, null, "xml", null, null, null
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> resolver.resolve(input)
        );

        assertEquals(
                "Unsupported storage format",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectUnknownSource() {
        StartPollingRequest.SourceRequest source =
                new StartPollingRequest.SourceRequest(
                        "unknown-api",
                        List.of(
                                new StartPollingRequest.ParameterRequest(
                                        Map.of("id", "1")
                                )
                        )
                );

        StartPollingRequest input = request(
                null, null, null, null, null,
                List.of(source)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> resolver.resolve(input)
        );
    }

    @Test
    void shouldRejectWeatherWithoutLongitude() {
        assertInvalidSourceParameters(
                "open-meteo",
                Map.of("latitude", "59.93")
        );
    }

    @Test
    void shouldRejectBookWithoutQuery() {
        assertInvalidSourceParameters(
                "open-library",
                Map.of("wrong", "value")
        );
    }

    @Test
    void shouldRejectCharacterWithoutName() {
        assertInvalidSourceParameters(
                "rick-morty",
                Map.of("status", "Alive")
        );
    }

    private void assertInvalidSourceParameters(
            String sourceName,
            Map<String, String> parameters) {

        StartPollingRequest input = new StartPollingRequest(
                null,
                null,
                null,
                null,
                null,
                List.of(
                        new StartPollingRequest.SourceRequest(
                                sourceName,
                                List.of(
                                        new StartPollingRequest.ParameterRequest(
                                                parameters
                                        )
                                )
                        )
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> resolver.resolve(input)
        );
    }

    @Test
    void shouldSelectOneApi() {
        StartPollingRequest input = new StartPollingRequest(
                null, null, null, null, null, null,
                List.of("open-meteo")
        );

        var settings = resolver.resolve(input);

        assertEquals(2, settings.requests().size());

        assertTrue(settings.requests().stream()
                .allMatch(r -> r.sourceName().equals("open-meteo")));
    }

    @Test
    void shouldSelectMultipleApis() {
        StartPollingRequest input = new StartPollingRequest(
                null, null, null, null, null, null,
                List.of("open-meteo", "open-library")
        );

        var settings = resolver.resolve(input);

        assertEquals(4, settings.requests().size());

        assertTrue(settings.requests().stream()
                .noneMatch(r -> r.sourceName().equals("rick-morty")));
    }

    @Test
    void shouldRejectUnknownApiSelection() {
        StartPollingRequest input = new StartPollingRequest(
                null, null, null, null, null, null,
                List.of("unknown-api")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> resolver.resolve(input)
        );
    }

    @Test
    void shouldUseAllApisWhenSelectionIsNull() {
        StartPollingRequest input = new StartPollingRequest(
                null, null, null, null, null, null,
                null
        );

        var settings = resolver.resolve(input);

        assertEquals(6, settings.requests().size());

        assertEquals(3, settings.requests().stream()
                .map(PollRequest::sourceName)
                .distinct()
                .count());
    }

    @Test
    void shouldUseCustomCoordinatesForSelectedApi() {
        StartPollingRequest.SourceRequest source =
                new StartPollingRequest.SourceRequest(
                        "open-meteo",
                        List.of(
                                new StartPollingRequest.ParameterRequest(
                                        Map.of(
                                                "latitude", "55.75",
                                                "longitude", "37.62"
                                        )
                                )
                        )
                );

        StartPollingRequest input = new StartPollingRequest(
                null, null, null, null, null,
                List.of(source),
                List.of("open-meteo")
        );

        var settings = resolver.resolve(input);

        assertEquals(1, settings.requests().size());
        assertEquals("open-meteo",
                settings.requests().getFirst().sourceName());
        assertEquals("55.75",
                settings.requests().getFirst()
                        .parameters().get("latitude"));
    }
}
