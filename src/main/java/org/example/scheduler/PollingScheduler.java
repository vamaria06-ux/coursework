package org.example.scheduler;

import org.example.model.DataRecord;
import org.example.model.PollRequest;
import org.example.registry.SourceRegistry;
import org.example.source.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

@Service
public class PollingScheduler {
    private static final Logger logger = LoggerFactory.getLogger(PollingScheduler.class);

    private final ScheduledExecutorService executor;
    private final SourceRegistry registry;

    public PollingScheduler( ScheduledExecutorService executor,
                             SourceRegistry registry) {
        this.executor = executor;
        this.registry = registry;
    }

    public ScheduledFuture<?> schedule(
            PollRequest request,
            long intervalSeconds) {
        if (intervalSeconds < 1) {
            throw new IllegalArgumentException("Interval must be positive");
        }

        DataSource source = registry.getSource(request.sourceName());
        Runnable task = () -> poll(source, request);

        return executor.scheduleWithFixedDelay(
                task,
                0,
                intervalSeconds,
                TimeUnit.SECONDS
        );
    }

    private void poll(DataSource source, PollRequest request) {
        String result = "ERROR";

        logger.info("[START] {} {}",
                source.getName(),
                request.parameters());

        try {
            List<DataRecord> records = source.fetch(request.parameters());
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
