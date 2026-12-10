package org.example.scheduler;

import org.example.config.AggregatorProperties;
import org.example.config.PollingSettingsResolver.ResolvedSettings;
import org.example.config.StorageConfig;
import org.example.model.PollRequest;
import org.example.storage.DataStorage;
import org.example.storage.StorageCoordinator;
import org.example.storage.WriteMode;
import org.springframework.stereotype.Service;
import org.example.model.DataRecord;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.TimeUnit;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;

@Service
public class PollingSessionManager {

    public enum State {
        STOPPED,
        RUNNING,
        STOPPING
    }

    private final PollingScheduler scheduler;
    private final AggregatorProperties properties;
    private final ScheduledThreadPoolExecutor executor;
    private final StorageConfig storageConfig;
    private final StorageCoordinator coordinator;

    private final List<ScheduledFuture<?>> tasks =
            new ArrayList<>();

    private State state = State.STOPPED;
    private int activePolls = 0;

    private int currentN;
    private long currentT;
    private List<String> currentSources = List.of();
    private DataStorage lastStorage;

    public PollingSessionManager(
            PollingScheduler scheduler,
            AggregatorProperties properties,
            ScheduledThreadPoolExecutor executor,
            StorageConfig storageConfig,
            StorageCoordinator coordinator) {

        this.scheduler = scheduler;
        this.properties = properties;
        this.executor = executor;
        this.storageConfig = storageConfig;
        this.coordinator = coordinator;
    }

    public synchronized void start() {
        List<PollRequest> requests = new ArrayList<>();

        for (AggregatorProperties.Source source : properties.sources()) {
            for (AggregatorProperties.Request request : source.requests()) {
                requests.add(new PollRequest(
                        source.name(),
                        request.parameters()
                ));
            }
        }

        AggregatorProperties.Storage defaults = properties.storage();

        WriteMode mode = WriteMode.valueOf(
                defaults.mode().toUpperCase(Locale.ROOT)
        );

        startRequests(
                requests,
                properties.threadCount(),
                properties.intervalSeconds(),
                defaults.format(),
                defaults.file(),
                mode
        );
    }

    public synchronized void start(ResolvedSettings settings) {
        if (settings == null) {
            throw new IllegalArgumentException(
                    "Polling settings must not be null"
            );
        }

        startRequests(
                settings.requests(),
                settings.n(),
                settings.t(),
                settings.format(),
                settings.file(),
                settings.mode()
        );
    }

    private void startRequests(
            List<PollRequest> requests,
            int n,
            long t,
            String format,
            String file,
            WriteMode mode) {

        if (state != State.STOPPED) {
            throw new IllegalStateException(
                    "Polling is already running"
            );
        }

        if (n < 1 || t < 0 || requests == null ||
                requests.isEmpty() || mode == null) {
            throw new IllegalArgumentException(
                    "Invalid polling settings"
            );
        }

        DataStorage targetStorage =
                storageConfig.createStorage(format, file);

        if (mode == WriteMode.OVERWRITE) {
            try {
                coordinator.save(
                        targetStorage,
                        List.of(),
                        WriteMode.OVERWRITE
                );
            } catch (IOException e) {
                throw new UncheckedIOException(
                        "Failed to initialize storage", e
                );
            }
        }

        executor.setCorePoolSize(n);

        currentN = n;
        currentT = t;
        currentSources = requests.stream()
                .map(PollRequest::sourceName)
                .distinct()
                .toList();

        state = State.RUNNING;

        try {
            List<PollRequest> uniqueRequests = t == 0
                    ? requests
                    : requests.stream().distinct().toList();

            for (PollRequest request : uniqueRequests) {
                ScheduledFuture<?> future = scheduler.schedule(
                        request,
                        t,
                        targetStorage,
                        this::beginPoll,
                        this::finishPoll
                );

                tasks.add(future);
            }
            lastStorage = targetStorage;
        } catch (RuntimeException e) {
            stop();
            throw e;
        }
    }

    private synchronized boolean beginPoll() {
        if (state != State.RUNNING) {
            return false;
        }

        activePolls++;
        return true;
    }

    private synchronized void finishPoll() {
        activePolls--;

        if (state == State.STOPPING && activePolls == 0) {
            state = State.STOPPED;
        }
    }

    public synchronized void stop() {
        if (state == State.STOPPED) {
            return;
        }

        state = State.STOPPING;

        for (ScheduledFuture<?> future : tasks) {
            future.cancel(false);
        }

        tasks.clear();

        if (activePolls == 0) {
            state = State.STOPPED;
        }
    }

    public synchronized boolean isRunning() {
        return state == State.RUNNING;
    }

    public synchronized State getState() {
        return state;
    }

    public synchronized int getTaskCount() {
        return tasks.size();
    }

    public synchronized int getActivePolls() {
        return activePolls;
    }

    public synchronized int getCurrentN() {
        return state == State.STOPPED
                ? properties.threadCount()
                : currentN;
    }

    public synchronized long getCurrentT() {
        return state == State.STOPPED
                ? properties.intervalSeconds()
                : currentT;
    }

    public synchronized List<String> getCurrentSources() {
        return state == State.STOPPED
                ? List.of()
                : currentSources;
    }

    public synchronized List<DataRecord> readData(String source)
            throws IOException {

        DataStorage selectedStorage = lastStorage;

        if (selectedStorage == null) {
            AggregatorProperties.Storage defaults =
                    properties.storage();

            selectedStorage = storageConfig.createStorage(
                    defaults.format(),
                    defaults.file()
            );
        }

        List<DataRecord> records =
                coordinator.readAll(selectedStorage);

        if (source == null) {
            return records;
        }

        return records.stream()
                .filter(record -> source.equals(record.source()))
                .toList();
    }

    @PreDestroy
    public void shutdownGracefully() {
        stop();

        executor.shutdown();

        try {
            if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

}
