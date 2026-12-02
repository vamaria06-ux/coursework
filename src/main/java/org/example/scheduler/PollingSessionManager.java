
package org.example.scheduler;

import org.example.config.AggregatorProperties;
import org.example.model.PollRequest;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledFuture;

@Service
public class PollingSessionManager {

    private final PollingScheduler scheduler;
    private final AggregatorProperties properties;

    private final List<ScheduledFuture<?>> tasks =
            new ArrayList<>();

    private boolean running = false;

    public PollingSessionManager(
            PollingScheduler scheduler,
            AggregatorProperties properties) {

        this.scheduler = scheduler;
        this.properties = properties;
    }

    public synchronized void start() {
        if (running) {
            throw new IllegalStateException(
                    "Polling is already running"
            );
        }

        try {
            for (AggregatorProperties.Source source
                    : properties.sources()) {

                for (AggregatorProperties.Request request
                        : source.requests()) {

                    PollRequest pollRequest = new PollRequest(
                            source.name(),
                            request.parameters()
                    );

                    ScheduledFuture<?> future =
                            scheduler.schedule(
                                    pollRequest,
                                    properties.intervalSeconds()
                            );

                    tasks.add(future);
                }
            }

            running = true;

        } catch (RuntimeException e) {
            cancelTasks();
            throw e;
        }
    }

    public synchronized void stop() {
        cancelTasks();
        running = false;
    }

    public synchronized boolean isRunning() {
        return running;
    }

    public synchronized int getTaskCount() {
        return tasks.size();
    }

    private void cancelTasks() {
        for (ScheduledFuture<?> future : tasks) {
            future.cancel(false);
        }

        tasks.clear();
    }
}
