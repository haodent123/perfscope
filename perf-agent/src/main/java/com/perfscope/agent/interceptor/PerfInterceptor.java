package com.perfscope.agent.interceptor;

import com.perfscope.agent.buffer.EventBuffer;
import com.perfscope.common.model.AgentConfig;
import com.perfscope.common.model.PerformanceEvent;
import net.bytebuddy.asm.Advice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;

public class PerfInterceptor {

    private static final Logger log = LoggerFactory.getLogger(PerfInterceptor.class);

    public static volatile AgentConfig config;
    public static volatile EventBuffer buffer;
    private static final AtomicLong counter = new AtomicLong(0);
    public static volatile boolean degraded = false;
    public static volatile long degradeUntil = 0;
    public static final AtomicLong consecutiveErrors = new AtomicLong(0);

    public static void init(AgentConfig cfg, EventBuffer buf) {
        config = cfg;
        buffer = buf;
    }

    private static final ThreadLocal<String[]> REQUEST_INFO = new ThreadLocal<>();

    @Advice.OnMethodEnter
    public static long onEnter(@Advice.Argument(0) Object arg0) {
        System.err.println("[Perfscope] INTERCEPTOR CALLED");
        if (degraded && System.currentTimeMillis() < degradeUntil) {
            return -1;
        }
        extractRequestInfo(arg0);
        return System.nanoTime();
    }

    private static void extractRequestInfo(Object arg0) {
        if (arg0 == null) {
            return;
        }
        try {
            String path = null;
            String method = null;
            Class<?> clazz = arg0.getClass();

            // Strategy 1: HttpServletRequest (both jakarta and javax)
            // Use method existence instead of class name string matching to handle
            // implementation classes like org.apache.catalina.connector.RequestFacade
            java.lang.reflect.Method getRequestURI = findMethod(clazz, "getRequestURI");
            if (getRequestURI != null) {
                path = (String) getRequestURI.invoke(arg0);
                java.lang.reflect.Method getMethod = findMethod(clazz, "getMethod");
                if (getMethod != null) {
                    method = (String) getMethod.invoke(arg0);
                }
            }

            // Strategy 2: ServerWebExchange (WebFlux)
            if (path == null) {
                java.lang.reflect.Method getRequest = findMethod(clazz, "getRequest");
                if (getRequest != null) {
                    Object request = getRequest.invoke(arg0);
                    if (request != null) {
                        Class<?> reqClass = request.getClass();
                        java.lang.reflect.Method getURI = findMethod(reqClass, "getURI");
                        if (getURI != null) {
                            Object uri = getURI.invoke(request);
                            if (uri != null) {
                                java.lang.reflect.Method getPath = findMethod(uri.getClass(), "getPath");
                                if (getPath != null) {
                                    path = (String) getPath.invoke(uri);
                                }
                            }
                        }
                        java.lang.reflect.Method getMethodValue = findMethod(reqClass, "getMethodValue");
                        if (getMethodValue != null) {
                            method = (String) getMethodValue.invoke(request);
                        }
                    }
                }
            }

            if (path != null && !path.isEmpty()) {
                REQUEST_INFO.set(new String[]{path, method != null ? method : "UNKNOWN"});
            }
        } catch (Exception e) {
            log.debug("[Perfscope] Failed to extract request info: {}", e.toString());
        }
    }

    private static java.lang.reflect.Method findMethod(Class<?> clazz, String name) {
        try {
            return clazz.getMethod(name);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    @Advice.OnMethodExit(onThrowable = Throwable.class)
    public static void onExit(
            @Advice.Enter long startNanos,
            @Advice.Thrown Throwable throwable) {
        if (startNanos < 0 || config == null || buffer == null) {
            return;
        }
        try {
            long durationNanos = System.nanoTime() - startNanos;
            long durationMs = durationNanos / 1_000_000;

            // Sampling decision
            if (!shouldSample(durationMs)) {
                return;
            }

            String[] info = REQUEST_INFO.get();
            String interfacePath = info != null ? info[0] : "unknown";
            String httpMethod = info != null ? info[1] : "UNKNOWN";

            PerformanceEvent event = new PerformanceEvent();
            event.setTraceId(UUID.randomUUID().toString());
            event.setProjectId(config.getProjectId());
            event.setInterfacePath(interfacePath);
            event.setHttpMethod(httpMethod);
            event.setStatusCode(throwable != null ? 500 : 200);
            event.setDurationMs(durationMs);
            event.setThresholdMs(config.getDefaultThresholdMs());
            event.setTimestamp(Instant.now());
            event.setAgentVersion(config.getVersion());

            if (throwable != null) {
                event.setStackTrace(throwableToString(throwable));
            } else if (durationMs >= config.getStacktraceThresholdMs()) {
                event.setStackTrace(captureStackTrace());
            }

            buffer.offer(event);
            consecutiveErrors.set(0);
        } catch (Throwable t) {
            handleError(t);
        } finally {
            REQUEST_INFO.remove();
        }
    }

    public static boolean shouldSample(long durationMs) {
        // Always sample slow requests
        if (durationMs >= config.getDefaultThresholdMs()) {
            return true;
        }
        // Adaptive/base sampling
        double rate = config.getBaseSamplingRate();
        if (rate >= 1.0) {
            return true;
        }
        return ThreadLocalRandom.current().nextDouble() < rate;
    }

    public static void handleError(Throwable t) {
        long errors = consecutiveErrors.incrementAndGet();
        log.warn("[Perfscope] Interceptor error [{}]: {}: {}", errors, t.getClass().getName(), t.getMessage());
        if (errors >= 10) {
            long degradeDurationMs = (config != null ? config.getDegradeDurationSec() : 60) * 1000L;
            if (consecutiveErrors.compareAndSet(errors, 0)) {
                degraded = true;
                degradeUntil = System.currentTimeMillis() + degradeDurationMs;
                log.warn("[Perfscope] Auto-degraded for {}s due to consecutive errors", (config != null ? config.getDegradeDurationSec() : 60));
            }
        }
    }

    public static String captureStackTrace() {
        StackTraceElement[] stack = Thread.currentThread().getStackTrace();
        StringBuilder sb = new StringBuilder();
        int skip = Math.min(stack.length, 3);
        int limit = Math.min(stack.length, 50);
        for (int i = skip; i < limit; i++) {
            sb.append(stack[i].toString()).append("\n");
        }
        return sb.toString();
    }

    public static String throwableToString(Throwable t) {
        StringBuilder sb = new StringBuilder();
        sb.append(t.getClass().getName()).append(": ").append(t.getMessage()).append("\n");
        StackTraceElement[] stack = t.getStackTrace();
        int limit = Math.min(stack.length, 30);
        for (int i = 0; i < limit; i++) {
            sb.append("\tat ").append(stack[i].toString()).append("\n");
        }
        return sb.toString();
    }
}
