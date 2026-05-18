package com.perfscope.server.controller;

import com.perfscope.server.entity.AlertRule;
import com.perfscope.server.service.AlertRuleService;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import com.perfscope.server.config.TestSecurityConfig;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AlertController.class)
@Import(TestSecurityConfig.class)
@ActiveProfiles("test")
class AlertControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AlertRuleService alertRuleService;

    @MockBean
    private com.perfscope.server.mapper.AlertEventMapper alertEventMapper;

    @Test
    void testListRules() throws Exception {
        AlertRule rule = new AlertRule();
        rule.setId(1L);
        rule.setProjectId("proj1");
        rule.setName("Test Rule");
        rule.setRuleType("threshold");
        rule.setEnabled(1);

        when(alertRuleService.listAll()).thenReturn(List.of(rule));

        mockMvc.perform(get("/api/alerts/rules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].name").value("Test Rule"));
    }

    @Test
    void testGetRule() throws Exception {
        AlertRule rule = new AlertRule();
        rule.setId(1L);
        rule.setName("Test Rule");
        rule.setRuleType("threshold");

        when(alertRuleService.getById(1L)).thenReturn(rule);

        mockMvc.perform(get("/api/alerts/rules/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.name").value("Test Rule"));
    }

    @Test
    void testCreateRule() throws Exception {
        AlertRule rule = new AlertRule();
        rule.setId(1L);
        rule.setProjectId("proj1");
        rule.setName("New Rule");

        when(alertRuleService.create(any())).thenReturn(rule);

        mockMvc.perform(post("/api/alerts/rules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":\"proj1\",\"name\":\"New Rule\",\"ruleType\":\"threshold\",\"ruleConfig\":\"{}\",\"channels\":\"{}\",\"createdBy\":\"test\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.name").value("New Rule"));
    }

    @Test
    void testToggleRule() throws Exception {
        mockMvc.perform(post("/api/alerts/rules/1/toggle")
                        .param("enabled", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }
}
