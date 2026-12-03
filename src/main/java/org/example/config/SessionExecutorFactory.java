package org.example.config;

import org.springframework.stereotype.Component;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

@Component
public class SessionExecutorFactory {

    public ScheduledExecutorService create(int threadCount) {
        if (threadCount < 1) {
            throw new IllegalArgumentException(
                    "Thread count must be positive"
            );
        }

        return Executors.newScheduledThreadPool(threadCount);
    }
}
