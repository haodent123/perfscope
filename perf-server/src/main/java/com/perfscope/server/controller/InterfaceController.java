package com.perfscope.server.controller;

import com.perfscope.server.model.ApiResponse;
import com.perfscope.server.model.InterfaceStatsDto;
import com.perfscope.server.service.InterfaceService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/interfaces")
public class InterfaceController {

    private final InterfaceService interfaceService;

    public InterfaceController(InterfaceService interfaceService) {
        this.interfaceService = interfaceService;
    }

    @GetMapping
    public ApiResponse<List<InterfaceStatsDto>> list(
            @RequestParam("project_id") String projectId,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "sort", defaultValue = "slow_rate") String sort,
            @RequestParam(value = "order", defaultValue = "desc") String order,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {
        return ApiResponse.success(interfaceService.listInterfaces(projectId, search, sort, order, page, size));
    }
}
