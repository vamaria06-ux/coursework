package org.example.config;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class SessionExecutorFactoryTest {

    private final SessionExecutorFactory factory =
            new SessionExecutorFactory();

    @Test
    void shouldLimitConcurrentExecution()
            throws InterruptedException {

        ScheduledExecutorService executor = factory.create(2);

        CountDownLatch started = new CountDownLatch(2);
        CountDownLatch release = new CountDownLatch(1);

        AtomicInteger active = new AtomicInteger();
        AtomicInteger maximum = new AtomicInteger();

        try {
            for (int i = 0; i < 4; i++) {
                executor.submit(() -> {
                    int current = active.incrementAndGet();

                    maximum.accumulateAndGet(
                            current,
                            Math::max
                    );

                    started.countDown();

                    try {
                        release.await();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } finally {
                        active.decrementAndGet();
                    }
                });
            }

            assertTrue(
                    started.await(5, TimeUnit.SECONDS)
            );

            assertEquals(2, maximum.get());

        } finally {
            release.countDown();
            executor.shutdownNow();

            assertTrue(
                    executor.awaitTermination(
                            5, TimeUnit.SECONDS
                    )
            );
        }
    }

    @Test
    void shouldRejectInvalidThreadCount() {
        assertThrows(
                IllegalArgumentException.class,
                () -> factory.create(0)
        );
    }
}
