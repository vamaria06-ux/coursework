package org.example.scheduler;

import org.example.config.AggregatorProperties;
import org.example.config.StorageConfig;
import org.example.registry.SourceRegistry;
import org.example.source.DataSource;
import org.example.storage.DataStorage;
import org.example.storage.StorageCoordinator;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.io.IOException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.*;

class PollingSessionLifecycleTest {

    @Test
    void shouldRejectRestartWhilePreviousRequestIsRunning()
            throws IOException, InterruptedException,
            ExecutionException, TimeoutException {

        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);

        DataSource source = mock(DataSource.class);
        DataStorage storage = mock(DataStorage.class);
        StorageCoordinator coordinator =
                mock(StorageCoordinator.class);
        StorageConfig storageConfig = mock(StorageConfig.class);

        when(storageConfig.createStorage(anyString(), anyString()))
                .thenReturn(storage);

        when(source.getName()).thenReturn("open-meteo");

        when(source.fetch(anyMap())).thenAnswer(invocation -> {
            started.countDown();
            release.await();
            return List.of();
        });

        SourceRegistry registry =
                new SourceRegistry(List.of(source));

        ScheduledThreadPoolExecutor executor =
                new ScheduledThreadPoolExecutor(1);

        AggregatorProperties properties =
                new AggregatorProperties(
                        1,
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
                                                new AggregatorProperties.Request(
                                                        Map.of(
                                                                "latitude",
                                                                "59.93"
                                                        )
                                                )
                                        )
                                )
                        )
                );

        PollingScheduler scheduler =
                new PollingScheduler(
                        executor,
                        registry,
                        storage,
                        coordinator
                );

        PollingSessionManager manager =
                new PollingSessionManager(
                        scheduler,
                        properties,
                        executor,
                        storageConfig,
                        coordinator
                );

        try {
            manager.start();

            assertTrue(
                    started.await(5, TimeUnit.SECONDS),
                    "Polling request did not start"
            );

            manager.stop();

            assertEquals(
                    PollingSessionManager.State.STOPPING,
                    manager.getState()
            );

            assertEquals(1, manager.getActivePolls());

            assertThrows(
                    IllegalStateException.class,
                    manager::start,
                    "Restart must be rejected while old request is active"
            );


            release.countDown();

            executor.submit(() -> {}).get(5, TimeUnit.SECONDS);

            assertEquals(
                    PollingSessionManager.State.STOPPED,
                    manager.getState()
            );

            assertEquals(0, manager.getActivePolls());

            manager.start();

            assertEquals(
                    PollingSessionManager.State.RUNNING,
                    manager.getState()
            );

            assertEquals(1, manager.getTaskCount());

            manager.stop();


        } finally {
            release.countDown();
            manager.stop();
            executor.shutdownNow();

            assertTrue(
                    executor.awaitTermination(
                            5,
                            TimeUnit.SECONDS
                    )
            );
        }
    }
}
