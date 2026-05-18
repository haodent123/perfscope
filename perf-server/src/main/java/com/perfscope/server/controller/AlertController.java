package com.perfscope.server.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.perfscope.server.entity.AlertEvent;
import com.perfscope.server.entity.AlertRule;
import com.perfscope.server.mapper.AlertEventMapper;
import com.perfscope.server.model.ApiResponse;
import com.perfscope.server.service.AlertRuleService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/alerts")
public class AlertController {

    private final AlertRuleService alertRuleService;
    private final AlertEventMapper alertEventMapper;

    public AlertController(AlertRuleService alertRuleService, AlertEventMapper alertEventMapper) {
        this.alertRuleService = alertRuleService;
        this.alertEventMapper = alertEventMapper;
    }

    // --- Alert Rules ---

    @PostMapping("/rules")
    public ApiResponse<AlertRule> createRule(@Valid @RequestBody AlertRule rule) {
        return ApiResponse.success(alertRuleService.create(rule));
    }

    @PutMapping("/rules/{id}")
    public ApiResponse<AlertRule> updateRule(@PathVariable Long id, @Valid @RequestBody AlertRule rule) {
        return ApiResponse.success(alertRuleService.update(id, rule));
    }

    @GetMapping("/rules/{id}")
    public ApiResponse<AlertRule> getRule(@PathVariable Long id) {
        AlertRule rule = alertRuleService.getById(id);
        if (rule == null) {
            return ApiResponse.error(404, "Rule not found");
        }
        return ApiResponse.success(rule);
    }

    @GetMapping("/rules")
    public ApiResponse<List<AlertRule>> listRules(
            @RequestParam(value = "project_id", required = false) String projectId) {
        if (projectId != null && !projectId.isBlank()) {
            return ApiResponse.success(alertRuleService.listByProject(projectId));
        }
        return ApiResponse.success(alertRuleService.listAll());
    }

    @DeleteMapping("/rules/{id}")
    public ApiResponse<Void> deleteRule(@PathVariable Long id) {
        alertRuleService.delete(id);
        return ApiResponse.success(null);
    }

    @PostMapping("/rules/{id}/toggle")
    public ApiResponse<Void> toggleRule(@PathVariable Long id, @RequestParam("enabled") boolean enabled) {
        alertRuleService.toggleEnabled(id, enabled);
        return ApiResponse.success(null);
    }

    // --- Alert Events ---

    @GetMapping("/events")
    public ApiResponse<List<AlertEvent>> listEvents(
            @RequestParam(value = "project_id", required = false) String projectId,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "limit", defaultValue = "50") int limit) {
        QueryWrapper<AlertEvent> wrapper = new QueryWrapper<>();
        if (projectId != null && !projectId.isBlank()) {
            wrapper.eq("project_id", projectId);
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq("status", status);
        }
        wrapper.orderByDesc("created_at");
        Page<AlertEvent> page = new Page<>(1, Math.min(limit, 1000));
        alertEventMapper.selectPage(page, wrapper);
        return ApiResponse.success(page.getRecords());
    }

    @GetMapping("/events/{id}")
    public ApiResponse<AlertEvent> getEvent(@PathVariable Long id) {
        AlertEvent event = alertEventMapper.selectById(id);
        if (event == null) {
            return ApiResponse.error(404, "Event not found");
        }
        return ApiResponse.success(event);
    }

    @PostMapping("/events/{id}/acknowledge")
    public ApiResponse<Void> acknowledge(@PathVariable Long id, @RequestParam(value = "user", defaultValue = "user") String user) {
        int rows = alertEventMapper.acknowledge(id, user);
        if (rows == 0) {
            return ApiResponse.error(400, "Event not in FIRING state or not found");
        }
        return ApiResponse.success(null);
    }

    @PostMapping("/events/{id}/resolve")
    public ApiResponse<Void> resolve(@PathVariable Long id,
                                     @RequestParam(value = "reason", defaultValue = "MANUAL") String reason) {
        int rows = alertEventMapper.resolve(id, reason);
        if (rows == 0) {
            return ApiResponse.error(400, "Event not in active state or not found");
        }
        return ApiResponse.success(null);
    }

    @PostMapping("/events/{id}/silence")
    public ApiResponse<Void> silence(@PathVariable Long id) {
        int rows = alertEventMapper.silence(id);
        if (rows == 0) {
            return ApiResponse.error(400, "Event not in active state or not found");
        }
        return ApiResponse.success(null);
    }

    @PostMapping("/events/{id}/close")
    public ApiResponse<Void> close(@PathVariable Long id) {
        int rows = alertEventMapper.close(id);
        if (rows == 0) {
            return ApiResponse.error(404, "Event not found");
        }
        return ApiResponse.success(null);
    }
}
