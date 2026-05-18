package com.perfscope.agent.buffer;

import com.perfscope.common.model.AgentConfig;
import com.perfscope.common.model.PerformanceEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class EventBufferTest {

    private EventBuffer buffer;

    @BeforeEach
    void setUp() {
        AgentConfig config = new AgentConfig();
        config.setBufferSize(100);
        buffer = new EventBuffer(config);
    }

    @Test
    void testOfferAndDrain() throws InterruptedException {
        PerformanceEvent event = new PerformanceEvent();
        event.setTraceId("test-1");
        assertTrue(buffer.offer(event));

        List<PerformanceEvent> batch = buffer.drain(10, 100);
        assertEquals(1, batch.size());
        assertEquals("test-1", batch.get(0).getTraceId());
    }

    @Test
    void testRejectWhenFull() {
        AgentConfig config = new AgentConfig();
        config.setBufferSize(5);
        EventBuffer smallBuffer = new EventBuffer(config);

        for (int i = 0; i < 10; i++) {
            PerformanceEvent event = new PerformanceEvent();
            event.setTraceId("evt-" + i);
            smallBuffer.offer(event);
        }

        assertTrue(smallBuffer.getDroppedCount() > 0);
        assertEquals(5, smallBuffer.size());
    }

    @Test
    void testConcurrentOffer() throws InterruptedException {
        int threads = 10;
        int perThread = 100;
        CountDownLatch latch = new CountDownLatch(threads);
        AtomicInteger offered = new AtomicInteger(0);

        var executor = Executors.newFixedThreadPool(threads);
        for (int t = 0; t < threads; t++) {
            executor.submit(() -> {
                try {
                    for (int i = 0; i < perThread; i++) {
                        PerformanceEvent event = new PerformanceEvent();
                        if (buffer.offer(event)) {
                            offered.incrementAndGet();
                        }
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue(latch.await(5, TimeUnit.SECONDS));
        executor.shutdown();

        assertEquals(offered.get(), buffer.getOfferedCount());
        assertEquals(offered.get(), buffer.size());
        assertEquals(threads * perThread, offered.get() + buffer.getDroppedCount());
    }
}
