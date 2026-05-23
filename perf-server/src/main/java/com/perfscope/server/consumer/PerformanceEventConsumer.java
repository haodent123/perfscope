package com.perfscope.server.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.perfscope.common.model.PerformanceEvent;
import com.perfscope.server.config.PerfscopeProperties;
import com.perfscope.server.entity.SlowRequestLog;
import com.perfscope.server.entity.InterfaceConfig;
import com.perfscope.server.entity.ProjectConfig;
import com.perfscope.server.mapper.InterfaceConfigMapper;
import com.perfscope.server.mapper.ProjectConfigMapper;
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
    private final InterfaceConfigMapper interfaceConfigMapper;
    private final ProjectConfigMapper projectConfigMapper;
    private final SlowRequestEsService slowRequestEsService;
    private final PerfscopeProperties properties;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public PerformanceEventConsumer(MinuteAggregator minuteAggregator,
                                     SlowRequestLogMapper slowRequestLogMapper,
                                     InterfaceConfigMapper interfaceConfigMapper,
                                     ProjectConfigMapper projectConfigMapper,
                                     SlowRequestEsService slowRequestEsService,
                                     PerfscopeProperties properties,
                                     KafkaTemplate<String, String> kafkaTemplate) {
        this.minuteAggregator = minuteAggregator;
        this.slowRequestLogMapper = slowRequestLogMapper;
        this.interfaceConfigMapper = interfaceConfigMapper;
        this.projectConfigMapper = projectConfigMapper;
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

            // 2. Auto-create interface config if not exists
            ensureInterfaceConfig(event);

            // 3. Slow request detail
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

    private void ensureInterfaceConfig(PerformanceEvent event) {
        try {
            // Auto-create project if not exists
            ensureProject(event.getProjectId());

            com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<InterfaceConfig> qw =
                    new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
            qw.eq("project_id", event.getProjectId());
            qw.eq("interface_path", event.getInterfacePath());
            qw.eq("http_method", event.getHttpMethod());
            InterfaceConfig existing = interfaceConfigMapper.selectOne(qw);
            if (existing == null) {
                InterfaceConfig cfg = new InterfaceConfig();
                cfg.setProjectId(event.getProjectId());
                cfg.setInterfacePath(event.getInterfacePath());
                cfg.setHttpMethod(event.getHttpMethod());
                cfg.setThresholdMs(1000L);
                cfg.setStacktraceThresholdMs(5000L);
                cfg.setSamplingRate(1.0);
                cfg.setAlertEnabled(1);
                interfaceConfigMapper.insert(cfg);
                log.info("[Perfscope] Auto-created interface config: {} {}", event.getInterfacePath(), event.getHttpMethod());
            }
        } catch (Exception e) {
            // Ignore duplicate-key races; config already exists
            if (!e.getMessage().toLowerCase().contains("duplicate")) {
                log.warn("[Perfscope] Failed to ensure interface config for {} {}", event.getInterfacePath(), event.getHttpMethod(), e);
            }
        }
    }

    private void ensureProject(String projectId) {
        try {
            com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<ProjectConfig> qw =
                    new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<>();
            qw.eq("project_id", projectId);
            ProjectConfig existing = projectConfigMapper.selectOne(qw);
            if (existing == null) {
                ProjectConfig project = new ProjectConfig();
                project.setProjectId(projectId);
                project.setProjectName(projectId);
                project.setDescription("Auto-created project");
                project.setDefaultThresholdMs(1000L);
                projectConfigMapper.insert(project);
                log.info("[Perfscope] Auto-created project: {}", projectId);
            }
        } catch (Exception e) {
            if (!e.getMessage().toLowerCase().contains("duplicate")) {
                log.warn("[Perfscope] Failed to ensure project: {}", projectId, e);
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
