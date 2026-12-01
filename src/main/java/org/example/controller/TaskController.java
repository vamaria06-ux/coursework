package org.example.controller;

import org.example.model.PollRequest;
import org.example.scheduler.PollingTaskManager;
import org.example.scheduler.TaskStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
@RestController
@RequestMapping("/api/tasks")
public class TaskController {
    private final PollingTaskManager manager;

    public TaskController(PollingTaskManager manager) {
        this.manager = manager;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> start(
            @RequestBody StartTaskRequest request) {
        if (request.sourceName() == null ||
            request.sourceName().isBlank() ||
            request.parameters() == null ||
            request.intervalSeconds() < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid task parameters"
            );
        }

        try {
            PollRequest pollRequest = new PollRequest(
                    request.sourceName(),
                    request.parameters()
            );
            String id = manager.start(
                    pollRequest,
                    request.intervalSeconds()
            );
            return Map.of("id", id);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage(),
                    e
            );
        }
    }

    @GetMapping
    public Map<String, TaskStatus> getAll() {
        return manager.getAllStatuses();
    }

    @GetMapping("/{id}")
    public Map<String, TaskStatus> getStatus(
            @PathVariable String id) {
        try {
            return Map.of("status", manager.getStatus(id));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    e.getMessage(),
                    e
            );
        }
    }

    @DeleteMapping("/{id}")
    public Map<String, TaskStatus> stop(@PathVariable String id) {
        try {
            manager.getStatus(id);
            manager.stop(id);

            return Map.of("status", manager.getStatus(id));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    e.getMessage(),
                    e
            );
        }
    }
}
