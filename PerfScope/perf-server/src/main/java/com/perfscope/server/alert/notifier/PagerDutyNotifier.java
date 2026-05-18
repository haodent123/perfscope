package com.perfscope.server.alert.notifier;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.perfscope.server.alert.model.ChannelConfig;
import com.perfscope.server.entity.AlertEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Component
public class PagerDutyNotifier implements Notifier {

    private static final Logger log = LoggerFactory.getLogger(PagerDutyNotifier.class);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public String getType() {
        return "pagerduty";
    }

    @Override
    public boolean send(AlertEvent alert, ChannelConfig config) {
        if (config == null || config.getIntegrationKey() == null || config.getIntegrationKey().isBlank()) {
            log.warn("[PagerDutyNotifier] No integration key configured");
            return false;
        }
        try {
            String title = String.format("[%s] %s", alert.getSeverity(), alert.getRuleName());
            String content = String.format("Project: %s | Interface: %s | Duration: %dms | Trace: %s",
                    alert.getProjectId(), alert.getInterfacePath(),
                    alert.getDurationMs(), alert.getSampleTraceId());

            Map<String, Object> body = Map.of(
                "routing_key", config.getIntegrationKey(),
                "event_action", "trigger",
                "dedup_key", alert.getId() != null ? alert.getId().toString() : title,
                "payload", Map.of(
                    "summary", title,
                    "severity", config.getSeverity() != null ? config.getSeverity().toLowerCase() : "warning",
                    "source", "perfscope",
                    "custom_details", Map.of("detail", content)
                )
            );

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            String json = objectMapper.writeValueAsString(body);
            HttpEntity<String> entity = new HttpEntity<>(json, headers);
            restTemplate.postForEntity("https://events.pagerduty.com/v2/enqueue", entity, String.class);
            log.info("[PagerDutyNotifier] Sent alert to PagerDuty");
            return true;
        } catch (Exception e) {
            log.error("[PagerDutyNotifier] Failed to send", e);
            return false;
        }
    }
}
