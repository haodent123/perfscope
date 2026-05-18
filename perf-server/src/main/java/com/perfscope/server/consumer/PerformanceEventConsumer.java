package com.perfscope.server.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.perfscope.common.model.PerformanceEvent;
import com.perfscope.server.config.PerfscopeProperties;
import com.perfscope.server.entity.SlowRequestLog;
import com.perfscope.server.mapper.SlowRequestLogMapper;
import com.perfscope.server.service.SlowRequestEsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;

@Component
public class PerformanceEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(PerformanceEventConsumer.class);

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final MinuteAggregator minuteAggregator;
    private final SlowRequestLogMapper slowRequestLogMapper;
    private final SlowRequestEsService slowRequestEsService;
    private final PerfscopeProperties properties;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public PerformanceEventConsumer(MinuteAggregator minuteAggregator,
                                     SlowRequestLogMapper slowRequestLogMapper,
                                     SlowRequestEsService slowRequestEsService,
                                     PerfscopeProperties properties,
                                     KafkaTemplate<String, String> kafkaTemplate) {
        this.minuteAggregator = minuteAggregator;
        this.slowRequestLogMapper = slowRequestLogMapper;
        this.slowRequestEsService = slowRequestEsService;
        this.properties = properties;
        this.kafkaTemplate = kafkaTemplate;
    }

    @KafkaListener(topics = "#{@perfscopeProperties.consumer.topics.split(',')}",
                   groupId = "${spring.kafka.consumer.group-id}")
    public void consume(@Payload String message,
                        @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
                        Acknowledgment ack) {
        try {
            PerformanceEvent event = objectMapper.readValue(message, PerformanceEvent.class);

            // 1. Minute-level aggregation (always)
            minuteAggregator.accumulate(event);

            // 2. Slow request detail
            if (event.isSlow()) {
                SlowRequestLog entity = buildSlowRequestLog(event);
                if (properties.getStorage().isMysqlEnabled()) {
                    slowRequestLogMapper.insert(entity);
                }
                if (properties.getStorage().isEsEnabled()) {
                    slowRequestEsService.index(entity);
                }
            }

            if (ack != null) {
                ack.acknowledge();
            }
        } catch (Exception e) {
            log.error("[Perfscope] Failed to process message from {}: {}", topic, message, e);
            // Send to Dead Letter Topic for manual inspection
            try {
                kafkaTemplate.send(topic + ".dlt", message);
                log.warn("[Perfscope] Message sent to DLT: {}.dlt", topic);
            } catch (Exception dltEx) {
                log.error("[Perfscope] Failed to send message to DLT", dltEx);
            }
            // Still ack to avoid infinite retry loop; DLT holds the failed message
            if (ack != null) {
                ack.acknowledge();
            }
        }
    }

    private SlowRequestLog buildSlowRequestLog(PerformanceEvent event) {
        SlowRequestLog entity = new SlowRequestLog();
        entity.setTraceId(event.getTraceId());
        entity.setProjectId(event.getProjectId());
        entity.setInterfacePath(event.getInterfacePath());
        entity.setHttpMethod(event.getHttpMethod());
        entity.setStatusCode(event.getStatusCode());
        entity.setDurationMs(event.getDurationMs());
        entity.setThresholdMs(event.getThresholdMs());
        entity.setRequestParams(event.getRequestParams());
        entity.setStackTrace(event.getStackTrace());
        entity.setClientIp(event.getClientIp());
        entity.setAgentVersion(event.getAgentVersion());
        entity.setCreatedAt(event.getTimestamp() != null
                ? LocalDateTime.ofInstant(event.getTimestamp(), ZoneId.systemDefault())
                : LocalDateTime.now());
        return entity;
    }
}
