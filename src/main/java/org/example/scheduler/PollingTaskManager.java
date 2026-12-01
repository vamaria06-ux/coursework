package org.example.scheduler;

import org.example.model.PollRequest;
import org.springframework.stereotype.Service;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Service
public class PollingTaskManager {

    private final PollingScheduler scheduler;
    private final Map<String, ScheduledFuture<?>> tasks = new ConcurrentHashMap<>();
    private static final Logger logger = LoggerFactory.getLogger(PollingTaskManager.class);
    private final ScheduledExecutorService executor;

    public PollingTaskManager(PollingScheduler scheduler,
                              ScheduledExecutorService executor) {
        this.scheduler = scheduler;
        this.executor = executor;
    }

    public String start(PollRequest request, long intervalSeconds) {
        ScheduledFuture<?> future = scheduler.schedule(request, intervalSeconds);
        String id = UUID.randomUUID().toString();
        tasks.put(id, future);

        return id;
    }

    public boolean stop(String id) {
        ScheduledFuture<?> future = tasks.get(id);

        if (future == null) {
            return false;
        }

        return future.cancel(false);
    }

    public TaskStatus getStatus(String id) {
        ScheduledFuture<?> future = tasks.get(id);

        if (future == null) {
            throw new IllegalArgumentException("Task not found: " + id);
        }

        if (future.isCancelled()) {
            return TaskStatus.STOPPED;
        }
        if (future.isDone()) {
            return  TaskStatus.FINISHED;
        }

        return TaskStatus.RUNNING;
    }

    public  Map<String, TaskStatus> getAllStatuses() {
        Map<String, TaskStatus> result = new java.util.HashMap<>();

        for (String id : tasks.keySet()) {
            result.put(id, getStatus(id));
        }

        return  result;
    }

    @PreDestroy
    public void shutdown() {
        logger.info("Stopping polling tasks");

        for (ScheduledFuture<?> future : tasks.values()) {
            future.cancel(false);
        }
        executor.shutdown();

        try {
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                logger.warn("Some tasks are still running");
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
            logger.warn("Shutdown interrupted", e);
        }

        logger.info("Polling shutdown requested");
    }
}
