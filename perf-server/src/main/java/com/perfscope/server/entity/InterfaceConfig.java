package com.perfscope.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

@TableName("interface_config")
public class InterfaceConfig {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String projectId;
    private String interfacePath;
    private String httpMethod;
    private Long thresholdMs;
    private Long stacktraceThresholdMs;
    private Double samplingRate;
    private Integer alertEnabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getProjectId() {
        return projectId;
    }

    public void setProjectId(String projectId) {
        this.projectId = projectId;
    }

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

    public Long getThresholdMs() {
        return thresholdMs;
    }

    public void setThresholdMs(Long thresholdMs) {
        this.thresholdMs = thresholdMs;
    }

    public Long getStacktraceThresholdMs() {
        return stacktraceThresholdMs;
    }

    public void setStacktraceThresholdMs(Long stacktraceThresholdMs) {
        this.stacktraceThresholdMs = stacktraceThresholdMs;
    }

    public Double getSamplingRate() {
        return samplingRate;
    }

    public void setSamplingRate(Double samplingRate) {
        this.samplingRate = samplingRate;
    }

    public Integer getAlertEnabled() {
        return alertEnabled;
    }

    public void setAlertEnabled(Integer alertEnabled) {
        this.alertEnabled = alertEnabled;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }





























}
