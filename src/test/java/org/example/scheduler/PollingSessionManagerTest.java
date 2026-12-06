package org.example.scheduler;

import org.example.config.AggregatorProperties;
import org.example.config.PollingSettingsResolver;
import org.example.config.StorageConfig;
import org.example.model.PollRequest;
import org.example.storage.DataStorage;
import org.example.storage.StorageCoordinator;
import org.example.storage.WriteMode;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.function.BooleanSupplier;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PollingSessionManagerTest {

    private PollingScheduler scheduler;
    private PollingSessionManager manager;
    private List<ScheduledFuture<?>> futures;
    private ScheduledThreadPoolExecutor executor;
    private StorageConfig storageConfig;
    private StorageCoordinator coordinator;
    private DataStorage sessionStorage;

    @BeforeEach
    void setUp() {
        scheduler = mock(PollingScheduler.class);
        executor = mock(ScheduledThreadPoolExecutor.class);
        storageConfig = mock(StorageConfig.class);
        coordinator = mock(StorageCoordinator.class);
        sessionStorage = mock(DataStorage.class);

        futures = new ArrayList<>();

        for (int i = 0; i < 6; i++) {
            futures.add(mock(ScheduledFuture.class));
        }

        when(storageConfig.createStorage(
                anyString(),
                anyString()
        )).thenReturn(sessionStorage);

        AggregatorProperties properties = createProperties();

        manager = new PollingSessionManager(
                scheduler,
                properties,
                executor,
                storageConfig,
                coordinator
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
                eq(sessionStorage),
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
        assertEquals(
                PollingSessionManager.State.RUNNING,
                manager.getState()
        );
        assertEquals(6, manager.getTaskCount());

        verify(executor).setCorePoolSize(3);

        verify(scheduler, times(6)).schedule(
                any(PollRequest.class),
                eq(5L),
                eq(sessionStorage),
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
                eq(sessionStorage),
                any(BooleanSupplier.class),
                any(Runnable.class)
        );
    }

    @Test
    void shouldStopAllTasks() {
        manager.start();
        manager.stop();

        assertFalse(manager.isRunning());
        assertEquals(
                PollingSessionManager.State.STOPPED,
                manager.getState()
        );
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
                        eq(sessionStorage),
                        any(BooleanSupplier.class),
                        any(Runnable.class)
                );

        assertThrows(
                IllegalArgumentException.class,
                manager::start
        );

        assertFalse(manager.isRunning());
        assertEquals(
                PollingSessionManager.State.STOPPED,
                manager.getState()
        );
        assertEquals(0, manager.getTaskCount());

        verify(futures.get(0)).cancel(false);
        verify(futures.get(1)).cancel(false);
    }

    @Test
    void shouldUseCustomThreadCountAndInterval() {
        PollingSettingsResolver.ResolvedSettings settings =
                new PollingSettingsResolver.ResolvedSettings(
                        2,
                        10,
                        "json",
                        "data/test.json",
                        WriteMode.APPEND,
                        List.of(
                                new PollRequest(
                                        "open-meteo",
                                        Map.of("latitude", "59.93")
                                )
                        )
                );

        ScheduledFuture<?> future =
                mock(ScheduledFuture.class);

        doReturn(future).when(scheduler).schedule(
                any(PollRequest.class),
                eq(10L),
                eq(sessionStorage),
                any(BooleanSupplier.class),
                any(Runnable.class)
        );

        manager.start(settings);

        verify(executor).setCorePoolSize(2);

        verify(scheduler).schedule(
                any(PollRequest.class),
                eq(10L),
                eq(sessionStorage),
                any(BooleanSupplier.class),
                any(Runnable.class)
        );

        assertEquals(
                PollingSessionManager.State.RUNNING,
                manager.getState()
        );

        assertEquals(2, manager.getCurrentN());
        assertEquals(10L, manager.getCurrentT());
        assertEquals(1, manager.getTaskCount());

        manager.stop();

        verify(future).cancel(false);
    }

    @Test
    void shouldOverwriteStorageOnlyOnce() throws IOException {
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

        ScheduledFuture<?> future =
                mock(ScheduledFuture.class);

        doReturn(future).when(scheduler).schedule(
                any(PollRequest.class),
                eq(10L),
                eq(sessionStorage),
                any(BooleanSupplier.class),
                any(Runnable.class)
        );

        manager.start(settings);

        verify(storageConfig).createStorage(
                "csv",
                "data/custom.csv"
        );

        verify(coordinator, times(1)).save(
                sessionStorage,
                List.of(),
                WriteMode.OVERWRITE
        );

        verify(scheduler).schedule(
                any(PollRequest.class),
                eq(10L),
                eq(sessionStorage),
                any(BooleanSupplier.class),
                any(Runnable.class)
        );

        manager.stop();

        verify(future).cancel(false);
    }

    @Test
    void shouldShutdownExecutorGracefully()
            throws InterruptedException {

        when(executor.awaitTermination(
                30, TimeUnit.SECONDS
        )).thenReturn(true);

        manager.start();

        manager.shutdownGracefully();

        assertEquals(
                PollingSessionManager.State.STOPPED,
                manager.getState()
        );

        assertEquals(0, manager.getTaskCount());

        for (ScheduledFuture<?> future : futures) {
            verify(future).cancel(false);
        }

        verify(executor).shutdown();

        verify(executor).awaitTermination(
                30, TimeUnit.SECONDS
        );

        verify(executor, never()).shutdownNow();
    }

    @Test
    void shouldRemoveDuplicatesWhenIntervalPositive() {
        PollRequest request = new PollRequest(
                "open-meteo",
                Map.of("latitude", "59.93", "longitude", "30.31")
        );

        var settings = new PollingSettingsResolver.ResolvedSettings(
                2, 10, "json", "data/test.json",
                WriteMode.APPEND,
                List.of(request, request)
        );

        doReturn(futures.getFirst()).when(scheduler).schedule(
                any(PollRequest.class),
                eq(10L),
                eq(sessionStorage),
                any(BooleanSupplier.class),
                any(Runnable.class)
        );

        manager.start(settings);

        assertEquals(1, manager.getTaskCount());

        verify(scheduler, times(1)).schedule(
                eq(request),
                eq(10L),
                eq(sessionStorage),
                any(BooleanSupplier.class),
                any(Runnable.class)
        );
    }

    @Test
    void shouldKeepDuplicatesWhenIntervalZero() {
        PollRequest request = new PollRequest(
                "open-meteo",
                Map.of("latitude", "59.93", "longitude", "30.31")
        );

        var settings = new PollingSettingsResolver.ResolvedSettings(
                2, 0, "json", "data/test.json",
                WriteMode.APPEND,
                List.of(request, request)
        );

        doReturn(futures.get(0), futures.get(1))
                .when(scheduler).schedule(
                        any(PollRequest.class),
                        eq(0L),
                        eq(sessionStorage),
                        any(BooleanSupplier.class),
                        any(Runnable.class)
                );

        manager.start(settings);

        assertEquals(2, manager.getTaskCount());

        verify(scheduler, times(2)).schedule(
                eq(request),
                eq(0L),
                eq(sessionStorage),
                any(BooleanSupplier.class),
                any(Runnable.class)
        );
    }

}
