package com.perfscope.server.controller;

import com.perfscope.server.model.InterfaceStatsDto;
import com.perfscope.server.service.InterfaceService;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import com.perfscope.server.config.TestSecurityConfig;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = InterfaceController.class)
@Import(TestSecurityConfig.class)
@ActiveProfiles("test")
class InterfaceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private InterfaceService interfaceService;

    @Test
    void testListInterfaces() throws Exception {
        InterfaceStatsDto dto = new InterfaceStatsDto();
        dto.setInterfacePath("GET /api/hello");
        dto.setTotalCount(50);
        dto.setSlowCount(2);

        when(interfaceService.listInterfaces(anyString(), any(), anyString(), anyString(), anyInt(), anyInt()))
                .thenReturn(List.of(dto));

        mockMvc.perform(get("/api/interfaces")
                        .param("project_id", "test-project"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].interfacePath").value("GET /api/hello"));
    }
}
