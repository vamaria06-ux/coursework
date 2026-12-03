
package org.example.controller;

import java.util.List;
import java.util.Map;

public record StartPollingRequest(
        Integer n,
        Long t,
        String format,
        String file,
        String mode,
        List<SourceRequest> sources
) {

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
