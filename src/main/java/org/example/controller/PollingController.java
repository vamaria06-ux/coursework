package org.example.controller;

import org.example.scheduler.PollingSessionManager;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.example.config.PollingSettingsResolver;
import org.example.model.StartPollingRequest;
import org.example.model.DataRecord;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.IOException;
import java.util.List;


@RestController
@RequestMapping("/polling")
public class PollingController {

    private final PollingSessionManager manager;
    private final PollingSettingsResolver resolver;


    public PollingController(
            PollingSessionManager manager,
            PollingSettingsResolver resolver) {

        this.manager = manager;
        this.resolver = resolver;
    }



    @PostMapping("/start")
    public StatusResponse start(
            @RequestBody(required = false) StartPollingRequest request) {

        try {
            PollingSettingsResolver.ResolvedSettings settings =
                    resolver.resolve(request);

            manager.start(settings);

        } catch (IllegalStateException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    e.getMessage(),
                    e
            );

        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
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

        return new StatusResponse(
                state.name(),
                state == PollingSessionManager.State.RUNNING,
                manager.getTaskCount(),
                manager.getActivePolls(),
                manager.getCurrentSources(),
                manager.getCurrentN(),
                manager.getCurrentT()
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
