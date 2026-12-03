package org.example.controller;

import org.example.config.AggregatorProperties;
import org.example.scheduler.PollingSessionManager;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/polling")
public class PollingController {

    private final PollingSessionManager manager;
    private final AggregatorProperties properties;

    public PollingController(
            PollingSessionManager manager,
            AggregatorProperties properties) {

        this.manager = manager;
        this.properties = properties;
    }

    @PostMapping("/start")
    public StatusResponse start() {
        try {
            manager.start();
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    e.getMessage(),
                    e
            );
        }

        return status();
    }

    @PostMapping("/stop")
    public StatusResponse stop() {
        manager.stop();
        return status();
    }

    @GetMapping("/status")
    public StatusResponse status() {
        PollingSessionManager.State state = manager.getState();

        boolean running =
                state == PollingSessionManager.State.RUNNING;

        List<String> activeSources =
                state != PollingSessionManager.State.STOPPED
                        ? properties.sources().stream()
                        .map(AggregatorProperties.Source::name)
                        .distinct()
                        .toList()
                        : List.of();

        return new StatusResponse(
                state.name(),
                running,
                manager.getTaskCount(),
                manager.getActivePolls(),
                activeSources,
                properties.threadCount(),
                properties.intervalSeconds()
        );
    }


    public record StatusResponse(
            String state,
            boolean running,
            int activeTasks,
            int activePolls,
            List<String> activeSources,
            int n,
            long t
    ) {
    }
}
