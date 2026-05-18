package com.perfscope.server.alert.engine;

import com.perfscope.server.service.RedisService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class WindowCalculator {

    private static final Logger log = LoggerFactory.getLogger(WindowCalculator.class);
    private static final String REDIS_KEY_PREFIX = "perfscope:alert:window:";
    private static final String CONSECUTIVE_PREFIX = "perfscope:alert:consecutive:";

    private final RedisService redisService;

    // Fallback in-memory stores when Redis is unavailable
    private final Map<String, ConcurrentLinkedDeque<Long>> windowStore = new ConcurrentHashMap<>();
    private final Map<String, ConsecutiveEntry> consecutiveStore = new ConcurrentHashMap<>();
    private volatile boolean redisAvailable = true;

    public WindowCalculator(RedisService redisService) {
        this.redisService = redisService;
    }

    public boolean checkWindow(String ruleKey, String targetKey, int windowSeconds, int threshold) {
        String key = REDIS_KEY_PREFIX + ruleKey + ":" + targetKey;
        long now = System.currentTimeMillis();
        double score = now / 1000.0;
        double minScore = (now - windowSeconds * 1000L) / 1000.0;

        if (redisAvailable) {
            try {
                redisService.zAdd(key, String.valueOf(now), score);
                redisService.zRemoveRangeByScore(key, 0, minScore);
                Long count = redisService.zCount(key, minScore, Double.MAX_VALUE);
                return count != null && count >= threshold;
            } catch (Exception e) {
                log.warn("[WindowCalculator] Redis unavailable, falling back to memory: {}", e.getMessage());
                redisAvailable = false;
            }
        }

        // Fallback to in-memory
        ConcurrentLinkedDeque<Long> timestamps = windowStore.computeIfAbsent(key, k -> new ConcurrentLinkedDeque<>());
        timestamps.removeIf(ts -> ts < now - windowSeconds * 1000L);
        timestamps.add(now);
        return timestamps.size() >= threshold;
    }

    public long getWindowCount(String ruleKey, String targetKey, int windowSeconds) {
        String key = REDIS_KEY_PREFIX + ruleKey + ":" + targetKey;
        long now = System.currentTimeMillis();
        double minScore = (now - windowSeconds * 1000L) / 1000.0;

        if (redisAvailable) {
            try {
                Long count = redisService.zCount(key, minScore, Double.MAX_VALUE);
                return count != null ? count : 0;
            } catch (Exception e) {
                redisAvailable = false;
            }
        }

        ConcurrentLinkedDeque<Long> timestamps = windowStore.get(key);
        if (timestamps == null) {
            return 0;
        }
        return timestamps.stream().filter(ts -> ts >= now - windowSeconds * 1000L).count();
    }

    public boolean checkConsecutive(String ruleKey, String targetKey, int consecutiveCount, int windowSeconds) {
        String key = CONSECUTIVE_PREFIX + ruleKey + ":" + targetKey;
        long now = System.currentTimeMillis();

        if (redisAvailable) {
            try {
                Object raw = redisService.hGet(key, "count");
                Object timeRaw = redisService.hGet(key, "lastReset");
                int count = 0;
                long lastReset = 0;
                if (raw != null) {
                    count = Integer.parseInt(raw.toString());
                }
                if (timeRaw != null) {
                    lastReset = Long.parseLong(timeRaw.toString());
                }

                if (now - lastReset > windowSeconds * 1000L) {
                    count = 0;
                    lastReset = now;
                }
                count++;
                redisService.hSet(key, "count", String.valueOf(count));
                redisService.hSet(key, "lastReset", String.valueOf(lastReset));
                redisService.expire(key, windowSeconds + 60);
                return count >= consecutiveCount;
            } catch (Exception e) {
                log.warn("[WindowCalculator] Redis unavailable for consecutive, falling back: {}", e.getMessage());
                redisAvailable = false;
            }
        }

        // Fallback to in-memory
        ConsecutiveEntry entry = consecutiveStore.computeIfAbsent(key, k -> new ConsecutiveEntry());
        synchronized (entry) {
            if (now - entry.lastResetTime > windowSeconds * 1000L) {
                entry.count.set(0);
                entry.lastResetTime = now;
            }
            int current = entry.count.incrementAndGet();
            return current >= consecutiveCount;
        }
    }

    @Scheduled(fixedRate = 60000)
    public void cleanup() {
        long now = System.currentTimeMillis();
        long cutoff = now - 3600_000; // 1 hour

        // Cleanup memory fallback stores
        int removedWindows = 0;
        Iterator<Map.Entry<String, ConcurrentLinkedDeque<Long>>> it = windowStore.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, ConcurrentLinkedDeque<Long>> e = it.next();
            ConcurrentLinkedDeque<Long> list = e.getValue();
            list.removeIf(ts -> ts < cutoff);
            if (list.isEmpty()) {
                it.remove();
                removedWindows++;
            }
        }

        int removedConsecutive = 0;
        Iterator<Map.Entry<String, ConsecutiveEntry>> cit = consecutiveStore.entrySet().iterator();
        while (cit.hasNext()) {
            Map.Entry<String, ConsecutiveEntry> e = cit.next();
            if (now - e.getValue().lastResetTime > 3600_000) {
                cit.remove();
                removedConsecutive++;
            }
        }

        // Try re-enable Redis if it was down
        if (!redisAvailable) {
            try {
                redisService.hasKey("perfscope:health-check");
                redisAvailable = true;
                log.info("[WindowCalculator] Redis reconnected");
            } catch (Exception ignored) {
            }
        }

        log.debug("[WindowCalculator] Cleaned up {} windows, {} consecutive entries",
                removedWindows, removedConsecutive);
    }

    private static class ConsecutiveEntry {
        final AtomicInteger count = new AtomicInteger(0);
        volatile long lastResetTime = System.currentTimeMillis();
    }
}
