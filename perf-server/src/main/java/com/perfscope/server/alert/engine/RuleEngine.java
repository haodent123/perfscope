package com.perfscope.server.alert.engine;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.perfscope.common.model.PerformanceEvent;
import com.perfscope.server.alert.model.AlertPayload;
import com.perfscope.server.alert.model.ChannelConfig;
import com.perfscope.server.alert.model.RuleConfig;
import com.perfscope.server.entity.AlertEvent;
import com.perfscope.server.entity.AlertRule;
import com.perfscope.server.mapper.AlertRuleMapper;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Component
public class RuleEngine {

    private static final Logger log = LoggerFactory.getLogger(RuleEngine.class);

    private final AlertRuleMapper alertRuleMapper;
    private final ObjectMapper objectMapper;
    private final WindowCalculator windowCalculator;
    private final com.perfscope.server.service.RedisService redisService;

    private final ConcurrentHashMap<String, List<AlertRule>> ruleIndex = new ConcurrentHashMap<>();

    public RuleEngine(AlertRuleMapper alertRuleMapper, ObjectMapper objectMapper,
                      WindowCalculator windowCalculator,
                      com.perfscope.server.service.RedisService redisService) {
        this.alertRuleMapper = alertRuleMapper;
        this.objectMapper = objectMapper;
        this.windowCalculator = windowCalculator;
        this.redisService = redisService;
    }

    @PostConstruct
    public void loadRules() {
        reloadAll();
    }

    @Scheduled(fixedRate = 60000)
    public void reloadAll() {
        try {
            List<AlertRule> allRules = alertRuleMapper.selectAllEnabled();
            Map<String, List<AlertRule>> grouped = allRules.stream()
                    .collect(Collectors.groupingBy(AlertRule::getProjectId));
            ruleIndex.clear();
            ruleIndex.putAll(grouped);
            log.info("[RuleEngine] Loaded {} alert rules across {} projects", allRules.size(), grouped.size());
        } catch (Exception e) {
            log.error("[RuleEngine] Failed to reload rules", e);
        }
    }

    public List<AlertEvent> evaluate(String projectId, String interfacePath, List<PerformanceEvent> events) {
        List<AlertRule> rules = ruleIndex.getOrDefault(projectId, Collections.emptyList());
        List<AlertEvent> alerts = new ArrayList<>();

        AlertPayload payload = new AlertPayload(events, projectId, interfacePath);

        for (AlertRule rule : rules) {
            if (!isInSchedule(rule)) {
                continue;
            }

            RuleConfig config = parseRuleConfig(rule.getRuleConfig());
            if (config == null) {
                continue;
            }

            boolean matched = switch (rule.getRuleType()) {
                case "threshold" -> evaluateThreshold(config, payload);
                case "consecutive" -> evaluateConsecutive(rule, config, payload);
                case "window" -> evaluateWindow(rule, config, payload);
                case "trend" -> evaluateTrend(rule, config, payload);
                case "dead" -> evaluateDead(rule, config, payload);
                default -> false;
            };

            if (matched) {
                alerts.add(buildAlertEvent(rule, config, payload));
            }
        }

        return alerts;
    }

    private boolean evaluateThreshold(RuleConfig config, AlertPayload payload) {
        List<RuleConfig.ThresholdCondition> conditions = config.getConditions();
        if (conditions == null || conditions.isEmpty()) {
            return evaluateSingleCondition(config, payload);
        }
        for (RuleConfig.ThresholdCondition condition : conditions) {
            if (matchCondition(condition, payload)) {
                return true;
            }
        }
        return false;
    }

    private boolean evaluateSingleCondition(RuleConfig config, AlertPayload payload) {
        long value = extractFieldValue(config.getField(), payload);
        return compare(value, config.getOperator(), config.getValue());
    }

    private boolean matchCondition(RuleConfig.ThresholdCondition condition, AlertPayload payload) {
        long value = extractFieldValue(condition.getField(), payload);
        return compare(value, condition.getOperator(), condition.getValue());
    }

    private long extractFieldValue(String field, AlertPayload payload) {
        if ("duration_ms".equals(field)) {
            return payload.getMaxDurationMs();
        }
        return 0;
    }

    private boolean compare(long value, String operator, Long threshold) {
        if (threshold == null) return false;
        return switch (operator) {
            case ">" -> value > threshold;
            case ">=" -> value >= threshold;
            case "<" -> value < threshold;
            case "<=" -> value <= threshold;
            case "==", "=" -> value == threshold;
            default -> false;
        };
    }

    private boolean evaluateConsecutive(AlertRule rule, RuleConfig config, AlertPayload payload) {
        int windowSeconds = config.getWindowSeconds() != null ? config.getWindowSeconds() : 300;
        int consecutiveCount = config.getConsecutiveCount() != null ? config.getConsecutiveCount() : 5;

        List<PerformanceEvent> matching = payload.getEvents().stream()
                .filter(e -> compare(e.getDurationMs(), config.getOperator(), config.getValue()))
                .toList();

        if (matching.size() < consecutiveCount) {
            return false;
        }

        String ruleKey = rule.getId() + ":" + payload.getInterfacePath();
        return windowCalculator.checkConsecutive(ruleKey, payload.getProjectId(), consecutiveCount, windowSeconds);
    }

