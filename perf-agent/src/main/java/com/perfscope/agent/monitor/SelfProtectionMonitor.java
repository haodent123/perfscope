package com.perfscope.agent.monitor;

import com.perfscope.agent.interceptor.PerfInterceptor;
import com.perfscope.common.model.AgentConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import java.lang.management.OperatingSystemMXBean;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class SelfProtectionMonitor {

    private static final Logger log = LoggerFactory.getLogger(SelfProtectionMonitor.class);

    private final AgentConfig config;
    private final ScheduledExecutorService scheduler;
    private volatile double lastCpuPercent = 0;
    private volatile long lastMemoryMb = 0;
    private final OperatingSystemMXBean osBean;
    private final MemoryMXBean memoryBean;

    public SelfProtectionMonitor(AgentConfig config) {
        this.config = config;
        this.osBean = ManagementFactory.getOperatingSystemMXBean();
        this.memoryBean = ManagementFactory.getMemoryMXBean();
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "perfscope-self-protection");
            t.setDaemon(true);
            return t;
        });
    }

    public void start() {
        long cpuThreshold = config.getMaxCpuPercent() > 0 ? config.getMaxCpuPercent() : 50;
        long memoryThreshold = config.getMaxMemoryMb() > 0 ? config.getMaxMemoryMb() : 128;

        scheduler.scheduleAtFixedRate(() -> {
            try {
                checkAndProtect(cpuThreshold, memoryThreshold);
            } catch (Exception e) {
                log.debug("[SelfProtection] Monitor error: {}", e.getMessage());
            }
        }, 30, 30, TimeUnit.SECONDS);

        log.info("[SelfProtection] Monitor started: cpuThreshold={}%, memoryThreshold={}MB",
                cpuThreshold, memoryThreshold);
    }

    public void shutdown() {
        scheduler.shutdown();
    }

    private void checkAndProtect(long cpuThreshold, long memoryThreshold) {
        double cpuLoad = 0;
        if (osBean instanceof com.sun.management.OperatingSystemMXBean) {
            com.sun.management.OperatingSystemMXBean sunOs = (com.sun.management.OperatingSystemMXBean) osBean;
            cpuLoad = sunOs.getProcessCpuLoad() * 100;
        }
        lastCpuPercent = cpuLoad;

        MemoryUsage heapUsage = memoryBean.getHeapMemoryUsage();
        long usedMb = heapUsage.getUsed() / (1024 * 1024);
        lastMemoryMb = usedMb;

        boolean cpuExceeded = cpuLoad > cpuThreshold;
        boolean memoryExceeded = usedMb > memoryThreshold;

        if (cpuExceeded || memoryExceeded) {
            if (!PerfInterceptor.degraded) {
                log.warn("[SelfProtection] Resource limit exceeded: cpu={}% (threshold={}%), memory={}MB (threshold={}MB). Auto-degrading.",
                        String.format("%.1f", cpuLoad), cpuThreshold, usedMb, memoryThreshold);
                PerfInterceptor.degraded = true;
                PerfInterceptor.degradeUntil = System.currentTimeMillis() + 60_000;
            }
        } else {
            if (PerfInterceptor.degraded && System.currentTimeMillis() > PerfInterceptor.degradeUntil) {
                log.info("[SelfProtection] Resources recovered: cpu={}%, memory={}MB. Resuming normal operation.",
                        String.format("%.1f", cpuLoad), usedMb);
                PerfInterceptor.degraded = false;
            }
        }
    }

    public double getLastCpuPercent() { return lastCpuPercent; }
    public long getLastMemoryMb() { return lastMemoryMb; }
}
