
package org.example.config;

import org.example.model.PollRequest;
import org.example.model.StartPollingRequest;
import org.example.storage.WriteMode;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class PollingSettingsResolver {

    private final AggregatorProperties defaults;

    public PollingSettingsResolver(AggregatorProperties defaults) {
        this.defaults = defaults;
    }

    public record ResolvedSettings(
            int n,
            long t,
            String format,
            String file,
            WriteMode mode,
            List<PollRequest> requests
    ) {
    }

    public ResolvedSettings resolve(StartPollingRequest request) {
        if (request == null) {
            request = new StartPollingRequest(
                    null, null, null, null, null, null, null
            );
        }

        int n = request.n() != null
                ? request.n()
                : defaults.threadCount();

        long t = request.t() != null
                ? request.t()
                : defaults.intervalSeconds();

        String format = request.format() != null
                ? request.format()
                : defaults.storage().format();

        String file = request.file() != null
                ? request.file()
                : defaults.storage().file();

        String mode = request.mode() != null
                ? request.mode()
                : defaults.storage().mode();

        if (n < 1 || t < 0) {
            throw new IllegalArgumentException(
                    "n and t must be positive"
            );
        }

        if (format == null ||
                (!format.equalsIgnoreCase("json")
                        && !format.equalsIgnoreCase("csv"))) {
            throw new IllegalArgumentException(
                    "Unsupported storage format"
            );
        }

        if (file == null || file.isBlank()) {
            throw new IllegalArgumentException(
                    "Storage file is required"
            );
        }

        WriteMode writeMode;

        try {
            writeMode = WriteMode.valueOf(
                    mode.toUpperCase(Locale.ROOT)
            );
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IllegalArgumentException(
                    "Unsupported write mode", e
            );
        }

        Map<String, List<Map<String, String>>> sources =
                new LinkedHashMap<>();

        for (AggregatorProperties.Source source
                : defaults.sources()) {

            List<Map<String, String>> parameters =
                    new ArrayList<>();

            for (AggregatorProperties.Request item
                    : source.requests()) {
                parameters.add(item.parameters());
            }

            sources.put(source.name(), parameters);
        }

        if (request.sources() != null) {
            if (request.sources().isEmpty()) {
                throw new IllegalArgumentException(
                        "Sources must not be empty"
                );
            }

            for (StartPollingRequest.SourceRequest source
                    : request.sources()) {

                if (source == null ||
                        !sources.containsKey(source.name()) ||
                        source.requests() == null ||
                        source.requests().isEmpty()) {
                    throw new IllegalArgumentException(
                            "Invalid source configuration"
                    );
                }

                List<Map<String, String>> parameters =
                        new ArrayList<>();

                for (StartPollingRequest.ParameterRequest item
                        : source.requests()) {

                    if (item == null ||
                            item.parameters() == null ||
                            item.parameters().isEmpty()) {
                        throw new IllegalArgumentException(
                                "Invalid request parameters"
                        );
                    }

                    parameters.add(item.parameters());
                }

                sources.put(source.name(), parameters);
            }
        }

        if (request.apis() != null) {
            List<String> apis = request.apis();

            if (apis.isEmpty()
                    || apis.stream().anyMatch(
                    api -> api == null || !sources.containsKey(api))) {
                throw new IllegalArgumentException(
                        "Invalid API selection"
                );
            }

            sources.keySet().retainAll(apis);
        }

        List<PollRequest> requests = new ArrayList<>();

        for (Map.Entry<String, List<Map<String, String>>> entry
                : sources.entrySet()) {

            for (Map<String, String> parameters : entry.getValue()) {
                validateParameters(entry.getKey(), parameters);

                requests.add(
                        new PollRequest(entry.getKey(), parameters)
                );
            }
        }


        return new ResolvedSettings(
                n,
                t,
                format.toLowerCase(Locale.ROOT),
                file,
                writeMode,
                List.copyOf(requests)
        );
    }

    private void validateParameters(
            String source,
            Map<String, String> parameters) {

        switch (source) {
            case "open-meteo" -> {
                requireParameter(parameters, "latitude");
                requireParameter(parameters, "longitude");
            }
            case "open-library" ->
                    requireParameter(parameters, "q");

            case "rick-morty" ->
                    requireParameter(parameters, "name");

            default -> throw new IllegalArgumentException(
                    "Unknown source: " + source
            );
        }
    }

    private void requireParameter(
            Map<String, String> parameters,
            String name) {

        if (parameters == null ||
                parameters.get(name) == null ||
                parameters.get(name).isBlank()) {

            throw new IllegalArgumentException(
                    "Required parameter is missing: " + name
            );
        }
    }

}
