package org.example.scheduler;

import org.example.config.AggregatorProperties;
import org.example.model.PollRequest;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledFuture;

@Service
public class PollingSessionManager {

    public enum State {
        STOPPED,
        RUNNING,
        STOPPING
    }

    private final PollingScheduler scheduler;
    private final AggregatorProperties properties;

    private final List<ScheduledFuture<?>> tasks =
            new ArrayList<>();

    private State state = State.STOPPED;
    private int activePolls = 0;

    public PollingSessionManager(
            PollingScheduler scheduler,
            AggregatorProperties properties) {

        this.scheduler = scheduler;
        this.properties = properties;
    }

    public synchronized void start() {
        if (state != State.STOPPED) {
            throw new IllegalStateException(
                    "Polling is already running"
            );
        }

        state = State.RUNNING;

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
                                    properties.intervalSeconds(),
                                    this::beginPoll,
                                    this::finishPoll
                            );

                    tasks.add(future);
                }
            }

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
}
