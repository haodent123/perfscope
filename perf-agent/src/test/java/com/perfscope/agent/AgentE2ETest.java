package com.perfscope.agent;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AgentE2ETest {

    @Test
    void testAgentInterceptsMethodViaProcess() throws Exception {
        String javaHome = System.getProperty("java.home");
        String javaCmd = javaHome + "/bin/java";
        String agentJar = System.getProperty("user.dir") + "/target/perf-agent-1.0.0-SNAPSHOT.jar";

        // Create a temporary directory for file output
        Path tempDir = Files.createTempDirectory("perfscope-e2e");

        // Build the classpath
        StringBuilder cp = new StringBuilder();
        cp.append(System.getProperty("user.dir")).append("/target/test-classes");
        cp.append(System.getProperty("path.separator"));
        cp.append(System.getProperty("user.dir")).append("/target/classes");
        cp.append(System.getProperty("path.separator"));
        cp.append(System.getProperty("user.dir")).append("/../perf-common/target/classes");
        // Add dependencies
        String[] deps = {
            "net/bytebuddy/byte-buddy/1.14.14/byte-buddy-1.14.14.jar",
            "com/fasterxml/jackson/core/jackson-databind/2.15.4/jackson-databind-2.15.4.jar",
            "com/fasterxml/jackson/core/jackson-core/2.15.4/jackson-core-2.15.4.jar",
            "com/fasterxml/jackson/core/jackson-annotations/2.15.4/jackson-annotations-2.15.4.jar",
            "com/fasterxml/jackson/datatype/jackson-datatype-jsr310/2.15.4/jackson-datatype-jsr310-2.15.4.jar",
            "org/slf4j/slf4j-api/2.0.13/slf4j-api-2.0.13.jar",
            "org/apache/kafka/kafka-clients/3.6.1/kafka-clients-3.6.1.jar",
        };
        String m2 = System.getProperty("user.home") + "/.m2/repository";
        for (String dep : deps) {
            cp.append(System.getProperty("path.separator")).append(m2).append("/").append(dep);
        }

        ProcessBuilder pb = new ProcessBuilder(
            javaCmd,
            "-Dnet.bytebuddy.experimental=true",
            "-javaagent:" + agentJar + "=projectId=e2e-test,transportType=file,threshold=10,spillDir=" + tempDir.toAbsolutePath() + ",interceptClasses=com.perfscope.agent.testsupport.E2ETestRunner",
            "-cp", cp.toString(),
            "com.perfscope.agent.testsupport.E2ETestRunner",
            "100"
        );

        Process process = pb.start();

        BufferedReader stdout = new BufferedReader(new InputStreamReader(process.getInputStream()));
        BufferedReader stderr = new BufferedReader(new InputStreamReader(process.getErrorStream()));
        String line;
        List<String> output = new ArrayList<>();
        while ((line = stdout.readLine()) != null) {
            output.add(line);
        }
        while ((line = stderr.readLine()) != null) {
            output.add("[ERR] " + line);
        }

        boolean finished = process.waitFor(30, java.util.concurrent.TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
        }

        output.forEach(System.out::println);

        assertEquals(0, process.exitValue(), "E2E test runner should exit normally");

        // Check spill file
        var files = Files.list(tempDir).filter(f -> f.toString().endsWith(".jsonl")).toList();
        assertFalse(files.isEmpty(), "Should have produced spill files");

        long totalEvents = 0;
        for (Path f : files) {
            totalEvents += Files.readAllLines(f).size();
        }
        // System.out.println("Total events captured: " + totalEvents);
        assertTrue(totalEvents >= 95, "Should capture >= 95% of 100 requests, got " + totalEvents);
    }
}
