package com.perfscope.server.alert.service;

import com.perfscope.server.alert.engine.ThrottleService;
import com.perfscope.server.alert.notifier.NotificationService;
import com.perfscope.server.entity.AlertEvent;
import com.perfscope.server.mapper.AlertEventMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AutoRecoveryChecker {

    private static final Logger log = LoggerFactory.getLogger(AutoRecoveryChecker.class);

    private final AlertEventMapper alertEventMapper;
    private final ThrottleService throttleService;
    private final NotificationService notificationService;

    public AutoRecoveryChecker(AlertEventMapper alertEventMapper, ThrottleService throttleService,
                               NotificationService notificationService) {
        this.alertEventMapper = alertEventMapper;
        this.throttleService = throttleService;
        this.notificationService = notificationService;
    }

    @Scheduled(fixedRate = 60000)
    public void checkRecovery() {
        try {
            List<AlertEvent> activeAlerts = alertEventMapper.selectActiveAlerts();
            if (activeAlerts.isEmpty()) {
                return;
            }

            long now = System.currentTimeMillis();
            for (AlertEvent alert : activeAlerts) {
                // If no update for 10 minutes (2 * default 5min window), auto-resolve
                long lastUpdate = alert.getUpdatedAt() != null
                        ? alert.getUpdatedAt().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                        : alert.getCreatedAt().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();

                if (now - lastUpdate > 600_000) { // 10 minutes
                    int rows = alertEventMapper.resolve(alert.getId(), "AUTO_RECOVERY");
                    if (rows > 0) {
                        log.info("[AutoRecovery] Alert {} auto-resolved after 10min inactivity", alert.getId());
                        alert.setStatus("RESOLVED");
                        notificationService.sendNotification(alert, "{\"types\": [\"log\"]}");
                        throttleService.clearSilence(String.valueOf(alert.getRuleId()), alert.getInterfacePath());
                    }
                }
            }
        } catch (Exception e) {
            log.error("[AutoRecovery] Check failed", e);
        }
    }
}
