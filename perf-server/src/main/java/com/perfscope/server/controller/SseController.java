package com.perfscope.server.controller;

import com.perfscope.server.entity.InterfaceConfig;
import com.perfscope.server.entity.ProjectConfig;
import com.perfscope.server.mapper.InterfaceConfigMapper;
import com.perfscope.server.mapper.ProjectConfigMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import jakarta.annotation.PostConstruct;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/agent")
public class SseController {

    private static final Logger log = LoggerFactory.getLogger(SseController.class);
    private static final Map<String, SseEmitter> emitters = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

    private final ProjectConfigMapper projectConfigMapper;
    private final InterfaceConfigMapper interfaceConfigMapper;

    public SseController(ProjectConfigMapper projectConfigMapper,
                         InterfaceConfigMapper interfaceConfigMapper) {
        this.projectConfigMapper = projectConfigMapper;
        this.interfaceConfigMapper = interfaceConfigMapper;
    }

    @GetMapping(value = "/config-stream/{projectId}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter configStream(@PathVariable String projectId) {
        SseEmitter emitter = new SseEmitter(1800000L); // 30 minutes timeout
        emitters.put(projectId, emitter);

        emitter.onCompletion(() -> emitters.remove(projectId));
        emitter.onTimeout(() -> emitters.remove(projectId));
        emitter.onError(e -> emitters.remove(projectId));

        // Send initial config
        sendConfig(projectId, emitter);
        return emitter;
    }

    @PostConstruct
    public void start() {
        scheduler.scheduleAtFixedRate(this::checkAndPush, 10, 10, TimeUnit.SECONDS);
    }

    // Background task: check config changes every 10s and push to connected agents
    public void checkAndPush() {
        for (String projectId : emitters.keySet()) {
            SseEmitter emitter = emitters.get(projectId);
            if (emitter != null) {
                sendConfig(projectId, emitter);
            }
        }
    }

    private void sendConfig(String projectId, SseEmitter emitter) {
        try {
            ProjectConfig project = projectConfigMapper.selectOne(
                    new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<ProjectConfig>()
                            .eq("project_id", projectId));
            List<InterfaceConfig> interfaces = interfaceConfigMapper.selectList(
                    new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<InterfaceConfig>()
                            .eq("project_id", projectId));

            Map<String, Object> config = Map.of(
                    "projectId", projectId,
                    "defaultThresholdMs", project != null ? project.getDefaultThresholdMs() : 1000,
                    "interfaces", interfaces.stream().map(i -> Map.of(
                            "path", i.getInterfacePath(),
                            "method", i.getHttpMethod(),
                            "thresholdMs", i.getThresholdMs(),
                            "stacktraceThresholdMs", i.getStacktraceThresholdMs(),
                            "samplingRate", i.getSamplingRate()
                    )).toList()
            );

            emitter.send(SseEmitter.event()
                    .name("config")
                    .data(config));
        } catch (IOException e) {
            log.warn("[SSE] Failed to send config to {}, removing emitter", projectId);
            emitters.remove(projectId);
        }
    }
}
