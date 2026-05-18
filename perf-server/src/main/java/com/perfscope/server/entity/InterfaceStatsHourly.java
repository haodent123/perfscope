package com.perfscope.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDate;
import java.time.LocalDateTime;

@TableName("interface_stats_hourly")
public class InterfaceStatsHourly {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String projectId;
    private String interfacePath;
    private String httpMethod;
    private LocalDate statDate;
    private Integer statHour;
    private Long totalCount;
    private Long slowCount;
    private Long errorCount;
    private Double avgMs;
    private Long maxMs;
    private Long p95Ms;
    private Long p99Ms;
    private LocalDateTime createdAt;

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

    public LocalDate getStatDate() {
        return statDate;
    }

    public void setStatDate(LocalDate statDate) {
        this.statDate = statDate;
    }

    public Integer getStatHour() {
        return statHour;
    }

    public void setStatHour(Integer statHour) {
        this.statHour = statHour;
    }

    public Long getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(Long totalCount) {
        this.totalCount = totalCount;
    }

    public Long getSlowCount() {
        return slowCount;
    }

    public void setSlowCount(Long slowCount) {
        this.slowCount = slowCount;
    }

    public Long getErrorCount() {
        return errorCount;
    }

    public void setErrorCount(Long errorCount) {
        this.errorCount = errorCount;
    }

    public Double getAvgMs() {
        return avgMs;
    }

    public void setAvgMs(Double avgMs) {
        this.avgMs = avgMs;
    }

    public Long getMaxMs() {
        return maxMs;
    }

    public void setMaxMs(Long maxMs) {
        this.maxMs = maxMs;
    }

    public Long getP95Ms() {
        return p95Ms;
    }

    public void setP95Ms(Long p95Ms) {
        this.p95Ms = p95Ms;
    }

    public Long getP99Ms() {
        return p99Ms;
    }

    public void setP99Ms(Long p99Ms) {
        this.p99Ms = p99Ms;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
