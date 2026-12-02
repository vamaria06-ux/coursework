
package org.example.controller;

import org.example.model.PollRequest;
import org.example.scheduler.PollingTaskManager;
import org.example.scheduler.TaskStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TaskController.class)
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PollingTaskManager manager;

    @Test
    void shouldStartTask() {
        when(manager.start(any(PollRequest.class), eq(5L)))
                .thenReturn("task-123");

        String json = """
                {
                    "sourceName": "open-meteo",
                    "parameters": {
                        "latitude": "59.93",
                        "longitude": "30.31"
                    },
                    "intervalSeconds": 5
                }
                """;

        assertDoesNotThrow(() -> mockMvc.perform(
                        post("/api/tasks")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("task-123")));

        verify(manager).start(any(PollRequest.class), eq(5L));
    }

    @Test
    void shouldRejectInvalidInterval() {
        String json = """
                {
                    "sourceName": "open-meteo",
                    "parameters": {},
                    "intervalSeconds": 0
                }
                """;

        assertDoesNotThrow(() -> mockMvc.perform(
                        post("/api/tasks")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json))
                .andExpect(status().isBadRequest()));

        verifyNoInteractions(manager);
    }

    @Test
    void shouldReturnAllTasks() {
        when(manager.getAllStatuses()).thenReturn(
                Map.of("task-123", TaskStatus.RUNNING)
        );

        assertDoesNotThrow(() -> mockMvc.perform(
                        get("/api/tasks"))
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$['task-123']").value("RUNNING")
                ));
    }

    @Test
    void shouldReturnNotFoundForUnknownTask() {
        when(manager.getStatus("unknown"))
                .thenThrow(new IllegalArgumentException(
                        "Task not found: unknown"
                ));

        assertDoesNotThrow(() -> mockMvc.perform(
                        get("/api/tasks/unknown"))
                .andExpect(status().isNotFound()));
    }

    @Test
    void shouldStopTask() {
        when(manager.getStatus("task-123"))
                .thenReturn(TaskStatus.RUNNING, TaskStatus.STOPPED);

        when(manager.stop("task-123")).thenReturn(true);

        assertDoesNotThrow(() -> mockMvc.perform(
                        delete("/api/tasks/task-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("STOPPED")));

        verify(manager).stop("task-123");
    }
}
