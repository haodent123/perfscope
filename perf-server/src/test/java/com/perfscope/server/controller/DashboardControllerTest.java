package com.perfscope.server.controller;

import com.perfscope.server.model.OverviewDto;
import com.perfscope.server.service.DashboardService;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import com.perfscope.server.config.TestSecurityConfig;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = DashboardController.class)
@Import(TestSecurityConfig.class)
@ActiveProfiles("test")
class DashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DashboardService dashboardService;

    @Test
    void testOverview() throws Exception {
        OverviewDto dto = new OverviewDto();
        dto.setProjectId("test-project");
        dto.setRange("24h");
        OverviewDto.Summary summary = new OverviewDto.Summary();
        summary.setTotalRequests(100);
        summary.setSlowCount(5);
        dto.setSummary(summary);

        when(dashboardService.getOverview(anyString(), anyString())).thenReturn(dto);

        mockMvc.perform(get("/api/dashboard/overview")
                        .param("project_id", "test-project")
                        .param("range", "24h"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.projectId").value("test-project"))
                .andExpect(jsonPath("$.data.summary.totalRequests").value(100));
    }
}
