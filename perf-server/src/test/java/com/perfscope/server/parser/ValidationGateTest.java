package com.perfscope.server.parser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Validation gate: run parser against real project sources.
 * Must not crash (NPE, infinite loop, etc.) on any file.
 */
class ValidationGateTest {

    private final JavaSourceParser parser = new JavaSourceParser();

    @Test
    void perfTestAppSources_noCrash() throws IOException {
        Path root = Path.of("../perf-test-app/src").toAbsolutePath().normalize();
        if (!Files.exists(root)) {
            root = Path.of("perf-test-app/src").toAbsolutePath().normalize();
        }
        assumeTrue(Files.exists(root), "perf-test-app/src not found at " + root);

        ParseResult result = scanAndParse(root);
        System.out.println("[perf-test-app] files=" + result.totalFiles +
                " parsed=" + result.parsedCount + " degraded=" + result.degradedCount +
                " errors=" + result.errorCount);
        assertEquals(0, result.errorCount, "Parser crashed on " + result.errorCount + " files");
    }

    @Test
    void perfServerSources_noCrash() throws IOException {
        Path root = Path.of("src/main/java").toAbsolutePath().normalize();
        assumeTrue(Files.exists(root), "src/main/java not found at " + root);

        ParseResult result = scanAndParse(root);
        System.out.println("[perf-server] files=" + result.totalFiles +
                " parsed=" + result.parsedCount + " degraded=" + result.degradedCount +
                " errors=" + result.errorCount);
        assertEquals(0, result.errorCount, "Parser crashed on " + result.errorCount + " files");
    }

    @Test
    void parserHandlesLambdasInnerClassesTextBlocks() {
        String source = "package com.example;\n"
            + "import java.util.List;\n"
            + "public class Demo {\n"
            + "    public List<String> process(List<String> input) {\n"
            + "        return input.stream()\n"
            + "            .map(x -> x.toUpperCase())\n"
            + "            .filter(s -> s.length() > 0)\n"
            + "            .toList();\n"
            + "    }\n"
            + "    class Inner {\n"
            + "        public void innerMethod() {\n"
            + "            String sql = \"\"\"\n"
            + "                SELECT * FROM users WHERE id = ?\n"
            + "                \"\"\";\n"
            + "        }\n"
            + "    }\n"
            + "}\n";
        CodeStructure structure = parser.parse(source);
        assertNotNull(structure);
        assertEquals("Demo", structure.getClassName());
        // Should find methods including inner class method
        assertFalse(structure.getMethods().isEmpty(), "Should extract at least one method");
    }

    private ParseResult scanAndParse(Path root) throws IOException {
        AtomicInteger total = new AtomicInteger(0);
        AtomicInteger parsed = new AtomicInteger(0);
        AtomicInteger degraded = new AtomicInteger(0);
        AtomicInteger errors = new AtomicInteger(0);

        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (!file.toString().endsWith(".java")) return FileVisitResult.CONTINUE;
                total.incrementAndGet();
                try {
                    String content = Files.readString(file);
                    CodeStructure structure = parser.parse(content);
                    if (structure != null) {
                        parsed.incrementAndGet();
                        if (structure.isDegraded()) {
                            degraded.incrementAndGet();
                        }
                    }
                } catch (Exception e) {
                    errors.incrementAndGet();
                    System.err.println("ERROR parsing " + file + ": " + e.getMessage());
                }
                return FileVisitResult.CONTINUE;
            }
        });

        return new ParseResult(total.get(), parsed.get(), degraded.get(), errors.get());
    }

    private static class ParseResult {
        final int totalFiles, parsedCount, degradedCount, errorCount;
        ParseResult(int totalFiles, int parsedCount, int degradedCount, int errorCount) {
            this.totalFiles = totalFiles;
            this.parsedCount = parsedCount;
            this.degradedCount = degradedCount;
            this.errorCount = errorCount;
        }
    }
}
