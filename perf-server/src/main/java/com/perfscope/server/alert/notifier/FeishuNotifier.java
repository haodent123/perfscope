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

import java.util.Map;

@Component
public class FeishuNotifier implements Notifier {

    private static final Logger log = LoggerFactory.getLogger(FeishuNotifier.class);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public String getType() {
        return "feishu";
    }

    @Override
    public boolean send(AlertEvent alert, ChannelConfig config) {
        if (config == null || config.getWebhook() == null || config.getWebhook().isBlank()) {
            log.warn("[FeishuNotifier] No webhook configured");
            return false;
        }
        if (!UrlValidator.isAllowed(config.getWebhook())) {
            log.warn("[FeishuNotifier] Webhook URL not allowed: {}", config.getWebhook());
            return false;
        }
        try {
            String title = String.format("[%s] %s", alert.getSeverity(), alert.getRuleName());
            String content = String.format("Project: %s\nInterface: %s\nDuration: %dms (threshold: %dms)\nTrace: %s",
                    alert.getProjectId(), alert.getInterfacePath(),
                    alert.getDurationMs(), alert.getThresholdMs(), alert.getSampleTraceId());

            Map<String, Object> body = Map.of(
                "msg_type", "interactive",
                "card", Map.of(
                    "header", Map.of(
                        "title", Map.of("tag", "plain_text", "content", title),
                        "template", "red"
                    ),
                    "elements", new Object[]{
                        Map.of("tag", "div", "text", Map.of("tag", "plain_text", "content", content))
                    }
                )
            );

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            String json = objectMapper.writeValueAsString(body);
            HttpEntity<String> entity = new HttpEntity<>(json, headers);
            restTemplate.postForEntity(config.getWebhook(), entity, String.class);
            log.info("[FeishuNotifier] Sent alert to webhook");
            return true;
        } catch (Exception e) {
            log.error("[FeishuNotifier] Failed to send", e);
            return false;
        }
    }
}
