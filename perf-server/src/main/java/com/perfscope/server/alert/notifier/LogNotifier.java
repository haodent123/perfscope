package com.perfscope.server.alert.notifier;

import com.perfscope.server.alert.model.ChannelConfig;
import com.perfscope.server.entity.AlertEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LogNotifier implements Notifier {

    private static final Logger log = LoggerFactory.getLogger(LogNotifier.class);

    @Override
    public String getType() {
        return "log";
    }

    @Override
    public boolean send(AlertEvent alert, ChannelConfig config) {
        log.warn("[ALERT] [{}] {} | project={} interface={} | duration={}ms threshold={}ms | status={} | traceId={}",
                alert.getSeverity(),
                alert.getRuleName(),
                alert.getProjectId(),
                alert.getInterfacePath(),
                alert.getDurationMs(),
                alert.getThresholdMs(),
                alert.getStatus(),
                alert.getSampleTraceId());
        return true;
    }
}
