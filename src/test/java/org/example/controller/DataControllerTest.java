package org.example.controller;

import org.example.model.DataRecord;
import org.example.scheduler.PollingSessionManager;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DataController.class)
class DataControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PollingSessionManager manager;

    @Test
    void shouldReturnAllData() throws IOException {
        List<DataRecord> records = List.of(
                new DataRecord(
                        "open-meteo",
                        "temperature",
                        "15",
                        "C",
                        "2026-12-03T12:00:00"
                ),
                new DataRecord(
                        "open-library",
                        "book",
                        "The Hobbit",
                        "",
                        "2026-12-03T12:00:00"
                )
        );

        when(manager.readData(null)).thenReturn(records);

        assertDoesNotThrow(() ->
                mockMvc.perform(get("/data"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.length()").value(2))
                        .andExpect(jsonPath("$[0].source")
                                .value("open-meteo"))
                        .andExpect(jsonPath("$[1].source")
                                .value("open-library"))
        );

        verify(manager).readData(null);
    }

    @Test
    void shouldFilterDataBySource() throws IOException {
        List<DataRecord> records = List.of(
                new DataRecord(
                        "open-meteo",
                        "temperature",
                        "15",
                        "C",
                        "2026-12-03T12:00:00"
                )
        );

        when(manager.readData("open-meteo"))
                .thenReturn(records);

        assertDoesNotThrow(() ->
                mockMvc.perform(
                                get("/data")
                                        .param("source", "open-meteo")
                        )
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.length()").value(1))
                        .andExpect(jsonPath("$[0].source")
                                .value("open-meteo"))
        );

        verify(manager).readData("open-meteo");
    }

    @Test
    void shouldRejectBlankSource() {
        assertDoesNotThrow(() ->
                mockMvc.perform(
                                get("/data")
                                        .param("source", "")
                        )
                        .andExpect(status().isBadRequest())
        );

        verifyNoInteractions(manager);
    }

    @Test
    void shouldReturnServerErrorWhenReadingFails()
            throws IOException {

        when(manager.readData(null))
                .thenThrow(new IOException(
                        "Cannot read storage file"
                ));

        assertDoesNotThrow(() ->
                mockMvc.perform(get("/data"))
                        .andExpect(status()
                                .isInternalServerError())
        );

        verify(manager).readData(null);
    }

    @Test
    void shouldReturnEmptyListWhenNoDataExists()
            throws IOException {

        when(manager.readData(null))
                .thenReturn(List.of());

        assertDoesNotThrow(() ->
                mockMvc.perform(get("/data"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.length()").value(0))
        );

        verify(manager).readData(null);
    }
}
