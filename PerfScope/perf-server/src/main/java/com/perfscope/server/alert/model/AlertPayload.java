package com.perfscope.server.alert.model;

import com.perfscope.common.model.PerformanceEvent;

import java.util.List;

public class AlertPayload {

    private final List<PerformanceEvent> events;
    private final String projectId;
    private final String interfacePath;
    private final long slowCount;
    private final long totalCount;
    private final long maxDurationMs;
    private final long avgDurationMs;
    private final String sampleTraceId;

    public AlertPayload(List<PerformanceEvent> events, String projectId, String interfacePath) {
        this.events = events;
        this.projectId = projectId;
        this.interfacePath = interfacePath;
        this.totalCount = events.size();
        this.slowCount = events.stream().filter(e -> e.getDurationMs() > 1000).count();
        this.maxDurationMs = events.stream().mapToLong(PerformanceEvent::getDurationMs).max().orElse(0);
        this.avgDurationMs = totalCount == 0 ? 0 :
                (long) events.stream().mapToLong(PerformanceEvent::getDurationMs).average().orElse(0);
        this.sampleTraceId = events.isEmpty() ? "" : events.get(0).getTraceId();
    }

    public List<PerformanceEvent> getEvents() {
        return events;
    }

    public String getProjectId() {
        return projectId;
    }

    public String getInterfacePath() {
        return interfacePath;
    }

    public long getSlowCount() {
        return slowCount;
    }

    public long getTotalCount() {
        return totalCount;
    }

    public double getSlowRate() {
        return totalCount == 0 ? 0.0 : (slowCount * 100.0 / totalCount);
    }

    public long getMaxDurationMs() {
        return maxDurationMs;
    }

    public long getAvgDurationMs() {
        return avgDurationMs;
    }

    public String getSampleTraceId() {
        return sampleTraceId;
    }
}
