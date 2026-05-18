package com.perfscope.server.analysis;

import com.perfscope.server.service.RedisService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Component
public class AnalysisWorker {

    private static final Logger log = LoggerFactory.getLogger(AnalysisWorker.class);
    private static final String QUEUE_KEY = "perfscope:analysis:queue";

    private final RedisService redisService;
    private final AnalysisTaskService analysisTaskService;
    private final ExecutorService executor;
    private volatile boolean running = true;

    public AnalysisWorker(RedisService redisService, AnalysisTaskService analysisTaskService) {
        this.redisService = redisService;
        this.analysisTaskService = analysisTaskService;
        this.executor = Executors.newFixedThreadPool(3);
    }

    @PostConstruct
    public void start() {
        for (int i = 0; i < 3; i++) {
            executor.submit(this::loop);
        }
        log.info("[AnalysisWorker] Started 3 workers");
    }

    @PreDestroy
    public void stop() {
        running = false;
        executor.shutdown();
        try {
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
        }
        log.info("[AnalysisWorker] Stopped");
    }

    private void loop() {
        while (running) {
            try {
                Object taskIdObj = redisService.rPop(QUEUE_KEY, 5);
                if (taskIdObj == null) {
                    continue;
                }
                Long taskId = Long.parseLong(taskIdObj.toString());
                log.info("[AnalysisWorker] Processing task {}", taskId);
                analysisTaskService.executeTask(taskId);
            } catch (Exception e) {
                log.error("[AnalysisWorker] Error in worker loop", e);
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }
}
