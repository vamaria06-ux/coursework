
package org.example.controller;

import org.example.config.AggregatorProperties;
import org.example.scheduler.PollingSessionManager;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

@WebMvcTest(PollingController.class)
class PollingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PollingSessionManager manager;

    @MockitoBean
    private AggregatorProperties properties;

    @Test
    void shouldStartPolling() {
        when(manager.isRunning()).thenReturn(true);
        when(manager.getTaskCount()).thenReturn(6);

        when(properties.threadCount()).thenReturn(3);
        when(properties.intervalSeconds()).thenReturn(5L);
        when(properties.sources()).thenReturn(createSources());
        when(manager.getState())
                .thenReturn(PollingSessionManager.State.RUNNING);

        assertDoesNotThrow(() ->
                mockMvc.perform(post("/polling/start"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.running").value(true))
                        .andExpect(jsonPath("$.activeTasks").value(6))
                        .andExpect(jsonPath("$.n").value(3))
                        .andExpect(jsonPath("$.t").value(5))
        );

        verify(manager).start();
    }

    @Test
    void shouldReturnConflictWhenAlreadyRunning() {
        doThrow(new IllegalStateException(
                "Polling is already running"
        )).when(manager).start();

        assertDoesNotThrow(() ->
                mockMvc.perform(post("/polling/start"))
                        .andExpect(status().isConflict())
        );
    }

    @Test
    void shouldStopPolling() {
        when(manager.isRunning()).thenReturn(false);
        when(manager.getTaskCount()).thenReturn(0);

        when(properties.threadCount()).thenReturn(3);
        when(properties.intervalSeconds()).thenReturn(5L);
        when(manager.getState())
                .thenReturn(PollingSessionManager.State.STOPPED);

        assertDoesNotThrow(() ->
                mockMvc.perform(post("/polling/stop"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.running").value(false))
                        .andExpect(jsonPath("$.activeTasks").value(0))
        );

        verify(manager).stop();
    }

    @Test
    void shouldReturnPollingStatus() {
        when(manager.isRunning()).thenReturn(true);
        when(manager.getTaskCount()).thenReturn(6);

        when(properties.threadCount()).thenReturn(3);
        when(properties.intervalSeconds()).thenReturn(5L);
        when(properties.sources()).thenReturn(createSources());
        when(manager.getState())
                .thenReturn(PollingSessionManager.State.RUNNING);

        assertDoesNotThrow(() ->
                mockMvc.perform(get("/polling/status"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.running").value(true))
                        .andExpect(jsonPath("$.activeSources.length()").value(3))
                        .andExpect(jsonPath("$.n").value(3))
                        .andExpect(jsonPath("$.t").value(5))
        );
    }

    private List<AggregatorProperties.Source> createSources() {
        return List.of(
                new AggregatorProperties.Source(
                        "open-meteo", List.of()
                ),
                new AggregatorProperties.Source(
                        "open-library", List.of()
                ),
                new AggregatorProperties.Source(
                        "rick-morty", List.of()
                )
        );
    }


    @Test
    void shouldReturnStoppingStatus() {
        when(manager.getState())
                .thenReturn(PollingSessionManager.State.STOPPING);

        when(manager.getTaskCount()).thenReturn(0);
        when(manager.getActivePolls()).thenReturn(2);

        when(properties.threadCount()).thenReturn(3);
        when(properties.intervalSeconds()).thenReturn(5L);
        when(properties.sources()).thenReturn(createSources());

        assertDoesNotThrow(() ->
                mockMvc.perform(get("/polling/status"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.state").value("STOPPING"))
                        .andExpect(jsonPath("$.running").value(false))
                        .andExpect(jsonPath("$.activeTasks").value(0))
                        .andExpect(jsonPath("$.activePolls").value(2))
                        .andExpect(jsonPath("$.activeSources.length()").value(3))
        );
    }
}
