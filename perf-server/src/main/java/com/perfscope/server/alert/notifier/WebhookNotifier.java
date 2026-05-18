package com.perfscope.server.alert.notifier;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.perfscope.server.alert.model.ChannelConfig;
import com.perfscope.server.entity.AlertEvent;
import com.perfscope.server.util.UrlValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Component
public class WebhookNotifier implements Notifier {

    private static final Logger log = LoggerFactory.getLogger(WebhookNotifier.class);

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper;

    public WebhookNotifier(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public String getType() {
        return "webhook";
    }

    @Override
    public boolean send(AlertEvent alert, ChannelConfig config) {
        String url = config.getUrl();
        if (url == null || url.isBlank()) {
            log.warn("[WebhookNotifier] Missing URL for alert {}", alert.getId());
            return false;
        }
        if (!UrlValidator.isAllowed(url)) {
            log.warn("[WebhookNotifier] URL not allowed for alert {}: {}", alert.getId(), url);
            return false;
        }

        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("eventType", "alert.firing");
            payload.put("timestamp", alert.getCreatedAt() != null ? alert.getCreatedAt().toString() : "");
            payload.put("ruleId", alert.getRuleId());
            payload.put("ruleName", alert.getRuleName());
            payload.put("severity", alert.getSeverity());
            payload.put("projectId", alert.getProjectId());
            payload.put("interfacePath", alert.getInterfacePath());
            payload.put("durationMs", alert.getDurationMs());
            payload.put("thresholdMs", alert.getThresholdMs());
            payload.put("sampleTraceId", alert.getSampleTraceId());
            payload.put("status", alert.getStatus());

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            if (config.getHeaders() != null) {
                config.getHeaders().forEach(headers::set);
            }

            HttpEntity<String> request = new HttpEntity<>(
                    objectMapper.writeValueAsString(payload), headers);

            restTemplate.postForEntity(url, request, String.class);
            log.info("[WebhookNotifier] Sent alert {} to {}", alert.getId(), url);
            return true;
        } catch (Exception e) {
            log.error("[WebhookNotifier] Failed to send alert {} to {}", alert.getId(), url, e);
            return false;
        }
    }
}
