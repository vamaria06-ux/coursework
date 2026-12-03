package org.example.controller;

import org.example.config.AggregatorProperties;
import org.example.config.PollingSettingsResolver;
import org.example.model.PollRequest;
import org.example.model.StartPollingRequest;
import org.example.scheduler.PollingSessionManager;
import org.example.storage.WriteMode;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PollingController.class)
class PollingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PollingSessionManager manager;

    @MockitoBean
    private PollingSettingsResolver resolver;

    private PollingSettingsResolver.ResolvedSettings createSettings() {
        return new PollingSettingsResolver.ResolvedSettings(
                3,
                5,
                "json",
                "data/polling-results.json",
                WriteMode.APPEND,
                List.of(
                        new PollRequest(
                                "open-meteo",
                                Map.of("latitude", "59.93")
                        )
                )
        );
    }

    @Test
    void shouldStartPolling() {
        PollingSettingsResolver.ResolvedSettings settings =
                createSettings();

        when(resolver.resolve(
                nullable(StartPollingRequest.class)
        )).thenReturn(settings);

        when(manager.getState())
                .thenReturn(PollingSessionManager.State.RUNNING);

        when(manager.getTaskCount()).thenReturn(1);
        when(manager.getCurrentN()).thenReturn(3);
        when(manager.getCurrentT()).thenReturn(5L);
        when(manager.getCurrentSources())
                .thenReturn(List.of("open-meteo"));

        assertDoesNotThrow(() ->
                mockMvc.perform(post("/polling/start"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.state").value("RUNNING"))
                        .andExpect(jsonPath("$.running").value(true))
                        .andExpect(jsonPath("$.activeTasks").value(1))
                        .andExpect(jsonPath("$.n").value(3))
                        .andExpect(jsonPath("$.t").value(5))
        );

        verify(manager).start(settings);
    }

    @Test
    void shouldReturnConflictWhenAlreadyRunning() {
        PollingSettingsResolver.ResolvedSettings settings =
                createSettings();

        when(resolver.resolve(
                nullable(StartPollingRequest.class)
        )).thenReturn(settings);

        doThrow(new IllegalStateException(
                "Polling is already running"
        )).when(manager).start(settings);

        assertDoesNotThrow(() ->
                mockMvc.perform(post("/polling/start"))
                        .andExpect(status().isConflict())
        );

        verify(manager).start(settings);
        verify(manager, never()).getState();
    }

    @Test
    void shouldStopPolling() {
        when(manager.getState())
                .thenReturn(PollingSessionManager.State.STOPPED);

        when(manager.getTaskCount()).thenReturn(0);
        when(manager.getActivePolls()).thenReturn(0);
        when(manager.getCurrentN()).thenReturn(3);
        when(manager.getCurrentT()).thenReturn(5L);
        when(manager.getCurrentSources()).thenReturn(List.of());

        assertDoesNotThrow(() ->
                mockMvc.perform(post("/polling/stop"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.state").value("STOPPED"))
                        .andExpect(jsonPath("$.running").value(false))
                        .andExpect(jsonPath("$.activeTasks").value(0))
                        .andExpect(jsonPath("$.activePolls").value(0))
        );

        verify(manager).stop();
    }

    @Test
    void shouldReturnPollingStatus() {
        when(manager.getState())
                .thenReturn(PollingSessionManager.State.RUNNING);

        when(manager.getTaskCount()).thenReturn(6);
        when(manager.getActivePolls()).thenReturn(2);
        when(manager.getCurrentN()).thenReturn(3);
        when(manager.getCurrentT()).thenReturn(5L);
        when(manager.getCurrentSources()).thenReturn(
                List.of(
                        "open-meteo",
                        "open-library",
                        "rick-morty"
                )
        );

        assertDoesNotThrow(() ->
                mockMvc.perform(get("/polling/status"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.state").value("RUNNING"))
                        .andExpect(jsonPath("$.running").value(true))
                        .andExpect(jsonPath("$.activeTasks").value(6))
                        .andExpect(jsonPath("$.activePolls").value(2))
                        .andExpect(jsonPath("$.activeSources.length()").value(3))
                        .andExpect(jsonPath("$.n").value(3))
                        .andExpect(jsonPath("$.t").value(5))
        );
    }

    @Test
    void shouldReturnStoppingStatus() {
        when(manager.getState())
                .thenReturn(PollingSessionManager.State.STOPPING);

        when(manager.getTaskCount()).thenReturn(0);
        when(manager.getActivePolls()).thenReturn(2);
        when(manager.getCurrentN()).thenReturn(3);
        when(manager.getCurrentT()).thenReturn(5L);
        when(manager.getCurrentSources()).thenReturn(
                List.of(
                        "open-meteo",
                        "open-library",
                        "rick-morty"
                )
        );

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

    @Test
    void shouldRejectInvalidParameters() {
        when(resolver.resolve(any()))
                .thenThrow(new IllegalArgumentException(
                        "n and t must be positive"
                ));

        assertDoesNotThrow(() ->
                mockMvc.perform(
                                post("/polling/start")
                                        .contentType("application/json")
                                        .content("""
                                                {
                                                  "n": 0,
                                                  "t": 5
                                                }
                                                """)
                        )
                        .andExpect(status().isBadRequest())
        );

        verify(manager, never()).start(
                any(PollingSettingsResolver.ResolvedSettings.class)
        );
    }

    @Test
    void shouldAcceptCustomCsvStorage() {
        PollingSettingsResolver.ResolvedSettings settings =
                new PollingSettingsResolver.ResolvedSettings(
                        2,
                        10,
                        "csv",
                        "data/custom.csv",
                        WriteMode.OVERWRITE,
                        List.of(
                                new PollRequest(
                                        "open-meteo",
                                        Map.of("latitude", "59.93")
                                )
                        )
                );

        when(resolver.resolve(
                any(StartPollingRequest.class)
        )).thenReturn(settings);

        when(manager.getState())
                .thenReturn(PollingSessionManager.State.RUNNING);

        when(manager.getCurrentN()).thenReturn(2);
        when(manager.getCurrentT()).thenReturn(10L);
        when(manager.getCurrentSources())
                .thenReturn(List.of("open-meteo"));

        assertDoesNotThrow(() ->
                mockMvc.perform(
                                post("/polling/start")
                                        .contentType("application/json")
                                        .content("""
                                    {
                                      "n": 2,
                                      "t": 10,
                                      "format": "csv",
                                      "file": "data/custom.csv",
                                      "mode": "overwrite"
                                    }
                                    """)
                        )
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.n").value(2))
                        .andExpect(jsonPath("$.t").value(10))
        );

        verify(manager).start(settings);
    }

}
