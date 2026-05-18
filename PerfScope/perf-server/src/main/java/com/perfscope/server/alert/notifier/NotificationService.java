package com.perfscope.server.alert.notifier;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.perfscope.server.alert.model.ChannelConfig;
import com.perfscope.server.entity.AlertEvent;
import com.perfscope.server.mapper.AlertEventMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final Map<String, Notifier> notifierMap;
    private final ObjectMapper objectMapper;
    private final AlertEventMapper alertEventMapper;

    public NotificationService(List<Notifier> notifiers, ObjectMapper objectMapper, AlertEventMapper alertEventMapper) {
        this.notifierMap = notifiers.stream().collect(Collectors.toMap(Notifier::getType, n -> n));
        this.objectMapper = objectMapper;
        this.alertEventMapper = alertEventMapper;
    }

    @Async("notificationExecutor")
    public CompletableFuture<Void> sendNotification(AlertEvent alert, String channelsJson) {
        ChannelConfig config = parseChannels(channelsJson);
        if (config == null || config.getTypes() == null || config.getTypes().isEmpty()) {
            logNotifier(alert, null);
            return CompletableFuture.completedFuture(null);
        }

        List<String> sentChannels = new ArrayList<>();
        for (String type : config.getTypes()) {
            Notifier notifier = notifierMap.get(type);
            if (notifier == null) {
                log.warn("[NotificationService] No notifier found for type: {}", type);
                continue;
            }
            try {
                boolean ok = notifier.send(alert, config);
                if (ok) {
                    sentChannels.add(type);
                }
            } catch (Exception e) {
                log.error("[NotificationService] Notifier {} failed for alert {}", type, alert.getId(), e);
            }
        }

        if (sentChannels.isEmpty()) {
            logNotifier(alert, null);
        }

        // Update notified status
        alert.setNotified(sentChannels.isEmpty() ? 0 : 1);
        try {
            alert.setNotifyChannels(objectMapper.writeValueAsString(sentChannels));
        } catch (JsonProcessingException e) {
            alert.setNotifyChannels(String.join(",", sentChannels));
        }
        alertEventMapper.updateById(alert);

        return CompletableFuture.completedFuture(null);
    }

    private void logNotifier(AlertEvent alert, ChannelConfig ignored) {
        Notifier logNotifier = notifierMap.get("log");
        if (logNotifier != null) {
            logNotifier.send(alert, null);
        }
    }

    private ChannelConfig parseChannels(String json) {
        try {
            return objectMapper.readValue(json, ChannelConfig.class);
        } catch (Exception e) {
            log.error("[NotificationService] Failed to parse channels: {}", json, e);
            return null;
        }
    }
}
