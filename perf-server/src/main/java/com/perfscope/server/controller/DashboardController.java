package com.perfscope.server.controller;

import com.perfscope.server.model.ApiResponse;
import com.perfscope.server.model.OverviewDto;
import com.perfscope.server.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/overview")
    public ApiResponse<OverviewDto> overview(
            @RequestParam("project_id") String projectId,
            @RequestParam(value = "range", defaultValue = "24h") String range) {
        return ApiResponse.success(dashboardService.getOverview(projectId, range));
    }
}
