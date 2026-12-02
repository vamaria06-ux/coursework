
package org.example.scheduler;

import org.example.model.PollRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PollingTaskManagerTest {

    private PollingScheduler scheduler;
    private PollingTaskManager manager;

    @BeforeEach
    void setUp() {
        scheduler = mock(PollingScheduler.class);

        ScheduledExecutorService executor =
                mock(ScheduledExecutorService.class);

        manager = new PollingTaskManager(scheduler, executor);
    }

    private PollRequest createRequest() {
        return new PollRequest(
                "open-meteo",
                Map.of("latitude", "59.93",
                        "longitude", "30.31")
        );
    }

    @Test
    void shouldGenerateUniqueTaskIds() {
        ScheduledFuture<?> first = mock(ScheduledFuture.class);
        ScheduledFuture<?> second = mock(ScheduledFuture.class);

        doReturn(first, second)
                .when(scheduler)
                .schedule(any(PollRequest.class), eq(5L));

        String firstId = manager.start(createRequest(), 5);
        String secondId = manager.start(createRequest(), 5);

        assertNotNull(firstId);
        assertNotNull(secondId);
        assertNotEquals(firstId, secondId);
        assertEquals(2, manager.getAllStatuses().size());
    }

    @Test
    void shouldStopTask() {
        ScheduledFuture<?> future = mock(ScheduledFuture.class);

        doReturn(future)
                .when(scheduler)
                .schedule(any(PollRequest.class), eq(5L));

        when(future.cancel(false)).thenReturn(true);
        when(future.isCancelled()).thenReturn(false, true);

        String id = manager.start(createRequest(), 5);

        assertEquals(TaskStatus.RUNNING, manager.getStatus(id));

        assertTrue(manager.stop(id));

        assertEquals(TaskStatus.STOPPED, manager.getStatus(id));

        verify(future).cancel(false);
    }

    @Test
    void shouldRejectUnknownTaskId() {
        assertFalse(manager.stop("unknown-id"));

        assertThrows(
                IllegalArgumentException.class,
                () -> manager.getStatus("unknown-id")
        );
    }
}
