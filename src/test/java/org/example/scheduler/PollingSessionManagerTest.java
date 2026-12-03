
package org.example.scheduler;

import org.example.config.AggregatorProperties;
import org.example.model.PollRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledFuture;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PollingSessionManagerTest {

    private PollingScheduler scheduler;
    private PollingSessionManager manager;
    private List<ScheduledFuture<?>> futures;

    @BeforeEach
    void setUp() {
        scheduler = mock(PollingScheduler.class);
        futures = new ArrayList<>();

        for (int i = 0; i < 6; i++) {
            futures.add(mock(ScheduledFuture.class));
        }

        AggregatorProperties properties =
                createProperties();

        manager = new PollingSessionManager(
                scheduler,
                properties
        );


        doReturn(
                futures.get(0),
                futures.get(1),
                futures.get(2),
                futures.get(3),
                futures.get(4),
                futures.get(5)
        ).when(scheduler).schedule(
                any(PollRequest.class),
                eq(5L),
                any(BooleanSupplier.class),
                any(Runnable.class)
        );
    }

    private AggregatorProperties createProperties() {
        return new AggregatorProperties(
                3,
                5,
                new AggregatorProperties.Storage(
                        "json",
                        "data/test.json",
                        "append"
                ),
                List.of(
                        new AggregatorProperties.Source(
                                "open-meteo",
                                List.of(
                                        request("latitude", "59.93"),
                                        request("latitude", "55.75")
                                )
                        ),
                        new AggregatorProperties.Source(
                                "open-library",
                                List.of(
                                        request("q", "harry potter"),
                                        request("q", "the hobbit")
                                )
                        ),
                        new AggregatorProperties.Source(
                                "rick-morty",
                                List.of(
                                        request("name", "rick"),
                                        request("name", "morty")
                                )
                        )
                )
        );
    }

    private AggregatorProperties.Request request(
            String key,
            String value) {

        return new AggregatorProperties.Request(
                Map.of(key, value)
        );
    }

    @Test
    void shouldStartAllConfiguredTasks() {
        manager.start();

        assertTrue(manager.isRunning());
        assertEquals(6, manager.getTaskCount());

        verify(scheduler, times(6)).schedule(
                any(PollRequest.class),
                eq(5L),
                any(BooleanSupplier.class),
                any(Runnable.class)
        );
    }

    @Test
    void shouldRejectRepeatedStart() {
        manager.start();

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                manager::start
        );

        assertEquals(
                "Polling is already running",
                exception.getMessage()
        );

        verify(scheduler, times(6)).schedule(
                any(PollRequest.class),
                eq(5L),
                any(BooleanSupplier.class),
                any(Runnable.class)
        );
    }

    @Test
    void shouldStopAllTasks() {
        manager.start();
        manager.stop();

        assertFalse(manager.isRunning());
        assertEquals(0, manager.getTaskCount());

        for (ScheduledFuture<?> future : futures) {
            verify(future).cancel(false);
        }
    }

    @Test
    void shouldCancelTasksWhenStartFails() {
        reset(scheduler);


        doReturn(futures.get(0), futures.get(1))
                .doThrow(new IllegalArgumentException(
                        "Unknown source"
                ))
                .when(scheduler)
                .schedule(
                        any(PollRequest.class),
                        eq(5L),
                        any(BooleanSupplier.class),
                        any(Runnable.class)
                );


        assertThrows(
                IllegalArgumentException.class,
                manager::start
        );

        assertFalse(manager.isRunning());
        assertEquals(0, manager.getTaskCount());

        verify(futures.get(0)).cancel(false);
        verify(futures.get(1)).cancel(false);
    }
}
