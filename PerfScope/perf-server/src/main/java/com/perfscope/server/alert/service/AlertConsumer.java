package com.perfscope.server.alert.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.perfscope.common.model.PerformanceEvent;
import com.perfscope.server.alert.engine.RuleEngine;
import com.perfscope.server.alert.engine.ThrottleService;
import com.perfscope.server.alert.notifier.NotificationService;
import com.perfscope.server.entity.AlertEvent;
import com.perfscope.server.entity.AlertRule;
import com.perfscope.server.mapper.AlertEventMapper;
import com.perfscope.server.mapper.AlertRuleMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class AlertConsumer {

    private static final Logger log = LoggerFactory.getLogger(AlertConsumer.class);

    private final ObjectMapper objectMapper;
    private final RuleEngine ruleEngine;
    private final ThrottleService throttleService;
    private final AlertEventMapper alertEventMapper;
    private final AlertRuleMapper alertRuleMapper;
    private final NotificationService notificationService;

    public AlertConsumer(ObjectMapper objectMapper, RuleEngine ruleEngine, ThrottleService throttleService,
                         AlertEventMapper alertEventMapper, AlertRuleMapper alertRuleMapper,
                         NotificationService notificationService) {
        this.objectMapper = objectMapper;
        this.ruleEngine = ruleEngine;
        this.throttleService = throttleService;
        this.alertEventMapper = alertEventMapper;
        this.alertRuleMapper = alertRuleMapper;
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = "${perf.alert.topic:perf.slow-requests.v1}", groupId = "perfscope-alert",
            containerFactory = "batchKafkaListenerContainerFactory")
    public void consume(List<ConsumerRecord<String, String>> records, Acknowledgment ack) {
        try {
            List<PerformanceEvent> events = new ArrayList<>();
            for (ConsumerRecord<String, String> record : records) {
                try {
                    PerformanceEvent event = objectMapper.readValue(record.value(), PerformanceEvent.class);
                    events.add(event);
                } catch (Exception e) {
                    log.error("[AlertConsumer] Failed to parse event: {}", record.value(), e);
                }
            }

            if (events.isEmpty()) {
                ack.acknowledge();
                return;
            }

            // Group by project + interface
            Map<String, Map<String, List<PerformanceEvent>>> grouped = events.stream()
                    .collect(Collectors.groupingBy(
                            PerformanceEvent::getProjectId,
                            Collectors.groupingBy(PerformanceEvent::getInterfacePath)));

            for (Map.Entry<String, Map<String, List<PerformanceEvent>>> projectEntry : grouped.entrySet()) {
                String projectId = projectEntry.getKey();
                for (Map.Entry<String, List<PerformanceEvent>> interfaceEntry : projectEntry.getValue().entrySet()) {
                    String interfacePath = interfaceEntry.getKey();
                    List<PerformanceEvent> batch = interfaceEntry.getValue();

                    List<AlertEvent> alerts = ruleEngine.evaluate(projectId, interfacePath, batch);
                    for (AlertEvent alert : alerts) {
                        processAlert(alert);
                    }
                }
            }

            ack.acknowledge();
        } catch (Exception e) {
            log.error("[AlertConsumer] Batch processing failed", e);
        }
    }

    private void processAlert(AlertEvent alert) {
        try {
            String ruleIdStr = String.valueOf(alert.getRuleId());
            String targetKey = alert.getInterfacePath();

            // Load rule to get channels and throttle config
            AlertRule rule = alertRuleMapper.selectById(alert.getRuleId());
            if (rule == null) {
                log.warn("[AlertConsumer] Rule {} not found, skipping alert", alert.getRuleId());
                return;
            }

            // Check silence
            if (throttleService.isSilenced(ruleIdStr, targetKey)) {
                log.debug("[AlertConsumer] Alert silenced for rule={}, interface={}", ruleIdStr, targetKey);
                return;
            }

            // Check if there's already an active alert for this rule
            AlertEvent existing = alertEventMapper.selectLatestActiveByRule(alert.getRuleId());
            if (existing != null) {
                // Update existing alert counters instead of creating a new one
                existing.setSlowCount(existing.getSlowCount() + alert.getSlowCount());
                existing.setTotalCount(existing.getTotalCount() + alert.getTotalCount());
                existing.setSlowRate(alert.getSlowRate());
                existing.setDurationMs(Math.max(existing.getDurationMs(), alert.getDurationMs()));
                alertEventMapper.updateById(existing);
                return;
            }

            // Save new alert
            alertEventMapper.insert(alert);

            // Check throttle before notification
            int throttleMinutes = rule.getThrottleMinutes() != null ? rule.getThrottleMinutes() : 10;
            if (!throttleService.shouldSend(ruleIdStr, targetKey, throttleMinutes)) {
                log.debug("[AlertConsumer] Alert throttled for rule={}, interface={}", ruleIdStr, targetKey);
                return;
            }

            // Send notification async with rule channels
            String channels = rule.getChannels() != null ? rule.getChannels() : "{\"types\": [\"log\"]}";
            notificationService.sendNotification(alert, channels);

        } catch (Exception e) {
            log.error("[AlertConsumer] Failed to process alert for rule={}", alert.getRuleId(), e);
        }
    }
}
