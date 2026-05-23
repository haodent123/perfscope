package com.perfscope.common.model;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AgentConfig {

    private static final Logger log = LoggerFactory.getLogger(AgentConfig.class);

    private String projectId = "default";
    private String projectName = "Default Project";
    private String env = "dev";
    private String version = "1.0.0";

    private long defaultThresholdMs = 1000;
    private long stacktraceThresholdMs = 3000;

    private double baseSamplingRate = 1.0;
    private boolean adaptiveSampling = false;

    private String transportType = "kafka";
    private String kafkaBootstrapServers = "localhost:9092";
    private String topicRequests = "perf.requests.v1";
    private String topicSlow = "perf.slow-requests.v1";
    private String kafkaAcks = "1";
    private int kafkaRetries = 3;
    private int kafkaBatchSize = 200;
    private int kafkaLingerMs = 100;

    private int bufferSize = 4096;
    private int flushIntervalMs = 1000;
    private int batchSize = 200;

    private boolean spillEnabled = true;
    private String spillDir = ".perfscope/spill";
    private String interceptClasses = ""; // comma-separated list of extra classes to intercept

    private int degradeDurationSec = 60;
    private String configServerUrl = "";
    private long maxCpuPercent = 50;
    private long maxMemoryMb = 0;

    public AgentConfig() {}

    public static AgentConfig fromArgs(String agentArgs) {
        AgentConfig config = new AgentConfig();
        if (agentArgs == null || agentArgs.isEmpty()) {
            return config;
        }
        for (String pair : agentArgs.split(",")) {
            String[] kv = pair.split("=", 2);
            if (kv.length != 2) continue;
            String key = kv[0].trim();
            String value = kv[1].trim();
            try {
                switch (key) {
                    case "projectId": config.projectId = value; break;
                    case "project": config.projectId = value; break;
                    case "env": config.env = value; break;
                    case "version": config.version = value; break;
                    case "threshold": config.defaultThresholdMs = Long.parseLong(value); break;
                    case "stacktraceThreshold": config.stacktraceThresholdMs = Long.parseLong(value); break;
                    case "samplingRate": config.baseSamplingRate = Double.parseDouble(value); break;
                    case "kafkaBootstrap": config.kafkaBootstrapServers = value; break;
                    case "topicRequests": config.topicRequests = value; break;
                    case "topicSlow": config.topicSlow = value; break;
                    case "bufferSize": config.bufferSize = Integer.parseInt(value); break;
                    case "batchSize": config.batchSize = Integer.parseInt(value); break;
                    case "transportType": config.transportType = value; break;
                    case "spillDir": config.spillDir = value; break;
                    case "interceptClasses": config.interceptClasses = value; break;
                    case "maxCpuPercent": config.maxCpuPercent = Long.parseLong(value); break;
                    case "maxMemoryMb": config.maxMemoryMb = Long.parseLong(value); break;
                }
            } catch (NumberFormatException e) {
                log.warn("[Perfscope] Invalid config value for '{}': '{}', using default", key, value);
            }
        }
        return config;
    }

    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }

    public String getProjectName() { return projectName; }
    public void setProjectName(String projectName) { this.projectName = projectName; }

    public String getEnv() { return env; }
    public void setEnv(String env) { this.env = env; }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public long getDefaultThresholdMs() { return defaultThresholdMs; }
    public void setDefaultThresholdMs(long defaultThresholdMs) { this.defaultThresholdMs = defaultThresholdMs; }

    public long getStacktraceThresholdMs() { return stacktraceThresholdMs; }
    public void setStacktraceThresholdMs(long stacktraceThresholdMs) { this.stacktraceThresholdMs = stacktraceThresholdMs; }

    public double getBaseSamplingRate() { return baseSamplingRate; }
    public void setBaseSamplingRate(double baseSamplingRate) { this.baseSamplingRate = baseSamplingRate; }

    public boolean isAdaptiveSampling() { return adaptiveSampling; }
    public void setAdaptiveSampling(boolean adaptiveSampling) { this.adaptiveSampling = adaptiveSampling; }

    public String getTransportType() { return transportType; }
    public void setTransportType(String transportType) { this.transportType = transportType; }

    public String getKafkaBootstrapServers() { return kafkaBootstrapServers; }
    public void setKafkaBootstrapServers(String kafkaBootstrapServers) { this.kafkaBootstrapServers = kafkaBootstrapServers; }

    public String getTopicRequests() { return topicRequests; }
    public void setTopicRequests(String topicRequests) { this.topicRequests = topicRequests; }

    public String getTopicSlow() { return topicSlow; }
    public void setTopicSlow(String topicSlow) { this.topicSlow = topicSlow; }

    public String getKafkaAcks() { return kafkaAcks; }
    public void setKafkaAcks(String kafkaAcks) { this.kafkaAcks = kafkaAcks; }

    public int getKafkaRetries() { return kafkaRetries; }
    public void setKafkaRetries(int kafkaRetries) { this.kafkaRetries = kafkaRetries; }

    public int getKafkaBatchSize() { return kafkaBatchSize; }
    public void setKafkaBatchSize(int kafkaBatchSize) { this.kafkaBatchSize = kafkaBatchSize; }

    public int getKafkaLingerMs() { return kafkaLingerMs; }
    public void setKafkaLingerMs(int kafkaLingerMs) { this.kafkaLingerMs = kafkaLingerMs; }

    public int getBufferSize() { return bufferSize; }
    public void setBufferSize(int bufferSize) { this.bufferSize = bufferSize; }

    public int getFlushIntervalMs() { return flushIntervalMs; }
    public void setFlushIntervalMs(int flushIntervalMs) { this.flushIntervalMs = flushIntervalMs; }

    public int getBatchSize() { return batchSize; }
    public void setBatchSize(int batchSize) { this.batchSize = batchSize; }

    public boolean isSpillEnabled() { return spillEnabled; }
    public void setSpillEnabled(boolean spillEnabled) { this.spillEnabled = spillEnabled; }

    public String getSpillDir() { return spillDir; }
    public void setSpillDir(String spillDir) { this.spillDir = spillDir; }

    public String getInterceptClasses() { return interceptClasses; }
    public void setInterceptClasses(String interceptClasses) { this.interceptClasses = interceptClasses; }

    public int getDegradeDurationSec() { return degradeDurationSec; }
    public void setDegradeDurationSec(int degradeDurationSec) { this.degradeDurationSec = degradeDurationSec; }

    public String getConfigServerUrl() { return configServerUrl; }
    public void setConfigServerUrl(String configServerUrl) { this.configServerUrl = configServerUrl; }

    public long getMaxCpuPercent() { return maxCpuPercent; }
    public void setMaxCpuPercent(long maxCpuPercent) { this.maxCpuPercent = maxCpuPercent; }

    public long getMaxMemoryMb() { return maxMemoryMb; }
    public void setMaxMemoryMb(long maxMemoryMb) { this.maxMemoryMb = maxMemoryMb; }
}
