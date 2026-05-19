package com.perfscope.server.llm;

import com.perfscope.server.entity.AnalysisTask;
import com.perfscope.server.parser.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PromptBuilderTest {

    private final PromptBuilder builder = new PromptBuilder();

    @Test
    void buildSystemPrompt_containsStructureInstruction() {
        String prompt = builder.buildSystemPrompt();
        assertTrue(prompt.contains("Code Structure Overview"));
        assertTrue(prompt.contains("HIGH or CRITICAL"));
    }

    @Test
    void buildEnrichedUserPrompt_normalMode_containsOverview() {
        AnalysisTask task = new AnalysisTask();
        task.setProjectId("test-project");
        task.setInterfacePath("/api/orders");
        task.setHttpMethod("GET");
        task.setSourceCode("public class OrderController {}");

        CodeStructure structure = new CodeStructure();
        structure.setPackageName("com.example");
        structure.setClassName("OrderController");
        structure.setLayer("CONTROLLER");
        structure.setTotalLines(120);
        structure.setDegraded(false);

        MethodInfo method = new MethodInfo();
        method.setName("getOrder");
        method.setReturnType("Order");
        method.setLineCount(85);
        method.setComplexity(12);
        method.setParameters(List.of());
        method.setConstructor(false);
        structure.setMethods(List.of(method));

        String prompt = builder.buildEnrichedUserPrompt(task, structure);

        assertTrue(prompt.contains("## Code Structure Overview"));
        assertTrue(prompt.contains("com.example.OrderController"));
        assertTrue(prompt.contains("CONTROLLER"));
        assertTrue(prompt.contains("getOrder"));
        assertTrue(prompt.contains("85 lines"));
        assertTrue(prompt.contains("## Source Code"));
        assertTrue(prompt.contains("Please analyze the performance bottleneck"));
    }

    @Test
    void buildEnrichedUserPrompt_withFlags_showsWarnings() {
        AnalysisTask task = new AnalysisTask();
        task.setProjectId("p");
        task.setInterfacePath("/api");
        task.setHttpMethod("POST");

        CodeStructure structure = new CodeStructure();
        structure.setPackageName("com.example");
        structure.setClassName("OrderService");
        structure.setLayer("SERVICE");
        structure.setTotalLines(300);
        structure.setDegraded(false);

        MethodInfo longMethod = new MethodInfo();
        longMethod.setName("exportOrders");
        longMethod.setReturnType("byte[]");
        longMethod.setLineCount(215);
        longMethod.setComplexity(32);
        longMethod.setParameters(List.of());
        longMethod.setConstructor(false);

        structure.setMethods(List.of(longMethod));
        structure.setStaticCheckWarnings(List.of(
            "HIGH: method 'exportOrders' is 215 lines (threshold: 100)",
            "HIGH: method 'exportOrders' has complexity=32 (threshold: 20)"
        ));

        String prompt = builder.buildEnrichedUserPrompt(task, structure);

        assertTrue(prompt.contains("CRITICAL: very long method, very high complexity"));
        assertTrue(prompt.contains("Static check findings"));
        assertTrue(prompt.contains("exportOrders"));
    }

    @Test
    void buildEnrichedUserPrompt_degradedMode_showsTruncated() {
        AnalysisTask task = new AnalysisTask();
        task.setProjectId("p");
        task.setInterfacePath("/api");
        task.setHttpMethod("GET");

        CodeStructure structure = new CodeStructure();
        structure.setPackageName("com.example");
        structure.setClassName("LargeController");
        structure.setLayer("CONTROLLER");
        structure.setTotalLines(4500);
        structure.setDegraded(true);
        structure.setAnnotations(List.of(new AnnotationInfo("RestController", null, null)));

        String prompt = builder.buildEnrichedUserPrompt(task, structure);

        assertTrue(prompt.contains("large file"));
        assertTrue(prompt.contains("class-level only"));
        assertTrue(prompt.contains("Method-level analysis skipped"));
        assertTrue(prompt.contains("RestController"));
    }

    @Test
    void buildEnrichedUserPrompt_withSql_showsSqlSummary() {
        AnalysisTask task = new AnalysisTask();
        task.setProjectId("p");
        task.setInterfacePath("/api");
        task.setHttpMethod("GET");

        CodeStructure structure = new CodeStructure();
        structure.setPackageName("com.example");
        structure.setClassName("OrderDAO");
        structure.setLayer("DAO");
        structure.setTotalLines(80);
        structure.setDegraded(false);
        structure.setMethods(List.of());

        SqlInfo sql = new SqlInfo();
        sql.setSqlText("SELECT * FROM orders WHERE id = ?");
        sql.setSqlType("SELECT");
        sql.setTableNames(List.of("orders"));
        structure.setSqlStatements(List.of(sql));

        String prompt = builder.buildEnrichedUserPrompt(task, structure);

        assertTrue(prompt.contains("SQL detected"));
        assertTrue(prompt.contains("SELECT"));
        assertTrue(prompt.contains("orders"));
    }

    @Test
    void buildUserPrompt_unchanged() {
        AnalysisTask task = new AnalysisTask();
        task.setProjectId("p");
        task.setInterfacePath("/api");
        task.setHttpMethod("GET");
        task.setSourceCode("class X {}");

        String prompt = builder.buildUserPrompt(task);

        assertTrue(prompt.contains("## Interface Context"));
        assertTrue(prompt.contains("## Source Code"));
        assertFalse(prompt.contains("Code Structure Overview"));
    }
}
