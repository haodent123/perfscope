package com.perfscope.server.alert.engine;

import com.perfscope.server.service.RedisService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ThrottleService {

    private static final Logger log = LoggerFactory.getLogger(ThrottleService.class);
    private static final String THROTTLE_PREFIX = "perfscope:alert:throttle:";
    private static final String SILENCE_PREFIX = "perfscope:alert:silence:";

    private final RedisService redisService;

    // Fallback in-memory maps when Redis is unavailable
    private final Map<String, Long> throttleMap = new ConcurrentHashMap<>();
    private final Map<String, Long> silenceMap = new ConcurrentHashMap<>();
    private volatile boolean redisAvailable = true;

    public ThrottleService(RedisService redisService) {
        this.redisService = redisService;
    }

    public boolean shouldSend(String ruleId, String targetKey, int throttleMinutes) {
        String key = THROTTLE_PREFIX + ruleId + ":" + targetKey;
        long now = System.currentTimeMillis();
        long throttleMillis = throttleMinutes * 60_000L;

        if (redisAvailable) {
            try {
                Object raw = redisService.get(key);
                if (raw != null) {
                    long expiry = Long.parseLong(raw.toString());
                    if (expiry > now) {
                        return false;
                    }
                }
                redisService.set(key, String.valueOf(now + throttleMillis), throttleMinutes * 60 + 60);
                return true;
            } catch (Exception e) {
                log.warn("[ThrottleService] Redis unavailable, falling back to memory: {}", e.getMessage());
                redisAvailable = false;
            }
        }

        // Fallback to in-memory
        Long existing = throttleMap.get(key);
        if (existing != null && existing > now) {
            return false;
        }
        throttleMap.put(key, now + throttleMillis);
        return true;
    }

    public boolean isSilenced(String ruleId, String targetKey) {
        String key = SILENCE_PREFIX + ruleId + ":" + targetKey;

        if (redisAvailable) {
            try {
                Object raw = redisService.get(key);
                if (raw != null) {
                    long expiry = Long.parseLong(raw.toString());
                    return expiry > System.currentTimeMillis();
                }
                return false;
            } catch (Exception e) {
                redisAvailable = false;
            }
        }

        Long expiry = silenceMap.get(key);
        return expiry != null && expiry > System.currentTimeMillis();
    }

    public void setSilence(String ruleId, String targetKey, int hours) {
        String key = SILENCE_PREFIX + ruleId + ":" + targetKey;
        long expiry = System.currentTimeMillis() + hours * 3600_000L;

        if (redisAvailable) {
            try {
                redisService.set(key, String.valueOf(expiry), hours * 3600 + 60);
                log.info("[ThrottleService] Silence set for {} hours on key={}", hours, key);
                return;
            } catch (Exception e) {
                redisAvailable = false;
            }
        }

        silenceMap.put(key, expiry);
        log.info("[ThrottleService] Silence set (memory) for {} hours on key={}", hours, key);
    }

    public void clearSilence(String ruleId, String targetKey) {
        String key = SILENCE_PREFIX + ruleId + ":" + targetKey;

        if (redisAvailable) {
            try {
                redisService.delete(key);
            } catch (Exception e) {
                redisAvailable = false;
            }
        }
        silenceMap.remove(key);
    }

    @Scheduled(fixedRate = 60000)
    public void cleanup() {
        long now = System.currentTimeMillis();
        int removedThrottle = 0;
        int removedSilence = 0;

        Iterator<Map.Entry<String, Long>> it = throttleMap.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Long> e = it.next();
            if (e.getValue() <= now) {
                it.remove();
                removedThrottle++;
            }
        }

        Iterator<Map.Entry<String, Long>> sit = silenceMap.entrySet().iterator();
        while (sit.hasNext()) {
            Map.Entry<String, Long> e = sit.next();
            if (e.getValue() <= now) {
                sit.remove();
                removedSilence++;
            }
        }

        // Try re-enable Redis
        if (!redisAvailable) {
            try {
                redisService.hasKey("perfscope:health-check");
                redisAvailable = true;
                log.info("[ThrottleService] Redis reconnected");
            } catch (Exception ignored) {
            }
        }

        log.debug("[ThrottleService] Cleaned up {} throttle, {} silence entries",
                removedThrottle, removedSilence);
    }
}
