package com.perfscope.agent.sender;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.perfscope.agent.buffer.EventBuffer;
import com.perfscope.common.model.AgentConfig;
import com.perfscope.common.model.PerformanceEvent;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicBoolean;

public class KafkaEventSender implements EventSender {

    private static final Logger log = LoggerFactory.getLogger(KafkaEventSender.class);
    private static final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private final AgentConfig config;
    private final EventBuffer buffer;
    private volatile KafkaProducer<String, String> producer;
    private final Thread senderThread;
    private final AtomicBoolean running = new AtomicBoolean(true);
    private final AtomicBoolean producerInitialized = new AtomicBoolean(false);

    public KafkaEventSender(AgentConfig config, EventBuffer buffer) {
        this.config = config;
        this.buffer = buffer;
        this.senderThread = new Thread(this::run, "perfscope-sender");
        this.senderThread.setDaemon(true);
    }

    public void start() {
        senderThread.start();
    }

    private void initProducer() {
        if (producerInitialized.get()) return;
        try {
            Properties props = new Properties();
            props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, config.getKafkaBootstrapServers());
            props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
            props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
            String acks = config.getKafkaAcks();
            props.put(ProducerConfig.ACKS_CONFIG, acks);
            props.put(ProducerConfig.RETRIES_CONFIG, config.getKafkaRetries());
            props.put(ProducerConfig.BATCH_SIZE_CONFIG, config.getKafkaBatchSize());
            props.put(ProducerConfig.LINGER_MS_CONFIG, config.getKafkaLingerMs());
            // Idempotence requires acks=all; disable if acks is not all
            if ("all".equals(acks)) {
                props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, "true");
            }
            props.put(ProducerConfig.COMPRESSION_TYPE_CONFIG, "lz4");
            props.put(ProducerConfig.MAX_BLOCK_MS_CONFIG, 60000);
            props.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, 30000);

            producer = new KafkaProducer<>(props);
            producerInitialized.set(true);
            log.info("[Perfscope] Kafka producer initialized: {}", config.getKafkaBootstrapServers());
        } catch (Exception e) {
            log.error("[Perfscope] Failed to init Kafka producer", e);
        }
    }

    private void run() {
        while (running.get()) {
            try {
                List<PerformanceEvent> batch = buffer.drain(config.getBatchSize(), config.getFlushIntervalMs());
                if (batch.isEmpty()) {
                    continue;
                }
                sendBatch(batch);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.error("[Perfscope] Sender error", e);
            }
        }

        // Flush remaining
        List<PerformanceEvent> remaining = buffer.drainAll();
        if (!remaining.isEmpty()) {
            sendBatch(remaining);
        }

        if (producer != null) {
            producer.close();
        }
    }

    private void sendBatch(List<PerformanceEvent> batch) {
        if (!producerInitialized.get()) {
            initProducer();
        }

        for (PerformanceEvent event : batch) {
            try {
                String json = mapper.writeValueAsString(event);
                String topic = event.isSlow() ? config.getTopicSlow() : config.getTopicRequests();
                String key = event.getProjectId() + ":" + event.getInterfacePath();

                if (producer != null && producerInitialized.get()) {
                    producer.send(new ProducerRecord<>(topic, key, json), (metadata, exception) -> {
                        if (exception != null) {
                            log.warn("[Perfscope] Kafka send failed: {}", exception.getMessage());
                            spillToFile(json);
                        }
                    });
                } else {
                    spillToFile(json);
                }
            } catch (JsonProcessingException e) {
                log.error("[Perfscope] JSON serialize error", e);
            }
        }

        if (producer != null) {
            producer.flush();
        }
    }

    private void spillToFile(String json) {
        if (!config.isSpillEnabled()) return;
        try {
            File dir = new File(config.getSpillDir());
            if (!dir.exists() && !dir.mkdirs()) {
                return;
            }
            String filename = config.getProjectId() + "_" +
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")) + ".spill";
            File file = new File(dir, filename);
            try (PrintWriter pw = new PrintWriter(new FileWriter(file, true))) {
                pw.println(json);
            }
        } catch (IOException e) {
            log.error("[Perfscope] Spill file error", e);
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

    public boolean isRunning() {
        return running.get();
    }
}
