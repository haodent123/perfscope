package com.perfscope.server.controller;

import com.perfscope.server.entity.InterfaceConfig;
import com.perfscope.server.entity.ProjectConfig;
import com.perfscope.server.model.ApiResponse;
import com.perfscope.server.service.InterfaceConfigService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/config")
public class ConfigController {

    private final InterfaceConfigService interfaceConfigService;

    public ConfigController(InterfaceConfigService interfaceConfigService) {
        this.interfaceConfigService = interfaceConfigService;
    }

    // --- Project Config ---

    @PostMapping("/projects")
    public ApiResponse<ProjectConfig> createProject(@RequestBody ProjectConfig config) {
        return ApiResponse.success(interfaceConfigService.createProject(config));
    }

    @PutMapping("/projects/{projectId}")
    public ApiResponse<ProjectConfig> updateProject(@PathVariable String projectId,
                                                     @RequestBody ProjectConfig config) {
        return ApiResponse.success(interfaceConfigService.updateProject(projectId, config));
    }

    @GetMapping("/projects/{projectId}")
    public ApiResponse<ProjectConfig> getProject(@PathVariable String projectId) {
        ProjectConfig config = interfaceConfigService.getProject(projectId);
        if (config == null) {
            return ApiResponse.error(404, "Project not found");
        }
        return ApiResponse.success(config);
    }

    @GetMapping("/projects")
    public ApiResponse<List<ProjectConfig>> listProjects() {
        return ApiResponse.success(interfaceConfigService.listProjects());
    }

    @DeleteMapping("/projects/{projectId}")
    public ApiResponse<Void> deleteProject(@PathVariable String projectId) {
        interfaceConfigService.deleteProject(projectId);
        return ApiResponse.success(null);
    }

    // --- Interface Config ---

    @GetMapping("/interfaces/{id}")
    public ApiResponse<InterfaceConfig> getInterfaceConfig(@PathVariable Long id) {
        InterfaceConfig config = interfaceConfigService.getInterfaceConfig(id);
        if (config == null) {
            return ApiResponse.error(404, "Interface config not found");
        }
        return ApiResponse.success(config);
    }

    @GetMapping("/interfaces")
    public ApiResponse<List<InterfaceConfig>> listInterfaceConfigs(
            @RequestParam("project_id") String projectId) {
        return ApiResponse.success(interfaceConfigService.listByProject(projectId));
    }

    @PutMapping("/interfaces/{id}/threshold")
    public ApiResponse<InterfaceConfig> updateThreshold(@PathVariable Long id,
                                                         @RequestBody Map<String, Long> body) {
        Long thresholdMs = body.get("thresholdMs");
        Long stacktraceThresholdMs = body.get("stacktraceThresholdMs");
        return ApiResponse.success(interfaceConfigService.updateThreshold(id, thresholdMs, stacktraceThresholdMs));
    }

    @PutMapping("/interfaces/{id}/sampling")
    public ApiResponse<InterfaceConfig> updateSamplingRate(@PathVariable Long id,
                                                            @RequestBody Map<String, Double> body) {
        Double rate = body.get("samplingRate");
        return ApiResponse.success(interfaceConfigService.updateSamplingRate(id, rate));
    }

    @PostMapping("/interfaces/{id}/alert-toggle")
    public ApiResponse<InterfaceConfig> toggleAlert(@PathVariable Long id,
                                                     @RequestParam("enabled") boolean enabled) {
        return ApiResponse.success(interfaceConfigService.toggleAlert(id, enabled));
    }

    @PostMapping("/projects/{projectId}/batch-threshold")
    public ApiResponse<Map<String, Object>> batchUpdateThreshold(@PathVariable String projectId,
                                                                  @RequestBody Map<String, Long> body) {
        Long thresholdMs = body.get("thresholdMs");
        int updated = interfaceConfigService.batchUpdateThreshold(projectId, thresholdMs);
        return ApiResponse.success(Map.of("updatedCount", updated));
    }
}
