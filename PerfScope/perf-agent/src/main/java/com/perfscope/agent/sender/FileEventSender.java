package com.perfscope.agent.sender;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.perfscope.agent.buffer.EventBuffer;
import com.perfscope.common.model.AgentConfig;
import com.perfscope.common.model.PerformanceEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

public class FileEventSender implements EventSender {

    private static final Logger log = LoggerFactory.getLogger(FileEventSender.class);
    private static final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private final AgentConfig config;
    private final EventBuffer buffer;
    private final Thread senderThread;
    private final AtomicBoolean running = new AtomicBoolean(true);
    private final List<PerformanceEvent> memoryStore;
    private final boolean memoryMode;

    public FileEventSender(AgentConfig config, EventBuffer buffer) {
        this(config, buffer, false);
    }

    public FileEventSender(AgentConfig config, EventBuffer buffer, boolean memoryMode) {
        this.config = config;
        this.buffer = buffer;
        this.memoryMode = memoryMode;
        this.memoryStore = memoryMode ? new CopyOnWriteArrayList<>() : null;
        this.senderThread = new Thread(this::run, "perfscope-file-sender");
        this.senderThread.setDaemon(true);
    }

    public void start() {
        log.info("[FileEventSender] starting thread");
        senderThread.start();
    }

    private void run() {
        while (running.get()) {
            try {
                List<PerformanceEvent> batch = buffer.drain(config.getBatchSize(), config.getFlushIntervalMs());
                if (batch.isEmpty()) {
                    continue;
                }
                log.debug("[FileEventSender] drained {} events", batch.size());
                sendBatch(batch);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.error("[Perfscope] File sender error", e);
            }
        }

        List<PerformanceEvent> remaining = buffer.drainAll();
        if (!remaining.isEmpty()) {
            sendBatch(remaining);
        }
    }

    private void sendBatch(List<PerformanceEvent> batch) {
        log.debug("[FileEventSender] sendBatch: {} events", batch.size());
        if (memoryMode && memoryStore != null) {
            memoryStore.addAll(batch);
            return;
        }

        File dir = new File(config.getSpillDir());
        if (!dir.exists() && !dir.mkdirs()) {
            return;
        }
        // Roll by hour to avoid too many small files
        String filename = config.getProjectId() + "_" +
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HH")) + ".jsonl";
        File file = new File(dir, filename);

        try (PrintWriter pw = new PrintWriter(new FileWriter(file, true))) {
            for (PerformanceEvent event : batch) {
                try {
                    pw.println(mapper.writeValueAsString(event));
                } catch (JsonProcessingException e) {
                    log.error("[Perfscope] JSON serialize error", e);
                }
            }
        } catch (IOException e) {
            log.error("[Perfscope] File write error", e);
        }
    }

    public void shutdown() {
        running.set(false);
        senderThread.interrupt();
        try {
            senderThread.join(5000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public List<PerformanceEvent> getMemoryStore() {
        return memoryStore;
    }
}
