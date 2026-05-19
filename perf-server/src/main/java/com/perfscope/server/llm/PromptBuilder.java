package com.perfscope.server.llm;

import com.perfscope.server.entity.AnalysisTask;
import com.perfscope.server.parser.*;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class PromptBuilder {

    public String buildSystemPrompt() {
        return """
            You are an expert performance optimization engineer specialized in Java/Spring Boot applications.
            Your task is to analyze slow HTTP requests and identify performance bottlenecks.
            
            When a Code Structure Overview is provided, use it to prioritize your analysis.
            Focus on methods flagged as HIGH or CRITICAL. Cross-reference performance data
            (slow samples, trends) with structural hotspots such as long methods, high complexity,
            SQL statements, and static check warnings.
            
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

    public String buildEnrichedUserPrompt(AnalysisTask task, CodeStructure structure) {
        StringBuilder sb = new StringBuilder();

        // Code Structure Overview section
        if (structure.isDegraded()) {
            sb.append("## Code Structure Overview (large file — class-level only)\n");
            sb.append("- Class: ")
              .append(structure.getPackageName() != null ? structure.getPackageName() + "." : "")
              .append(structure.getClassName())
              .append(" (").append(structure.getLayer()).append(", ~")
              .append(structure.getTotalLines()).append(" lines)\n");
            sb.append("- NOTE: File exceeds 200KB. Method-level analysis skipped.\n");
            if (!structure.getAnnotations().isEmpty()) {
                sb.append("- Class-level annotations: ");
                sb.append(structure.getAnnotations().stream()
                    .map(AnnotationInfo::getName)
                    .collect(Collectors.joining(", ")));
                sb.append("\n");
            }
        } else {
            sb.append("## Code Structure Overview\n");
            sb.append("- Class: ")
              .append(structure.getPackageName() != null ? structure.getPackageName() + "." : "")
              .append(structure.getClassName())
              .append(" (").append(structure.getLayer()).append(", ")
              .append(structure.getTotalLines()).append(" lines)\n");

            // Methods
            List<MethodInfo> methods = structure.getMethods();
            if (methods != null && !methods.isEmpty()) {
                long flagged = methods.stream()
                    .filter(m -> m.getLineCount() > 100 || m.getComplexity() > 20)
                    .count();
                sb.append("- Methods: ").append(methods.size()).append(" total");
                if (flagged > 0) {
                    sb.append(", ").append(flagged).append(" flagged for review");
                }
                sb.append(":\n");

                for (int i = 0; i < methods.size(); i++) {
                    MethodInfo m = methods.get(i);
                    sb.append("  [").append(i + 1).append("] ")
                      .append(m.getName()).append("(");
                    if (m.getParameters() != null && !m.getParameters().isEmpty()) {
                        sb.append(m.getParameters().stream()
                            .map(ParamInfo::getType)
                            .collect(Collectors.joining(", ")));
                    }
                    sb.append(")");
                    if (!m.isConstructor() && m.getReturnType() != null && !m.getReturnType().isEmpty()) {
                        sb.append(": ").append(m.getReturnType());
                    }
                    sb.append(" — ").append(m.getLineCount()).append(" lines, complexity=")
                      .append(m.getComplexity());

                    if (m.getLineCount() > 100 && m.getComplexity() > 20) {
                        sb.append(" — CRITICAL: very long method, very high complexity");
                    } else if (m.getLineCount() > 100) {
                        sb.append(" — HIGH: long method");
                    } else if (m.getComplexity() > 20) {
                        sb.append(" — HIGH: high complexity");
                    }
                    sb.append("\n");
                }
            }

            // Fields
            List<FieldInfo> fields = structure.getFields();
            if (fields != null && !fields.isEmpty()) {
                sb.append("- Fields: ");
                sb.append(fields.stream()
                    .map(FieldInfo::getName)
                    .collect(Collectors.joining(", ")));
                sb.append("\n");
            }

            // SQL
            List<SqlInfo> sqls = structure.getSqlStatements();
            if (sqls != null && !sqls.isEmpty()) {
                long selectCount = sqls.stream().filter(s -> "SELECT".equals(s.getSqlType())).count();
                long insertCount = sqls.stream().filter(s -> "INSERT".equals(s.getSqlType())).count();
                long updateCount = sqls.stream().filter(s -> "UPDATE".equals(s.getSqlType())).count();
                long deleteCount = sqls.stream().filter(s -> "DELETE".equals(s.getSqlType())).count();

                sb.append("- SQL detected: ");
                boolean first = true;
                if (selectCount > 0) {
                    sb.append(selectCount).append(" SELECT");
                    first = false;
                }
                if (insertCount > 0) {
                    if (!first) sb.append(", ");
                    sb.append(insertCount).append(" INSERT");
                    first = false;
                }
                if (updateCount > 0) {
                    if (!first) sb.append(", ");
                    sb.append(updateCount).append(" UPDATE");
                    first = false;
                }
                if (deleteCount > 0) {
                    if (!first) sb.append(", ");
                    sb.append(deleteCount).append(" DELETE");
                }

                List<String> tables = sqls.stream()
                    .flatMap(s -> s.getTableNames() != null ? s.getTableNames().stream() : java.util.stream.Stream.empty())
                    .distinct()
                    .collect(Collectors.toList());
                if (!tables.isEmpty()) {
                    sb.append(" (tables: ").append(String.join(", ", tables)).append(")");
                }
                sb.append("\n");
            }

            // Static check findings
            List<String> warnings = structure.getStaticCheckWarnings();
            if (warnings != null && !warnings.isEmpty()) {
                sb.append("- Static check findings:\n");
                for (String warning : warnings) {
                    sb.append("  - ").append(warning).append("\n");
                }
            }
        }

        sb.append("\n");

        // Append standard context sections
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
