package org.example.scheduler;

import org.example.model.DataRecord;
import org.example.model.PollRequest;
import org.example.registry.SourceRegistry;
import org.example.source.DataSource;
import org.example.storage.DataStorage;
import org.example.storage.StorageCoordinator;
import org.example.storage.WriteMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

@Service
public class PollingScheduler {

    private static final Logger logger =
            LoggerFactory.getLogger(PollingScheduler.class);

    private final ScheduledExecutorService executor;
    private final SourceRegistry registry;
    private final DataStorage storage;
    private final StorageCoordinator storageCoordinator;

    public PollingScheduler(
            ScheduledExecutorService executor,
            SourceRegistry registry,
            DataStorage storage,
            StorageCoordinator storageCoordinator) {

        this.executor = executor;
        this.registry = registry;
        this.storage = storage;
        this.storageCoordinator = storageCoordinator;
    }

    public void schedule(
            PollRequest request,
            long intervalSeconds) {

        schedule(
                request,
                intervalSeconds,
                () -> true,
                () -> {
                }
        );
    }


    public void schedule(
            PollRequest request,
            long intervalSeconds,
            BooleanSupplier beforePoll,
            Runnable afterPoll) {

        schedule(
                request,
                intervalSeconds,
                storage,
                beforePoll,
                afterPoll
        );
    }

    public ScheduledFuture<?> schedule(
            PollRequest request,
            long intervalSeconds,
            DataStorage targetStorage,
            BooleanSupplier beforePoll,
            Runnable afterPoll) {

        if (intervalSeconds < 0) {
            throw new IllegalArgumentException(
                    "Interval must be positive"
            );
        }

        Objects.requireNonNull(targetStorage);
        Objects.requireNonNull(beforePoll);
        Objects.requireNonNull(afterPoll);

        DataSource source =
                registry.getSource(request.sourceName());

        Runnable task = () -> {
            if (!beforePoll.getAsBoolean()) {
                return;
            }

            try {
                poll(source, request, targetStorage);
            } finally {
                afterPoll.run();
            }
        };

        return executor.scheduleWithFixedDelay(
                task,
                0,
                intervalSeconds == 0 ? 1 : intervalSeconds,
                intervalSeconds == 0
                        ? TimeUnit.NANOSECONDS
                        : TimeUnit.SECONDS
        );
    }


    private void poll(
            DataSource source,
            PollRequest request,
            DataStorage targetStorage) {
        String result = "ERROR";

        logger.info(
                "[START] {} {}",
                source.getName(),
                request.parameters()
        );

        try {
            List<DataRecord> records =
                    source.fetch(request.parameters());

            storageCoordinator.save(
                    targetStorage,
                    records,
                    WriteMode.APPEND
            );

            result = "OK records=" + records.size();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            result = "INTERRUPTED";
            logger.warn("Polling interrupted", e);

        } catch (IOException | RuntimeException e) {
            logger.error("Polling failed", e);

        } finally {
            logger.info(
                    "[END] {} {} {}",
                    source.getName(),
                    request.parameters(),
                    result
            );
        }
    }
}
