package com.perfscope.server.controller;

import com.perfscope.server.entity.SlowRequestLog;
import com.perfscope.server.model.ApiResponse;
import com.perfscope.server.service.TraceService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/traces")
public class TraceController {

    private final TraceService traceService;

    public TraceController(TraceService traceService) {
        this.traceService = traceService;
    }

    @GetMapping("/{traceId}")
    public ApiResponse<SlowRequestLog> getByTraceId(@PathVariable String traceId) {
        SlowRequestLog log = traceService.getTrace(traceId);
        if (log == null) {
            return ApiResponse.error(404, "Trace not found");
        }
        return ApiResponse.success(log);
    }

    @GetMapping("")
    public ApiResponse<List<SlowRequestLog>> listByInterface(
            @RequestParam("project_id") String projectId,
            @RequestParam("interface_path") String interfacePath,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {
        return ApiResponse.success(traceService.listByInterface(projectId, interfacePath, page, size));
    }
}
