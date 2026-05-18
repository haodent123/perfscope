package com.perfscope.server.model;

import java.util.List;

public class OverviewDto {

    private String projectId;
    private String range;
    private Summary summary;
    private List<TrendPoint> trend5Min;
    private List<TopInterface> topSlowInterfaces;

    public String getProjectId() {
        return projectId;
    }

    public void setProjectId(String projectId) {
        this.projectId = projectId;
    }

    public String getRange() {
        return range;
    }

    public void setRange(String range) {
        this.range = range;
    }

    public Summary getSummary() {
        return summary;
    }

    public void setSummary(Summary summary) {
        this.summary = summary;
    }

    public List<TrendPoint> getTrend5Min() {
        return trend5Min;
    }

    public void setTrend5Min(List<TrendPoint> trend5Min) {
        this.trend5Min = trend5Min;
    }

    public List<TopInterface> getTopSlowInterfaces() {
        return topSlowInterfaces;
    }

    public void setTopSlowInterfaces(List<TopInterface> topSlowInterfaces) {
        this.topSlowInterfaces = topSlowInterfaces;
    }

    public static class Summary {
        private long totalRequests;
        private long slowCount;
        private double slowRate;
        private double avgDurationMs;
        private long p95DurationMs;
        private long p99DurationMs;

        public long getTotalRequests() {
            return totalRequests;
        }

        public void setTotalRequests(long totalRequests) {
            this.totalRequests = totalRequests;
        }

        public long getSlowCount() {
            return slowCount;
        }

        public void setSlowCount(long slowCount) {
            this.slowCount = slowCount;
        }

        public double getSlowRate() {
            return slowRate;
        }

        public void setSlowRate(double slowRate) {
            this.slowRate = slowRate;
        }

        public double getAvgDurationMs() {
            return avgDurationMs;
        }

        public void setAvgDurationMs(double avgDurationMs) {
            this.avgDurationMs = avgDurationMs;
        }

        public long getP95DurationMs() {
            return p95DurationMs;
        }

        public void setP95DurationMs(long p95DurationMs) {
            this.p95DurationMs = p95DurationMs;
        }

        public long getP99DurationMs() {
            return p99DurationMs;
        }

        public void setP99DurationMs(long p99DurationMs) {
            this.p99DurationMs = p99DurationMs;
        }
    }

    public static class TrendPoint {
        private String timestamp;
        private long totalCount;
        private long slowCount;
        private double avgMs;
        private long p95Ms;
        private long p99Ms;

        public String getTimestamp() {
            return timestamp;
        }

        public void setTimestamp(String timestamp) {
            this.timestamp = timestamp;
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

        public double getAvgMs() {
            return avgMs;
        }

        public void setAvgMs(double avgMs) {
            this.avgMs = avgMs;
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

    public static class TopInterface {
        private String interfacePath;
        private String httpMethod;
        private long slowCount;
        private double slowRate;
        private double avgMs;
        private long p95Ms;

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

        public long getSlowCount() {
            return slowCount;
        }

        public void setSlowCount(long slowCount) {
            this.slowCount = slowCount;
        }

        public double getSlowRate() {
            return slowRate;
        }

        public void setSlowRate(double slowRate) {
            this.slowRate = slowRate;
        }

        public double getAvgMs() {
            return avgMs;
        }

        public void setAvgMs(double avgMs) {
            this.avgMs = avgMs;
        }

        public long getP95Ms() {
            return p95Ms;
        }

        public void setP95Ms(long p95Ms) {
            this.p95Ms = p95Ms;
        }
    }
}
