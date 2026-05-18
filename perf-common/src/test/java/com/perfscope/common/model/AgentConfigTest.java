package com.perfscope.common.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AgentConfigTest {

    @Test
    void testDefaultConfig() {
        AgentConfig config = new AgentConfig();
        assertEquals("default", config.getProjectId());
        assertEquals(1000, config.getDefaultThresholdMs());
        assertEquals(1.0, config.getBaseSamplingRate());
        assertEquals("kafka", config.getTransportType());
    }

    @Test
    void testFromArgs() {
        String args = "projectId=order-service,threshold=500,samplingRate=0.1,kafkaBootstrap=kafka:9092";
        AgentConfig config = AgentConfig.fromArgs(args);
        assertEquals("order-service", config.getProjectId());
        assertEquals(500, config.getDefaultThresholdMs());
        assertEquals(0.1, config.getBaseSamplingRate());
        assertEquals("kafka:9092", config.getKafkaBootstrapServers());
    }

    @Test
    void testEmptyArgs() {
        AgentConfig config = AgentConfig.fromArgs("");
        assertNotNull(config);
        assertEquals("default", config.getProjectId());
    }

    @Test
    void testNullArgs() {
        AgentConfig config = AgentConfig.fromArgs(null);
        assertNotNull(config);
    }
}
