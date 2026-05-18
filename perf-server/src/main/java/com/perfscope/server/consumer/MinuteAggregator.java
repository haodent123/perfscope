package com.perfscope.server.consumer;

import com.perfscope.common.model.PerformanceEvent;
import com.perfscope.server.mapper.InterfaceStatsMinuteMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

@Component
public class MinuteAggregator {

    private static final Logger log = LoggerFactory.getLogger(MinuteAggregator.class);

    private final InterfaceStatsMinuteMapper statsMapper;

    // Key: projectId + "#" + interfacePath + "#" + httpMethod + "#" + minute
    private volatile Map<String, AggBucket> buckets = new ConcurrentHashMap<>();
    private final ReentrantLock flushLock = new ReentrantLock();

    public MinuteAggregator(InterfaceStatsMinuteMapper statsMapper) {
        this.statsMapper = statsMapper;
    }

    @PostConstruct
    public void init() {
        log.info("[Perfscope] MinuteAggregator started");
    }

    @PreDestroy
    public void shutdown() {
        log.info("[Perfscope] MinuteAggregator flushing remaining buckets...");
        flushAll();
    }

    public void accumulate(PerformanceEvent event) {
        LocalDateTime minute = truncateToMinute(event.getTimestamp() != null
                ? LocalDateTime.ofInstant(event.getTimestamp(), java.time.ZoneId.systemDefault())
                : LocalDateTime.now());

        String key = event.getProjectId() + "#" + event.getInterfacePath() + "#" + event.getHttpMethod() + "#" + minute;

        AggBucket bucket = buckets.computeIfAbsent(key, k -> new AggBucket(
                event.getProjectId(), event.getInterfacePath(), event.getHttpMethod(), minute));

        bucket.add(event);
    }

    @Scheduled(fixedRate = 60000) // every minute
    public void flushAll() {
        if (buckets.isEmpty()) return;

        List<AggBucket> toFlush;
        flushLock.lock();
        try {
            toFlush = new ArrayList<>(buckets.values());
            buckets = new ConcurrentHashMap<>();
        } finally {
            flushLock.unlock();
        }

        for (AggBucket bucket : toFlush) {
            try {
                statsMapper.upsert(
                        bucket.projectId,
                        bucket.interfacePath,
                        bucket.httpMethod,
                        bucket.statTime,
                        bucket.totalCount,
                        bucket.slowCount,
                        bucket.errorCount,
                        bucket.avgMs(),
                        bucket.maxMs,
                        bucket.minMs,
                        bucket.p50Ms(),
                        bucket.p95Ms(),
                        bucket.p99Ms()
                );
            } catch (Exception e) {
                log.error("[Perfscope] Failed to flush minute stats for {} {} {}",
                        bucket.projectId, bucket.interfacePath, bucket.statTime, e);
            }
        }
        log.info("[Perfscope] Flushed {} minute buckets", toFlush.size());
    }

    private LocalDateTime truncateToMinute(LocalDateTime dt) {
        return dt.truncatedTo(ChronoUnit.MINUTES);
    }

    static class AggBucket {
        final String projectId;
        final String interfacePath;
        final String httpMethod;
        final LocalDateTime statTime;

        private static final int MAX_SAMPLES = 10000;

        long totalCount = 0;
        long slowCount = 0;
        long errorCount = 0;
        long sumMs = 0;
        long maxMs = 0;
        long minMs = Long.MAX_VALUE;
        final java.util.ArrayList<Long> durations = new java.util.ArrayList<>();
        private volatile long[] sortedSnapshot = null;

        AggBucket(String projectId, String interfacePath, String httpMethod, LocalDateTime statTime) {
            this.projectId = projectId;
            this.interfacePath = interfacePath;
            this.httpMethod = httpMethod;
            this.statTime = statTime;
        }

        synchronized void add(PerformanceEvent event) {
            totalCount++;
            long ms = event.getDurationMs();
            sumMs += ms;
            if (ms > maxMs) maxMs = ms;
            if (ms < minMs) minMs = ms;

            // Reservoir sampling: cap at MAX_SAMPLES
            if (durations.size() < MAX_SAMPLES) {
                durations.add(ms);
            } else {
                int idx = java.util.concurrent.ThreadLocalRandom.current().nextInt((int) totalCount);
                if (idx < MAX_SAMPLES) {
                    durations.set(idx, ms);
                }
            }
            sortedSnapshot = null;

            if (event.isSlow()) slowCount++;
            if (event.getStatusCode() >= 500) errorCount++;
        }

        Double avgMs() {
            return totalCount > 0 ? (double) sumMs / totalCount : 0.0;
        }

        Long p50Ms() {
            return percentile(0.5);
        }

        Long p95Ms() {
            return percentile(0.95);
        }

        Long p99Ms() {
            return percentile(0.99);
        }

        private Long percentile(double p) {
            if (durations.isEmpty()) return 0L;
            long[] sorted = sortedSnapshot;
            if (sorted == null) {
                sorted = durations.stream().mapToLong(Long::longValue).sorted().toArray();
                sortedSnapshot = sorted;
            }
            int idx = (int) Math.ceil(p * sorted.length) - 1;
            if (idx < 0) idx = 0;
            if (idx >= sorted.length) idx = sorted.length - 1;
            return sorted[idx];
        }
    }
}
