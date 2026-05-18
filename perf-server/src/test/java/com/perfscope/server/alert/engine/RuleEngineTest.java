package com.perfscope.server.alert.engine;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.perfscope.common.model.PerformanceEvent;
import com.perfscope.server.entity.AlertEvent;
import com.perfscope.server.entity.AlertRule;
import com.perfscope.server.mapper.AlertRuleMapper;
import com.perfscope.server.service.RedisService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RuleEngineTest {

    private AlertRuleMapper alertRuleMapper;
    private WindowCalculator windowCalculator;
    private RuleEngine ruleEngine;
    private ObjectMapper objectMapper;
    private RedisService redisService;

    @BeforeEach
    void setUp() {
        alertRuleMapper = mock(AlertRuleMapper.class);
        windowCalculator = mock(WindowCalculator.class);
        redisService = mock(RedisService.class);
        objectMapper = new ObjectMapper();
        ruleEngine = new RuleEngine(alertRuleMapper, objectMapper, windowCalculator, redisService);
    }

    @Test
    void testThresholdRuleMatch() {
        AlertRule rule = new AlertRule();
        rule.setId(1L);
        rule.setProjectId("proj1");
        rule.setName("Duration > 3000ms");
        rule.setRuleType("threshold");
        rule.setRuleConfig("{\"field\":\"duration_ms\",\"operator\":\">\",\"value\":3000,\"severity\":\"WARNING\"}");
        rule.setSeverity("WARNING");
        rule.setEnabled(1);

        when(alertRuleMapper.selectAllEnabled()).thenReturn(List.of(rule));
        ruleEngine.loadRules();

        PerformanceEvent event = createEvent(5000);
        List<AlertEvent> alerts = ruleEngine.evaluate("proj1", "/api/test", List.of(event));

        assertEquals(1, alerts.size());
        assertEquals("FIRING", alerts.get(0).getStatus());
        assertEquals("WARNING", alerts.get(0).getSeverity());
    }

    @Test
    void testThresholdRuleNoMatch() {
        AlertRule rule = new AlertRule();
        rule.setId(1L);
        rule.setProjectId("proj1");
        rule.setName("Duration > 3000ms");
        rule.setRuleType("threshold");
        rule.setRuleConfig("{\"field\":\"duration_ms\",\"operator\":\">\",\"value\":3000,\"severity\":\"WARNING\"}");
        rule.setSeverity("WARNING");
        rule.setEnabled(1);

        when(alertRuleMapper.selectAllEnabled()).thenReturn(List.of(rule));
        ruleEngine.loadRules();

        PerformanceEvent event = createEvent(1000);
        List<AlertEvent> alerts = ruleEngine.evaluate("proj1", "/api/test", List.of(event));

        assertTrue(alerts.isEmpty());
    }

    @Test
    void testConsecutiveRuleMatch() {
        AlertRule rule = new AlertRule();
        rule.setId(1L);
        rule.setProjectId("proj1");
        rule.setName("5 consecutive > 1000ms");
        rule.setRuleType("consecutive");
        rule.setRuleConfig("{\"field\":\"duration_ms\",\"operator\":\">\",\"value\":1000,\"consecutiveCount\":5,\"windowSeconds\":300,\"severity\":\"WARNING\"}");
        rule.setSeverity("WARNING");
        rule.setEnabled(1);

        when(alertRuleMapper.selectAllEnabled()).thenReturn(List.of(rule));
        when(windowCalculator.checkConsecutive(any(), any(), anyInt(), anyInt())).thenReturn(true);
        ruleEngine.loadRules();

        List<PerformanceEvent> events = List.of(
                createEvent(1500), createEvent(1500), createEvent(1500),
                createEvent(1500), createEvent(1500)
        );
        List<AlertEvent> alerts = ruleEngine.evaluate("proj1", "/api/test", events);

        assertEquals(1, alerts.size());
    }

    @Test
    void testWindowRuleMatch() {
        AlertRule rule = new AlertRule();
        rule.setId(1L);
        rule.setProjectId("proj1");
        rule.setName("Slow rate > 10% in 5min");
        rule.setRuleType("window");
        rule.setRuleConfig("{\"field\":\"duration_ms\",\"operator\":\">\",\"value\":1000,\"windowSeconds\":300,\"thresholdType\":\"percentage\",\"thresholdValue\":10.0,\"severity\":\"WARNING\"}");
        rule.setSeverity("WARNING");
        rule.setEnabled(1);

        when(alertRuleMapper.selectAllEnabled()).thenReturn(List.of(rule));
        when(windowCalculator.checkWindow(any(), any(), anyInt(), anyInt())).thenReturn(true);
        ruleEngine.loadRules();

        // 20 events, 5 slow = 25% > 10%
        List<PerformanceEvent> events = List.of(
                createEvent(500), createEvent(500), createEvent(500),
                createEvent(500), createEvent(500), createEvent(500),
                createEvent(500), createEvent(500), createEvent(500),
                createEvent(500), createEvent(500), createEvent(500),
                createEvent(500), createEvent(500), createEvent(500),
                createEvent(1500), createEvent(1500), createEvent(1500),
                createEvent(1500), createEvent(1500)
        );
        List<AlertEvent> alerts = ruleEngine.evaluate("proj1", "/api/test", events);

        assertEquals(1, alerts.size());
    }

    @Test
    void testDeadRuleMatch() {
        AlertRule rule = new AlertRule();
        rule.setId(1L);
        rule.setProjectId("proj1");
        rule.setName("No requests in 10min");
        rule.setRuleType("dead");
        rule.setRuleConfig("{\"windowSeconds\":600,\"minRequests\":1,\"severity\":\"WARNING\"}");
        rule.setSeverity("WARNING");
        rule.setEnabled(1);

        when(alertRuleMapper.selectAllEnabled()).thenReturn(List.of(rule));
        when(windowCalculator.getWindowCount(any(), any(), anyInt())).thenReturn(0L);
        ruleEngine.loadRules();

        List<AlertEvent> alerts = ruleEngine.evaluate("proj1", "/api/test", Collections.emptyList());

        assertEquals(1, alerts.size());
    }

    @Test
    void testTrendRuleNotImplemented() {
        AlertRule rule = new AlertRule();
        rule.setId(1L);
        rule.setProjectId("proj1");
        rule.setName("P95 trend");
        rule.setRuleType("trend");
        rule.setRuleConfig("{\"metric\":\"p95_duration_ms\",\"compareWith\":\"yesterday_same_time\",\"operator\":\">\",\"ratio\":2.0,\"severity\":\"WARNING\"}");
        rule.setSeverity("WARNING");
        rule.setEnabled(1);

        when(alertRuleMapper.selectAllEnabled()).thenReturn(List.of(rule));
        ruleEngine.loadRules();

        List<AlertEvent> alerts = ruleEngine.evaluate("proj1", "/api/test", List.of(createEvent(5000)));
        assertTrue(alerts.isEmpty());
    }

    @Test
    void testWorkingHoursSchedule() {
        AlertRule rule = new AlertRule();
        rule.setId(1L);
        rule.setProjectId("proj1");
        rule.setName("Working hours only");
        rule.setRuleType("threshold");
        rule.setRuleConfig("{\"field\":\"duration_ms\",\"operator\":\">\",\"value\":1000,\"severity\":\"WARNING\"}");
        rule.setSeverity("WARNING");
        rule.setEnabled(1);
        rule.setScheduleType("WORKING_HOURS");

        when(alertRuleMapper.selectAllEnabled()).thenReturn(List.of(rule));
        ruleEngine.loadRules();

        List<AlertEvent> alerts = ruleEngine.evaluate("proj1", "/api/test", List.of(createEvent(5000)));
        // Result depends on current time; test exists to verify no exception
        assertNotNull(alerts);
    }

    private PerformanceEvent createEvent(long durationMs) {
        PerformanceEvent event = new PerformanceEvent();
        event.setTraceId("trace-" + System.nanoTime());
        event.setProjectId("proj1");
        event.setInterfacePath("/api/test");
        event.setHttpMethod("GET");
        event.setDurationMs(durationMs);
        event.setTimestamp(Instant.now());
        return event;
    }
}
