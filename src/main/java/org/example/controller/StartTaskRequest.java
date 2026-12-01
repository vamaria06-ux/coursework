package org.example.controller;

import java.util.Map;

public record StartTaskRequest(
        String sourceName,
        Map<String, String> parameters,
        long intervalSeconds
) {
}
