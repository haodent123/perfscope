package com.perfscope.server.model;

public class InterfaceStatsDto {

    private String interfacePath;
    private String httpMethod;
    private long totalCount;
    private long slowCount;
    private long errorCount;
    private double slowRate;
    private double errorRate;
    private double avgMs;
    private long maxMs;
    private long p95Ms;
    private long p99Ms;

    public String getInterfacePath() {
        return interfacePath;
    }

    public void setInterfacePath(String interfacePath) {
        this.interfacePath = interfacePath;
    }

    public String getHttpMethod() {
        return httpMethod;
    }

    public void setHttpMethod(String httpMethod) {
        this.httpMethod = httpMethod;
    }

    public long getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(long totalCount) {
        this.totalCount = totalCount;
    }

    public long getSlowCount() {
        return slowCount;
    }

    public void setSlowCount(long slowCount) {
        this.slowCount = slowCount;
    }

    public long getErrorCount() {
        return errorCount;
    }

    public void setErrorCount(long errorCount) {
        this.errorCount = errorCount;
    }

    public double getSlowRate() {
        return slowRate;
    }

    public void setSlowRate(double slowRate) {
        this.slowRate = slowRate;
    }

    public double getErrorRate() {
        return errorRate;
    }

    public void setErrorRate(double errorRate) {
        this.errorRate = errorRate;
    }

    public double getAvgMs() {
        return avgMs;
    }

    public void setAvgMs(double avgMs) {
        this.avgMs = avgMs;
    }

    public long getMaxMs() {
        return maxMs;
    }

    public void setMaxMs(long maxMs) {
        this.maxMs = maxMs;
    }

    public long getP95Ms() {
        return p95Ms;
    }

    public void setP95Ms(long p95Ms) {
        this.p95Ms = p95Ms;
    }

    public long getP99Ms() {
        return p99Ms;
    }

    public void setP99Ms(long p99Ms) {
        this.p99Ms = p99Ms;
    }
































}
