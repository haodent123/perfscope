package com.perfscope.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("analysis_task")
public class AnalysisTask {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String projectId;
    private String interfacePath;
    private String httpMethod;
    private String status; // PENDING, RUNNING, SUCCESS, FAILED, CANCELLED
    private String codeHash;
    private String slowSamples;
    private String trendData;
    private String sourceCode;
    private String parsedMetadata;
    private String resultJson;
    private String suggestions;
    private String bottleneck;
    private Integer confidence;
    private String modelProvider;
    private Integer tokensUsed;
    private BigDecimal costUsd;
    private Integer feedbackHelpful;
    private String feedbackComment;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }

    public String getInterfacePath() { return interfacePath; }
    public void setInterfacePath(String interfacePath) { this.interfacePath = interfacePath; }

    public String getHttpMethod() { return httpMethod; }
    public void setHttpMethod(String httpMethod) { this.httpMethod = httpMethod; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCodeHash() { return codeHash; }
    public void setCodeHash(String codeHash) { this.codeHash = codeHash; }

    public String getSlowSamples() { return slowSamples; }
    public void setSlowSamples(String slowSamples) { this.slowSamples = slowSamples; }

    public String getTrendData() { return trendData; }
    public void setTrendData(String trendData) { this.trendData = trendData; }

    public String getSourceCode() { return sourceCode; }
    public void setSourceCode(String sourceCode) { this.sourceCode = sourceCode; }

    public String getParsedMetadata() { return parsedMetadata; }
    public void setParsedMetadata(String parsedMetadata) { this.parsedMetadata = parsedMetadata; }

    public String getResultJson() { return resultJson; }
    public void setResultJson(String resultJson) { this.resultJson = resultJson; }

    public String getSuggestions() { return suggestions; }
    public void setSuggestions(String suggestions) { this.suggestions = suggestions; }

    public String getBottleneck() { return bottleneck; }
    public void setBottleneck(String bottleneck) { this.bottleneck = bottleneck; }

    public Integer getConfidence() { return confidence; }
    public void setConfidence(Integer confidence) { this.confidence = confidence; }

    public String getModelProvider() { return modelProvider; }
    public void setModelProvider(String modelProvider) { this.modelProvider = modelProvider; }

    public Integer getTokensUsed() { return tokensUsed; }
    public void setTokensUsed(Integer tokensUsed) { this.tokensUsed = tokensUsed; }

    public BigDecimal getCostUsd() { return costUsd; }
    public void setCostUsd(BigDecimal costUsd) { this.costUsd = costUsd; }

    public Integer getFeedbackHelpful() { return feedbackHelpful; }
    public void setFeedbackHelpful(Integer feedbackHelpful) { this.feedbackHelpful = feedbackHelpful; }

    public String getFeedbackComment() { return feedbackComment; }
    public void setFeedbackComment(String feedbackComment) { this.feedbackComment = feedbackComment; }

    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }

    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
