package com.perfscope.server.controller;

import com.perfscope.server.analysis.AnalysisTaskService;
import com.perfscope.server.entity.AnalysisTask;
import com.perfscope.server.model.ApiResponse;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/analysis")
public class AnalysisController {

    private final AnalysisTaskService analysisTaskService;

    public AnalysisController(AnalysisTaskService analysisTaskService) {
        this.analysisTaskService = analysisTaskService;
    }

    @PostMapping("/async")
    public ApiResponse<AnalysisTask> createTask(@RequestBody Map<String, Object> body) {
        String projectId = (String) body.get("project_id");
        String interfacePath = (String) body.get("interface_path");
        String httpMethod = (String) body.getOrDefault("http_method", "GET");
        String codeHash = (String) body.get("code_hash");
        String slowSamples = body.get("slow_samples") != null ? body.get("slow_samples").toString() : null;
        String trendData = body.get("trend_data") != null ? body.get("trend_data").toString() : null;
        String sourceCode = body.get("source_code") != null ? body.get("source_code").toString() : null;

        AnalysisTask task = analysisTaskService.createTask(
                projectId, interfacePath, httpMethod, codeHash, slowSamples, trendData, sourceCode);
        return ApiResponse.success(task);
    }

    @GetMapping("/result/{id}")
    public ApiResponse<AnalysisTask> getResult(@PathVariable Long id) {
        AnalysisTask task = analysisTaskService.getTask(id);
        if (task == null) {
            return ApiResponse.error(404, "Task not found");
        }
        return ApiResponse.success(task);
    }

    @GetMapping("/history")
    public ApiResponse<List<AnalysisTask>> listHistory(
            @RequestParam("project_id") String projectId,
            @RequestParam("interface_path") String interfacePath) {
        return ApiResponse.success(analysisTaskService.listByInterface(projectId, interfacePath));
    }

    @PostMapping("/feedback")
    public ApiResponse<Void> submitFeedback(@RequestBody Map<String, Object> body) {
        Long taskId = Long.valueOf(body.get("task_id").toString());
        boolean helpful = Boolean.parseBoolean(body.get("helpful").toString());
        String comment = (String) body.get("comment");
        analysisTaskService.submitFeedback(taskId, helpful, comment);
        return ApiResponse.success(null);
    }
}
