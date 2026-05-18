package com.perfscope.agent;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AgentIntegrationTest {

    @Test
    void testAgentWithJavaAgentFlag() throws Exception {
        String javaHome = System.getProperty("java.home");
        String javaCmd = javaHome + "/bin/java";

        // Build agent jar path
        String agentJar = System.getProperty("user.dir") + "/target/perf-agent-1.0.0-SNAPSHOT.jar";
        String testApp = System.getProperty("user.dir") + "/../perf-test-app/target/perf-test-app-1.0.0-SNAPSHOT.jar";

        ProcessBuilder pb = new ProcessBuilder(
            javaCmd,
            "-javaagent:" + agentJar + "=projectId=test-project,transportType=file,threshold=10",
            "-jar", testApp
        );
        pb.environment().put("SERVER_PORT", "0");

        Process process = pb.start();

        // Give it time to start
        Thread.sleep(3000);

        // Read output
        BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
        String line;
        List<String> lines = new ArrayList<>();
        while (reader.ready() && (line = reader.readLine()) != null) {
            lines.add(line);
        }

        process.destroy();

        boolean agentStarted = lines.stream().anyMatch(l -> l.contains("Agent starting"));
        boolean agentInstalled = lines.stream().anyMatch(l -> l.contains("Agent installed"));

        assertTrue(agentStarted, "Agent should have started");
        assertTrue(agentInstalled, "Agent should have been installed");
    }
}
