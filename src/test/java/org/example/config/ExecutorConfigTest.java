
package org.example.config;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.ScheduledThreadPoolExecutor;

import static org.junit.jupiter.api.Assertions.*;

class ExecutorConfigTest {

    @Test
    void shouldLimitConcurrentTasks()
            throws InterruptedException, ExecutionException,
            TimeoutException {

        ExecutorConfig config = new ExecutorConfig();

        ScheduledExecutorService executor =
                config.scheduledExecutorService(2);

        AtomicInteger active = new AtomicInteger();
        AtomicInteger maxActive = new AtomicInteger();

        CountDownLatch started = new CountDownLatch(2);
        CountDownLatch release = new CountDownLatch(1);

        try {
            List<Future<?>> futures = new ArrayList<>();

            for (int i = 0; i < 4; i++) {
                futures.add(executor.submit(() -> {
                    int current = active.incrementAndGet();

                    maxActive.accumulateAndGet(
                            current,
                            Math::max
                    );

                    started.countDown();

                    try {
                        release.await();
                    } finally {
                        active.decrementAndGet();
                    }

                    return null;
                }));
            }

            assertTrue(started.await(5, TimeUnit.SECONDS));

            assertEquals(2, active.get());
            assertEquals(2, maxActive.get());

            release.countDown();

            for (Future<?> future : futures) {
                future.get(5, TimeUnit.SECONDS);
            }

            assertTrue(maxActive.get() <= 2);

        } finally {
            release.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void shouldRejectInvalidThreadCount() {
        ExecutorConfig config = new ExecutorConfig();

        assertThrows(
                IllegalArgumentException.class,
                () -> config.scheduledExecutorService(0)
        );
    }


    @Test
    void shouldAllowChangingThreadCount() {
        ExecutorConfig config = new ExecutorConfig();

        ScheduledThreadPoolExecutor executor =
                config.scheduledExecutorService(3);

        try {
            assertEquals(3, executor.getCorePoolSize());
            assertTrue(executor.getRemoveOnCancelPolicy());

            executor.setCorePoolSize(2);

            assertEquals(2, executor.getCorePoolSize());

        } finally {
            executor.shutdownNow();
        }
    }

}
