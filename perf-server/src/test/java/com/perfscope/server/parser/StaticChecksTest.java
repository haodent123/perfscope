package com.perfscope.server.parser;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StaticChecksTest {

    private final StaticChecks staticChecks = new StaticChecks();

    @Test
    void testMethodOver100Lines() {
        CodeStructure structure = new CodeStructure();
        MethodInfo method = new MethodInfo();
        method.setName("longMethod");
        method.setStartLine(10);
        method.setLineCount(150);
        method.setComplexity(5);
        method.setParameters(new ArrayList<>());
        structure.setMethods(List.of(method));

        staticChecks.runChecks(structure);

        assertEquals(1, structure.getStaticCheckWarnings().size());
        assertTrue(structure.getStaticCheckWarnings().get(0).contains("HIGH"));
        assertTrue(structure.getStaticCheckWarnings().get(0).contains("exceeds 100 lines"));
    }

    @Test
    void testComplexityOver20() {
        CodeStructure structure = new CodeStructure();
        MethodInfo method = new MethodInfo();
        method.setName("complexMethod");
        method.setStartLine(5);
        method.setLineCount(50);
        method.setComplexity(25);
        method.setParameters(new ArrayList<>());
        structure.setMethods(List.of(method));

        staticChecks.runChecks(structure);

        assertEquals(1, structure.getStaticCheckWarnings().size());
        assertTrue(structure.getStaticCheckWarnings().get(0).contains("HIGH"));
        assertTrue(structure.getStaticCheckWarnings().get(0).contains("complexity exceeds 20"));
    }

    @Test
    void testParamsOver7() {
        CodeStructure structure = new CodeStructure();
        MethodInfo method = new MethodInfo();
        method.setName("manyParams");
        method.setStartLine(1);
        method.setLineCount(10);
        method.setComplexity(1);
        List<ParamInfo> params = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            params.add(new ParamInfo("p" + i, "String"));
        }
        method.setParameters(params);
        structure.setMethods(List.of(method));

        staticChecks.runChecks(structure);

        assertEquals(1, structure.getStaticCheckWarnings().size());
        assertTrue(structure.getStaticCheckWarnings().get(0).contains("MEDIUM"));
        assertTrue(structure.getStaticCheckWarnings().get(0).contains("more than 7 parameters"));
    }

    @Test
    void testMultipleWarnings() {
        CodeStructure structure = new CodeStructure();
        MethodInfo method = new MethodInfo();
        method.setName("badMethod");
        method.setStartLine(1);
        method.setLineCount(120);
        method.setComplexity(30);
        List<ParamInfo> params = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            params.add(new ParamInfo("p" + i, "String"));
        }
        method.setParameters(params);
        structure.setMethods(List.of(method));

        staticChecks.runChecks(structure);

        assertEquals(3, structure.getStaticCheckWarnings().size());
    }

    @Test
    void testNoWarnings() {
        CodeStructure structure = new CodeStructure();
        MethodInfo method = new MethodInfo();
        method.setName("goodMethod");
        method.setStartLine(1);
        method.setLineCount(20);
        method.setComplexity(5);
        method.setParameters(List.of(new ParamInfo("a", "String")));
        structure.setMethods(List.of(method));

        staticChecks.runChecks(structure);

        assertTrue(structure.getStaticCheckWarnings().isEmpty());
    }

    @Test
    void testNullMethods() {
        CodeStructure structure = new CodeStructure();
        structure.setMethods(null);
        assertDoesNotThrow(() -> staticChecks.runChecks(structure));
    }

    @Test
    void testNullStructure() {
        assertDoesNotThrow(() -> staticChecks.runChecks(null));
    }
}
