package com.perfscope.server.llm;

import com.perfscope.server.entity.AnalysisTask;
import org.springframework.stereotype.Component;

@Component
public class PromptBuilder {

    public String buildSystemPrompt() {
        return """
            You are an expert performance optimization engineer specialized in Java/Spring Boot applications.
            Your task is to analyze slow HTTP requests and identify performance bottlenecks.
            
            Analyze the provided code and context, then output a JSON object with this exact schema:
            {
              "bottleneck": "Clear description of the root cause (in Chinese)",
              "confidence": 0-100,
              "suggestions": [
                {
                  "type": "sql_optimization|caching|async|code_refactor|jvm_tune|architecture",
                  "priority": "high|medium|low",
                  "description": "What to do (in Chinese)",
                  "code": "Concrete code example or SQL (optional)"
                }
              ]
            }
            
            Rules:
            1. Be specific and actionable. Avoid generic advice.
            2. Focus on the most impactful bottleneck first.
            3. If the code involves database queries, check for missing indexes, N+1 issues, or slow SQL.
            4. If the code involves external API calls, suggest timeout settings, circuit breakers, or caching.
            5. Confidence should reflect how certain you are about the bottleneck diagnosis.
            """;
    }

    public String buildUserPrompt(AnalysisTask task) {
        StringBuilder sb = new StringBuilder();
        sb.append("## Interface Context\n");
        sb.append("Project: ").append(task.getProjectId()).append("\n");
        sb.append("Path: ").append(task.getInterfacePath()).append("\n");
        sb.append("Method: ").append(task.getHttpMethod()).append("\n\n");

        if (task.getSlowSamples() != null && !task.getSlowSamples().isEmpty()) {
            sb.append("## Slow Request Samples\n");
            sb.append(task.getSlowSamples()).append("\n\n");
        }

        if (task.getTrendData() != null && !task.getTrendData().isEmpty()) {
            sb.append("## Trend Data\n");
            sb.append(task.getTrendData()).append("\n\n");
        }

        if (task.getSourceCode() != null && !task.getSourceCode().isEmpty()) {
            sb.append("## Source Code\n");
            sb.append("```java\n");
            sb.append(task.getSourceCode()).append("\n");
            sb.append("```\n\n");
        }

        sb.append("Please analyze the performance bottleneck and provide optimization suggestions in JSON format.");
        return sb.toString();
    }
}
