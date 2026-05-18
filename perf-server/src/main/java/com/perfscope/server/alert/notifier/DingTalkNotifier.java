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
public class DingTalkNotifier implements Notifier {

    private static final Logger log = LoggerFactory.getLogger(DingTalkNotifier.class);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public String getType() {
        return "dingtalk";
    }

    @Override
    public boolean send(AlertEvent alert, ChannelConfig config) {
        if (config == null || config.getWebhook() == null || config.getWebhook().isBlank()) {
            log.warn("[DingTalkNotifier] No webhook configured");
            return false;
        }
        if (!UrlValidator.isAllowed(config.getWebhook())) {
            log.warn("[DingTalkNotifier] Webhook URL not allowed: {}", config.getWebhook());
            return false;
        }
        try {
            String title = String.format("[%s] %s", alert.getSeverity(), alert.getRuleName());
            String text = String.format("**Project:** %s\n**Interface:** %s\n**Duration:** %dms (threshold: %dms)\n**Trace:** %s",
                    alert.getProjectId(), alert.getInterfacePath(),
                    alert.getDurationMs(), alert.getThresholdMs(), alert.getSampleTraceId());

            Map<String, Object> body = Map.of(
                "msgtype", "markdown",
                "markdown", Map.of("title", title, "text", text)
            );

            String url = config.getWebhook();
            if (config.getSecret() != null && !config.getSecret().isBlank()) {
                long timestamp = System.currentTimeMillis();
                String sign = calculateSign(timestamp, config.getSecret());
                url = url + "&timestamp=" + timestamp + "&sign=" + sign;
            }

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            String json = objectMapper.writeValueAsString(body);
            HttpEntity<String> entity = new HttpEntity<>(json, headers);
            restTemplate.postForEntity(url, entity, String.class);
            log.info("[DingTalkNotifier] Sent alert to webhook");
            return true;
        } catch (Exception e) {
            log.error("[DingTalkNotifier] Failed to send", e);
            return false;
        }
    }

    private String calculateSign(long timestamp, String secret) throws Exception {
        String stringToSign = timestamp + "\n" + secret;
        javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
        mac.init(new javax.crypto.spec.SecretKeySpec(secret.getBytes("UTF-8"), "HmacSHA256"));
        byte[] signData = mac.doFinal(stringToSign.getBytes("UTF-8"));
        return java.net.URLEncoder.encode(java.util.Base64.getEncoder().encodeToString(signData), "UTF-8");
    }
}
