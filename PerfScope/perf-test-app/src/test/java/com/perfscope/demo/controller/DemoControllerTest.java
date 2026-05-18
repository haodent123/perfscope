package com.perfscope.demo.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class DemoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void testHelloEndpoint() throws Exception {
        mockMvc.perform(get("/api/hello")
                .param("name", "Perfscope"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message").value("Hello, Perfscope!"));
    }

    @Test
    void testSlowEndpoint() throws Exception {
        mockMvc.perform(get("/api/slow")
                .param("delayMs", "50"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message").value("Slow response after 50ms"));
    }

    @Test
    void testCreateOrder() throws Exception {
        mockMvc.perform(post("/api/order")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"items\":[{\"sku\":\"ABC\",\"qty\":2}]}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CREATED"));
    }

    @Test
    void testErrorEndpoint() throws Exception {
        mockMvc.perform(get("/api/error"))
            .andExpect(status().isInternalServerError());
    }
}
