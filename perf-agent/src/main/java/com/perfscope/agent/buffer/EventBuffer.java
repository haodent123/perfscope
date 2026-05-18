package com.perfscope.agent.buffer;

import com.perfscope.common.model.AgentConfig;
import com.perfscope.common.model.PerformanceEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

public class EventBuffer {

    private final ArrayBlockingQueue<PerformanceEvent> queue;
    private final AgentConfig config;
    private final AtomicLong droppedCount = new AtomicLong(0);
    private final AtomicLong offeredCount = new AtomicLong(0);

    public EventBuffer(AgentConfig config) {
        this.config = config;
        this.queue = new ArrayBlockingQueue<>(config.getBufferSize());
    }

    public boolean offer(PerformanceEvent event) {
        boolean accepted = queue.offer(event);
        if (accepted) {
            offeredCount.incrementAndGet();
        } else {
            droppedCount.incrementAndGet();
        }
        return accepted;
    }

    public List<PerformanceEvent> drain(int maxElements, long timeoutMs) throws InterruptedException {
        List<PerformanceEvent> batch = new ArrayList<>(maxElements);
        PerformanceEvent first = queue.poll(timeoutMs, TimeUnit.MILLISECONDS);
        if (first == null) {
            return batch;
        }
        batch.add(first);
        queue.drainTo(batch, maxElements - 1);
        return batch;
    }

    public List<PerformanceEvent> drainAll() {
        List<PerformanceEvent> all = new ArrayList<>();
        queue.drainTo(all);
        return all;
    }

    public long getDroppedCount() {
        return droppedCount.get();
    }

    public long getOfferedCount() {
        return offeredCount.get();
    }

    public int size() {
        return queue.size();
    }
}
