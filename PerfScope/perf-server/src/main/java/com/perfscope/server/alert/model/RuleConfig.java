package com.perfscope.server.alert.model;

import java.util.List;

public class RuleConfig {

    // threshold / consecutive / window / dead shared
    private String field;
    private String operator;
    private Long value;
    private String severity;

    // consecutive
    private Integer consecutiveCount;
    private Integer windowSeconds;

    // window
    private String windowType;
    private String thresholdType;
    private Double thresholdValue;

    // trend
    private String metric;
    private String compareWith;
    private Double ratio;
    private Double increasePercent;

    // dead
    private Integer minRequests;

    // threshold multi-condition
    private List<ThresholdCondition> conditions;

    public String getField() {
        return field;
    }

    public void setField(String field) {
        this.field = field;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public Long getValue() {
        return value;
    }

    public void setValue(Long value) {
        this.value = value;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public Integer getConsecutiveCount() {
        return consecutiveCount;
    }

    public void setConsecutiveCount(Integer consecutiveCount) {
        this.consecutiveCount = consecutiveCount;
    }

    public Integer getWindowSeconds() {
        return windowSeconds;
    }

    public void setWindowSeconds(Integer windowSeconds) {
        this.windowSeconds = windowSeconds;
    }

    public String getWindowType() {
        return windowType;
    }

    public void setWindowType(String windowType) {
        this.windowType = windowType;
    }

    public String getThresholdType() {
        return thresholdType;
    }

    public void setThresholdType(String thresholdType) {
        this.thresholdType = thresholdType;
    }

    public Double getThresholdValue() {
        return thresholdValue;
    }

    public void setThresholdValue(Double thresholdValue) {
        this.thresholdValue = thresholdValue;
    }

    public String getMetric() {
        return metric;
    }

    public void setMetric(String metric) {
        this.metric = metric;
    }

    public String getCompareWith() {
        return compareWith;
    }

    public void setCompareWith(String compareWith) {
        this.compareWith = compareWith;
    }

    public Double getRatio() {
        return ratio;
    }

    public void setRatio(Double ratio) {
        this.ratio = ratio;
    }

    public Double getIncreasePercent() {
        return increasePercent;
    }

    public void setIncreasePercent(Double increasePercent) {
        this.increasePercent = increasePercent;
    }

    public Integer getMinRequests() {
        return minRequests;
    }

    public void setMinRequests(Integer minRequests) {
        this.minRequests = minRequests;
    }

    public List<ThresholdCondition> getConditions() {
        return conditions;
    }

    public void setConditions(List<ThresholdCondition> conditions) {
        this.conditions = conditions;
    }

    public static class ThresholdCondition {
        private String field;
        private String operator;
        private Long value;
        private String severity;

        public String getField() {
            return field;
        }

        public void setField(String field) {
            this.field = field;
        }

        public String getOperator() {
            return operator;
        }

        public void setOperator(String operator) {
            this.operator = operator;
        }

        public Long getValue() {
            return value;
        }

        public void setValue(Long value) {
            this.value = value;
        }

        public String getSeverity() {
            return severity;
        }

        public void setSeverity(String severity) {
            this.severity = severity;
        }
    }
}