    private boolean evaluateWindow(AlertRule rule, RuleConfig config, AlertPayload payload) {
        int windowSeconds = config.getWindowSeconds() != null ? config.getWindowSeconds() : 300;

        long matchingCount = payload.getEvents().stream()
                .filter(e -> compare(e.getDurationMs(), config.getOperator(), config.getValue()))
                .count();

        double rate = payload.getTotalCount() == 0 ? 0.0 : (matchingCount * 100.0 / payload.getTotalCount());
        double thresholdValue = config.getThresholdValue() != null ? config.getThresholdValue() : 10.0;

        boolean exceedsRate = rate >= thresholdValue;
        if (!exceedsRate) {
            return false;
        }

        String ruleKey = rule.getId() + ":" + payload.getInterfacePath();
        int thresholdCount = (int) Math.ceil(thresholdValue);
        return windowCalculator.checkWindow(ruleKey, payload.getProjectId(), windowSeconds, thresholdCount);
    }

    private boolean evaluateTrend(AlertRule rule, RuleConfig config, AlertPayload payload) {
        // Trend rule: compare current metric against historical baseline stored in Redis
        // If current value exceeds baseline by configured percentage, trigger alert
        double increasePercent = config.getIncreasePercent() != null ? config.getIncreasePercent() : 50.0;
        String baselineKey = "perfscope:trend:baseline:" + rule.getProjectId() + ":" + payload.getInterfacePath();

        // Use local per-key lock for atomic read-modify-write (single-instance safety)
        // TODO: For multi-instance deployments, replace with Redis Lua script
        synchronized (baselineKey.intern()) {
            try {
                Object baselineRaw = redisService.get(baselineKey);
                double baseline;
                if (baselineRaw != null) {
                    baseline = Double.parseDouble(baselineRaw.toString());
                } else {
                    // No baseline yet; compute from current payload and store for next time
                    baseline = payload.getAvgDurationMs();
                    redisService.set(baselineKey, String.valueOf(baseline), 86400);
                    return false;
                }

                if (baseline <= 0) {
                    return false;
                }

                double current = payload.getAvgDurationMs();
                double actualIncrease = ((current - baseline) / baseline) * 100.0;
                boolean triggered = actualIncrease >= increasePercent;

                // Do NOT update baseline when anomalous data triggers an alert
                if (!triggered) {
                    double newBaseline = baseline * 0.7 + current * 0.3;
                    redisService.set(baselineKey, String.valueOf(newBaseline), 86400);
                }

                return triggered;
            } catch (Exception e) {
                log.warn("[RuleEngine] Trend evaluation failed for rule {}: {}", rule.getId(), e.getMessage());
                return false;
            }
        }
    }

    private boolean evaluateDead(AlertRule rule, RuleConfig config, AlertPayload payload) {
        int windowSeconds = config.getWindowSeconds() != null ? config.getWindowSeconds() : 600;
        int minRequests = config.getMinRequests() != null ? config.getMinRequests() : 1;

        String ruleKey = rule.getId() + ":" + payload.getInterfacePath();
        long countInWindow = windowCalculator.getWindowCount(ruleKey, payload.getProjectId(), windowSeconds);

        // Dead detection: if we see events but count is below threshold after window,
        // the dead signal is triggered when window has expired with no events.
        // Simplified: trigger if total events in this batch < min and window shows low activity
        return payload.getTotalCount() < minRequests && countInWindow < minRequests;
    }

    private AlertEvent buildAlertEvent(AlertRule rule, RuleConfig config, AlertPayload payload) {
        AlertEvent event = new AlertEvent();
        event.setRuleId(rule.getId());
        event.setProjectId(rule.getProjectId());
        event.setRuleName(rule.getName());
        event.setRuleType(rule.getRuleType());
        event.setSeverity(determineSeverity(rule, config));
        event.setStatus("FIRING");
        event.setInterfacePath(payload.getInterfacePath());
        event.setDurationMs(payload.getMaxDurationMs());
        event.setThresholdMs(config.getValue() != null ? config.getValue() : 0);
        event.setSampleTraceId(payload.getSampleTraceId());
        event.setSlowCount((int) payload.getSlowCount());
        event.setTotalCount((int) payload.getTotalCount());
        event.setSlowRate(payload.getSlowRate());
        event.setNotified(0);
        return event;
    }

    private String determineSeverity(AlertRule rule, RuleConfig config) {
        if (config.getSeverity() != null) {
            return config.getSeverity();
        }
        return rule.getSeverity() != null ? rule.getSeverity() : "WARNING";
    }

    private RuleConfig parseRuleConfig(String json) {
        try {
            return objectMapper.readValue(json, RuleConfig.class);
        } catch (JsonProcessingException e) {
            log.error("[RuleEngine] Failed to parse rule config: {}", json, e);
            return null;
        }
    }

    private boolean isInSchedule(AlertRule rule) {
        String scheduleType = rule.getScheduleType();
        if (scheduleType == null || "ALWAYS".equals(scheduleType)) {
            return true;
        }

        LocalDateTime now = LocalDateTime.now();
        if ("WORKING_HOURS".equals(scheduleType)) {
            int hour = now.getHour();
            DayOfWeek day = now.getDayOfWeek();
            return day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY
                    && hour >= 9 && hour < 19;
        }

        // CUSTOM schedule not implemented in this phase
        return true;
    }
}
