package org.example.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

@Configuration
public class ExecutorConfig {

    @Bean(destroyMethod = "shutdown")
    public ScheduledExecutorService scheduledExecutorService(
            @Value("${aggregator.thread-count}") int threadCount) {
        if (threadCount < 1 ) {
            throw new IllegalArgumentException("Thread count must be positive");
        }

        return Executors.newScheduledThreadPool(threadCount);
    }
}
