package org.example.scheduler;

import org.example.model.PollRequest;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;

@Service
public class PollingTaskManager {

    private final PollingScheduler scheduler;
    private final Map<String, ScheduledFuture<?>> tasks = new ConcurrentHashMap<>();

    public PollingTaskManager(PollingScheduler scheduler) {
        this.scheduler = scheduler;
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
}
