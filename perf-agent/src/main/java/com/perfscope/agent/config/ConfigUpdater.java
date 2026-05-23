package com.perfscope.agent.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.perfscope.common.model.AgentConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class ConfigUpdater {

    private static final Logger log = LoggerFactory.getLogger(ConfigUpdater.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    private final AgentConfig currentConfig;
    private final ScheduledExecutorService scheduler;
    private volatile boolean running = true;

    public ConfigUpdater(AgentConfig config) {
        this.currentConfig = config;
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "perfscope-config-updater");
            t.setDaemon(true);
            return t;
        });
    }

    public void start() {
        String sseUrl = currentConfig.getConfigServerUrl();
        if (sseUrl == null || sseUrl.trim().isEmpty()) {
            log.debug("[ConfigUpdater] No config server URL, using static config");
            return;
        }

        scheduler.submit(() -> {
            try {
                connectSse(sseUrl);
            } catch (Exception e) {
                log.warn("[ConfigUpdater] SSE failed, falling back to polling: {}", e.getMessage());
                scheduler.scheduleAtFixedRate(this::pollConfig, 10, 10, TimeUnit.SECONDS);
            }
        });
    }

    public void shutdown() {
        running = false;
        scheduler.shutdown();
    }

    private void connectSse(String urlStr) throws Exception {
        URL url = new URL(urlStr + "/api/agent/config-stream/" + currentConfig.getProjectId());
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setReadTimeout(0);
        conn.setConnectTimeout(5000);

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
            String line;
            StringBuilder eventData = new StringBuilder();
            while (running && (line = reader.readLine()) != null) {
                if (line.startsWith("data:")) {
                    eventData.append(line.substring(5).trim());
                } else if (line.isEmpty() && eventData.length() > 0) {
                    processConfig(eventData.toString());
                    eventData.setLength(0);
                }
            }
        }
    }

    private void pollConfig() {
        try {
            String urlStr = currentConfig.getConfigServerUrl();
            if (urlStr == null) return;
            URL url = new URL(urlStr + "/api/config/projects/" + currentConfig.getProjectId());
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(3000);
            conn.setReadTimeout(3000);

            if (conn.getResponseCode() == 200) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                    String response = reader.lines().reduce("", String::concat);
                    processConfig(response);
                }
            }
        } catch (Exception e) {
            log.debug("[ConfigUpdater] Poll failed: {}", e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private void processConfig(String json) {
        try {
            Map<String, Object> config = objectMapper.readValue(json, Map.class);
            Number threshold = (Number) config.get("defaultThresholdMs");
            if (threshold != null) {
                currentConfig.setDefaultThresholdMs(threshold.longValue());
            }
            List<Map<String, Object>> interfaces = (List<Map<String, Object>>) config.get("interfaces");
            if (interfaces != null) {
                log.info("[ConfigUpdater] Config updated: threshold={}, interfaces={}",
                        currentConfig.getDefaultThresholdMs(), interfaces.size());
            }
        } catch (Exception e) {
            log.warn("[ConfigUpdater] Failed to parse config: {}", e.getMessage());
        }
    }
}
