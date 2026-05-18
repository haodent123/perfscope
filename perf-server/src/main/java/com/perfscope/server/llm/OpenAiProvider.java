package com.perfscope.server.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

@Component
public class OpenAiProvider implements LlmProvider {

    private static final Logger log = LoggerFactory.getLogger(OpenAiProvider.class);

    @Value("${perfscope.llm.openai.api-key:}")
    private String apiKey;

    @Value("${perfscope.llm.openai.model:gpt-4o-mini}")
    private String model;

    @Value("${perfscope.llm.openai.base-url:https://api.openai.com}")
    private String baseUrl;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public String getName() {
        return "openai";
    }

    @Override
    public LlmResponse chat(String systemPrompt, String userPrompt) {
        if (apiKey == null || apiKey.isBlank()) {
            return LlmResponse.fail("OpenAI API key not configured");
        }
        try {
            Map<String, Object> body = Map.of(
                "model", model,
                "messages", List.of(
                    Map.of("role", "system", "content", systemPrompt),
                    Map.of("role", "user", "content", userPrompt)
                ),
                "temperature", 0.2,
                "max_tokens", 2048,
                "response_format", Map.of("type", "json_object")
            );

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            String json = objectMapper.writeValueAsString(body);
            HttpEntity<String> entity = new HttpEntity<>(json, headers);
            String response = restTemplate.postForObject(baseUrl + "/v1/chat/completions", entity, String.class);

            JsonNode root = objectMapper.readTree(response);
            String content = root.path("choices").get(0).path("message").path("content").asText();
            int tokens = root.path("usage").path("total_tokens").asInt(0);
            double cost = estimateCost(tokens);

            return LlmResponse.success(content, tokens, cost);
        } catch (Exception e) {
            log.error("[OpenAiProvider] Chat failed", e);
            return LlmResponse.fail(e.getMessage());
        }
    }

    @Override
    public boolean isAvailable() {
        return apiKey != null && !apiKey.isBlank();
    }

    private double estimateCost(int tokens) {
        // Cost per 1M tokens based on model
        double ratePerMillion = switch (model) {
            case "gpt-4o" -> 2.50;
            case "gpt-4o-mini" -> 0.15;
            case "gpt-4-turbo" -> 10.0;
            case "gpt-3.5-turbo" -> 0.50;
            default -> 0.15; // default to mini rate
        };
        return tokens * ratePerMillion / 1_000_000;
    }
}
