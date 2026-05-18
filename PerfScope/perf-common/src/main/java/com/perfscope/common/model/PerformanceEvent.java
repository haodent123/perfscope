package com.perfscope.common.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class PerformanceEvent {

    @JsonProperty("trace_id")
    private String traceId;

    @JsonProperty("span_id")
    private String spanId;

    @JsonProperty("project_id")
    private String projectId;

    @JsonProperty("interface_path")
    private String interfacePath;

    @JsonProperty("http_method")
    private String httpMethod;

    @JsonProperty("status_code")
    private int statusCode;

    @JsonProperty("duration_ms")
    private long durationMs;

    @JsonProperty("threshold_ms")
    private long thresholdMs;

    @JsonProperty("request_params")
    private String requestParams;

    @JsonProperty("stack_trace")
    private String stackTrace;

    @JsonProperty("client_ip")
    private String clientIp;

    @JsonProperty("agent_version")
    private String agentVersion;

    @JsonProperty("timestamp")
    private Instant timestamp;

    @JsonProperty("tags")
    private Map<String, String> tags;

    public PerformanceEvent() {}

    public String getTraceId() { return traceId; }
    public void setTraceId(String traceId) { this.traceId = traceId; }

    public String getSpanId() { return spanId; }
    public void setSpanId(String spanId) { this.spanId = spanId; }

    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }

    public String getInterfacePath() { return interfacePath; }
    public void setInterfacePath(String interfacePath) { this.interfacePath = interfacePath; }

    public String getHttpMethod() { return httpMethod; }
    public void setHttpMethod(String httpMethod) { this.httpMethod = httpMethod; }

    public int getStatusCode() { return statusCode; }
    public void setStatusCode(int statusCode) { this.statusCode = statusCode; }

    public long getDurationMs() { return durationMs; }
    public void setDurationMs(long durationMs) { this.durationMs = durationMs; }

    public long getThresholdMs() { return thresholdMs; }
    public void setThresholdMs(long thresholdMs) { this.thresholdMs = thresholdMs; }

    public String getRequestParams() { return requestParams; }
    public void setRequestParams(String requestParams) { this.requestParams = requestParams; }

    public String getStackTrace() { return stackTrace; }
    public void setStackTrace(String stackTrace) { this.stackTrace = stackTrace; }

    public String getClientIp() { return clientIp; }
    public void setClientIp(String clientIp) { this.clientIp = clientIp; }

    public String getAgentVersion() { return agentVersion; }
    public void setAgentVersion(String agentVersion) { this.agentVersion = agentVersion; }

    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }

    public Map<String, String> getTags() { return tags; }
    public void setTags(Map<String, String> tags) { this.tags = tags; }

    public boolean isSlow() {
        return durationMs >= thresholdMs;
    }

    @Override
    public String toString() {
        return "PerformanceEvent{" +
                "traceId='" + traceId + '\'' +
                ", projectId='" + projectId + '\'' +
                ", interfacePath='" + interfacePath + '\'' +
                ", statusCode=" + statusCode +
                ", durationMs=" + durationMs +
                ", thresholdMs=" + thresholdMs +
                ", timestamp=" + timestamp +
                '}';
    }
}
