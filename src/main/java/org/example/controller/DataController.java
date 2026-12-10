package org.example.controller;

import org.example.model.DataRecord;
import org.example.scheduler.PollingSessionManager;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;

@RestController
public class DataController {

    private final PollingSessionManager manager;

    public DataController(PollingSessionManager manager) {
        this.manager = manager;
    }

    @GetMapping("/data")
    public List<DataRecord> getData(
            @RequestParam(required = false) String source) {

        if (source != null && source.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Source must not be blank"
            );
        }

        try {
            return manager.readData(source);
        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to read stored data",
                    e
            );
        }
    }
}
