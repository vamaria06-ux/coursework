
package org.example.scheduler;

import org.example.model.DataRecord;
import org.example.model.PollRequest;
import org.example.registry.SourceRegistry;
import org.example.source.DataSource;
import org.example.storage.DataStorage;
import org.example.storage.StorageCoordinator;
import org.example.storage.WriteMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PollingSchedulerTest {

    private ScheduledExecutorService executor;
    private SourceRegistry registry;
    private DataSource source;
    private DataStorage storage;
    private StorageCoordinator coordinator;
    private PollingScheduler scheduler;

    private PollRequest request;

    @BeforeEach
    void setUp() {
        executor = mock(ScheduledExecutorService.class);
        registry = mock(SourceRegistry.class);
        source = mock(DataSource.class);
        storage = mock(DataStorage.class);
        coordinator = mock(StorageCoordinator.class);

        scheduler = new PollingScheduler(
                executor,
                registry,
                storage,
                coordinator
        );

        request = new PollRequest(
                "open-meteo",
                Map.of(
                        "latitude", "59.93",
                        "longitude", "30.31"
                )
        );

        when(registry.getSource("open-meteo"))
                .thenReturn(source);

        when(source.getName()).thenReturn("open-meteo");
    }

    @Test
    void shouldScheduleWithFixedDelay() {
        scheduler.schedule(request, 5);

        verify(executor).scheduleWithFixedDelay(
                any(Runnable.class),
                eq(0L),
                eq(5L),
                eq(TimeUnit.SECONDS)
        );
    }

    @Test
    void shouldContinueAfterIOException()
            throws IOException, InterruptedException {

        DataRecord record = mock(DataRecord.class);

        when(source.fetch(request.parameters()))
                .thenThrow(new IOException("API unavailable"))
                .thenReturn(List.of(record));

        scheduler.schedule(request, 5);

        ArgumentCaptor<Runnable> captor =
                ArgumentCaptor.forClass(Runnable.class);

        verify(executor).scheduleWithFixedDelay(
                captor.capture(),
                eq(0L),
                eq(5L),
                eq(TimeUnit.SECONDS)
        );

        Runnable task = captor.getValue();

        task.run();
        task.run();

        verify(source, times(2))
                .fetch(request.parameters());

        verify(coordinator).save(
                storage,
                List.of(record),
                WriteMode.APPEND
        );
    }

    @Test
    void shouldRejectInvalidInterval() {
        assertThrows(
                IllegalArgumentException.class,
                () -> scheduler.schedule(request, -1)
        );

        verifyNoInteractions(executor, registry);
    }

    @Test
    void shouldSaveToSessionStorage()
            throws IOException, InterruptedException {

        DataStorage sessionStorage =
                mock(DataStorage.class);

        DataRecord record =
                mock(DataRecord.class);

        when(source.fetch(request.parameters()))
                .thenReturn(List.of(record));

        scheduler.schedule(
                request,
                10,
                sessionStorage,
                () -> true,
                () -> {}
        );

        ArgumentCaptor<Runnable> captor =
                ArgumentCaptor.forClass(Runnable.class);

        verify(executor).scheduleWithFixedDelay(
                captor.capture(),
                eq(0L),
                eq(10L),
                eq(TimeUnit.SECONDS)
        );

        captor.getValue().run();

        verify(coordinator).save(
                sessionStorage,
                List.of(record),
                WriteMode.APPEND
        );

        verify(coordinator, never()).save(
                eq(storage),
                anyList(),
                any(WriteMode.class)
        );
    }

}
