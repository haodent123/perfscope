package com.perfscope.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDateTime;

@TableName("alert_rule")
public class AlertRule {

    @TableId(type = IdType.AUTO)
    private Long id;

    @NotBlank(message = "projectId is required")
    private String projectId;

    @NotBlank(message = "name is required")
    private String name;

    private String description;

    @NotBlank(message = "ruleType is required")
    private String ruleType;

    @NotBlank(message = "ruleConfig is required")
    private String ruleConfig;

    private String severity;
    private String channels;

    @Positive(message = "throttleMinutes must be positive")
    private Integer throttleMinutes;

    private Integer silenceEnabled;

    @Positive(message = "silenceMaxHours must be positive")
    private Integer silenceMaxHours;

    private String scheduleType;
    private String scheduleConfig;

    private Integer enabled;
    private String createdBy;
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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getRuleType() {
        return ruleType;
    }

    public void setRuleType(String ruleType) {
        this.ruleType = ruleType;
    }

    public String getRuleConfig() {
        return ruleConfig;
    }

    public void setRuleConfig(String ruleConfig) {
        this.ruleConfig = ruleConfig;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public String getChannels() {
        return channels;
    }

    public void setChannels(String channels) {
        this.channels = channels;
    }

    public Integer getThrottleMinutes() {
        return throttleMinutes;
    }

    public void setThrottleMinutes(Integer throttleMinutes) {
        this.throttleMinutes = throttleMinutes;
    }

    public Integer getSilenceEnabled() {
        return silenceEnabled;
    }

    public void setSilenceEnabled(Integer silenceEnabled) {
        this.silenceEnabled = silenceEnabled;
    }

    public Integer getSilenceMaxHours() {
        return silenceMaxHours;
    }

    public void setSilenceMaxHours(Integer silenceMaxHours) {
        this.silenceMaxHours = silenceMaxHours;
    }

    public String getScheduleType() {
        return scheduleType;
    }

    public void setScheduleType(String scheduleType) {
        this.scheduleType = scheduleType;
    }

    public String getScheduleConfig() {
        return scheduleConfig;
    }

    public void setScheduleConfig(String scheduleConfig) {
        this.scheduleConfig = scheduleConfig;
    }

    public Integer getEnabled() {
        return enabled;
    }

    public void setEnabled(Integer enabled) {
        this.enabled = enabled;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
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
