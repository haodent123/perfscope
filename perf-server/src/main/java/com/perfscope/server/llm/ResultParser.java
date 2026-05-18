package com.perfscope.server.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ResultParser {

    private static final Logger log = LoggerFactory.getLogger(ResultParser.class);
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ParsedResult parse(String json) {
        ParsedResult result = new ParsedResult();
        try {
            JsonNode root = objectMapper.readTree(json);
            result.setBottleneck(root.path("bottleneck").asText(""));
            result.setConfidence(root.path("confidence").asInt(0));
            result.setSuggestionsJson(root.path("suggestions").toString());
            result.setValid(true);
        } catch (Exception e) {
            log.warn("[ResultParser] Failed to parse LLM result: {}", e.getMessage());
            result.setValid(false);
            result.setBottleneck("解析失败，请查看原始输出");
            result.setConfidence(0);
            result.setSuggestionsJson("[]");
        }
        return result;
    }

    public static class ParsedResult {
        private String bottleneck;
        private int confidence;
        private String suggestionsJson;
        private boolean valid;

        public String getBottleneck() { return bottleneck; }
        public void setBottleneck(String bottleneck) { this.bottleneck = bottleneck; }

        public int getConfidence() { return confidence; }
        public void setConfidence(int confidence) { this.confidence = confidence; }

        public String getSuggestionsJson() { return suggestionsJson; }
        public void setSuggestionsJson(String suggestionsJson) { this.suggestionsJson = suggestionsJson; }

        public boolean isValid() { return valid; }
        public void setValid(boolean valid) { this.valid = valid; }
    }
}
