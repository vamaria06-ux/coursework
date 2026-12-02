
package org.example.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;
import java.util.Map;

@ConfigurationProperties(prefix = "aggregator")
public record AggregatorProperties(
        int threadCount,
        long intervalSeconds,
        Storage storage,
        List<Source> sources
) {

    public record Storage(
            String format,
            String file,
            String mode
    ) {
    }

    public record Source(
            String name,
            List<Request> requests
    ) {
    }

    public record Request(
            Map<String, String> parameters
    ) {
    }
}
