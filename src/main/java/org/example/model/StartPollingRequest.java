
package org.example.model;

import java.util.List;
import java.util.Map;

public record StartPollingRequest(
        Integer n,
        Long t,
        String format,
        String file,
        String mode,
        List<SourceRequest> sources,
        List<String> apis
) {
    public StartPollingRequest(
            Integer n, Long t, String format,
            String file, String mode,
            List<SourceRequest> sources
    ) {
        this(n, t, format, file, mode, sources, null);
    }

    public record SourceRequest(
            String name,
            List<ParameterRequest> requests
    ) {
    }

    public record ParameterRequest(
            Map<String, String> parameters
    ) {
    }
}
