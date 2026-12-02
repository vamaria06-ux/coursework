
package org.example.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.model.DataRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.io.IOException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import java.lang.InterruptedException;

import static org.junit.jupiter.api.Assertions.*;

class StorageCoordinatorTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldSaveAllRecordsFromMultipleThreads()
            throws IOException, InterruptedException,
            ExecutionException, TimeoutException {
        Path file = tempDir.resolve("results.json");

        DataStorage storage =
                new JsonStorage(file, new ObjectMapper());

        StorageCoordinator coordinator =
                new StorageCoordinator();

        ExecutorService executor =
                Executors.newFixedThreadPool(4);

        CountDownLatch start = new CountDownLatch(1);

        try {
            List<Future<?>> futures = new ArrayList<>();

            for (int i = 0; i < 10; i++) {
                int index = i;

                futures.add(executor.submit(() -> {
                    start.await();

                    DataRecord record = new DataRecord(
                            "test-source",
                            "record-" + index,
                            String.valueOf(index),
                            "unit",
                            "2026-12-01T12:00:00"
                    );

                    coordinator.save(
                            storage,
                            List.of(record),
                            WriteMode.APPEND
                    );

                    return null;
                }));
            }

            start.countDown();

            for (Future<?> future : futures) {
                future.get(10, TimeUnit.SECONDS);
            }

            List<DataRecord> records =
                    coordinator.readAll(storage);

            assertEquals(10, records.size());

            for (int i = 0; i < 10; i++) {
                String name = "record-" + i;

                assertTrue(
                        records.stream()
                                .anyMatch(r -> r.name().equals(name))
                );
            }

        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }
}
