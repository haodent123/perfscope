package com.perfscope.server.security;

import com.perfscope.server.service.RedisService;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Aspect
@Component
public class RateLimitAspect {

    private static final Logger log = LoggerFactory.getLogger(RateLimitAspect.class);
    private static final String LUA_SCRIPT = """
            local key = KEYS[1]
            local capacity = tonumber(ARGV[1])
            local refill = tonumber(ARGV[2])
            local now = tonumber(ARGV[3])
            local requested = tonumber(ARGV[4])
            
            local last = redis.call('hmget', key, 'last_time', 'tokens')
            local last_time = tonumber(last[1]) or now
            local tokens = tonumber(last[2]) or capacity
            
            local delta = math.max(0, now - last_time)
            tokens = math.min(capacity, tokens + delta * refill / 1000)
            
            if tokens >= requested then
                tokens = tokens - requested
                redis.call('hmset', key, 'last_time', now, 'tokens', tokens)
                redis.call('expire', key, 60)
                return 1
            else
                redis.call('hmset', key, 'last_time', now, 'tokens', tokens)
                redis.call('expire', key, 60)
                return 0
            end
            """;

    private final RedisService redisService;

    public RateLimitAspect(RedisService redisService) {
        this.redisService = redisService;
    }

    @Around("@within(org.springframework.web.bind.annotation.RestController)")
    public Object rateLimit(ProceedingJoinPoint joinPoint) throws Throwable {
        String key = "perfscope:ratelimit:api:" + getClientKey();
        long now = System.currentTimeMillis();
        boolean allowed = checkTokenBucket(key, 200, 10, now, 1);
        if (!allowed) {
            log.warn("[RateLimit] Too many requests from {}", key);
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Rate limit exceeded");
        }
        return joinPoint.proceed();
    }

    private boolean checkTokenBucket(String key, int capacity, int refillPerSec, long now, int requested) {
        try {
            Long result = redisService.executeLua(LUA_SCRIPT,
                    java.util.List.of(key),
                    java.util.List.of(capacity, refillPerSec, now, requested),
                    Long.class);
            return result != null && result == 1;
        } catch (Exception e) {
            log.warn("[RateLimit] Redis unavailable, failing closed for key={}: {}", key, e.getMessage());
            return false;
        }
    }

    private String getClientKey() {
        UserPrincipal user = UserContext.currentUser();
        if (user != null) {
            return "user:" + user.getUserId();
        }
        return "anonymous";
    }
}
