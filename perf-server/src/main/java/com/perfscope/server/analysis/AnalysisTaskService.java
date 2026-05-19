package com.perfscope.server.analysis;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.perfscope.server.entity.AnalysisTask;
import com.perfscope.server.llm.*;
import com.perfscope.server.mapper.AnalysisTaskMapper;
import com.perfscope.server.parser.CodeStructure;
import com.perfscope.server.parser.JavaSourceParser;
import com.perfscope.server.service.RedisService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
public class AnalysisTaskService {

    private static final Logger log = LoggerFactory.getLogger(AnalysisTaskService.class);
    private static final String CACHE_PREFIX = "perfscope:analysis:cache:";

    private final AnalysisTaskMapper analysisTaskMapper;
    private final List<LlmProvider> llmProviders;
    private final PromptBuilder promptBuilder;
    private final ResultParser resultParser;
    private final RedisService redisService;
    private final JavaSourceParser javaSourceParser;
    private final ObjectMapper objectMapper;

    public AnalysisTaskService(AnalysisTaskMapper analysisTaskMapper,
                               List<LlmProvider> llmProviders,
                               PromptBuilder promptBuilder,
                               ResultParser resultParser,
                               RedisService redisService,
                               JavaSourceParser javaSourceParser,
                               ObjectMapper objectMapper) {
        this.analysisTaskMapper = analysisTaskMapper;
        this.llmProviders = llmProviders;
        this.promptBuilder = promptBuilder;
        this.resultParser = resultParser;
        this.redisService = redisService;
        this.javaSourceParser = javaSourceParser;
        this.objectMapper = objectMapper;
    }

    public AnalysisTask createTask(String projectId, String interfacePath, String httpMethod,
                                    String codeHash, String slowSamples, String trendData, String sourceCode) {
        // Check cache first
        if (codeHash != null && !codeHash.isBlank()) {
            String cacheKey = CACHE_PREFIX + projectId + ":" + codeHash;
            Object cached = redisService.get(cacheKey);
            if (cached != null) {
                log.info("[Analysis] Cache hit for codeHash={}", codeHash);
                AnalysisTask task = new AnalysisTask();
                task.setProjectId(projectId);
                task.setInterfacePath(interfacePath);
                task.setHttpMethod(httpMethod);
                task.setCodeHash(codeHash);
                task.setStatus("SUCCESS");
                task.setResultJson(cached.toString());
                task.setCreatedAt(LocalDateTime.now());
                task.setCompletedAt(LocalDateTime.now());
                analysisTaskMapper.insert(task);
                return task;
            }
        }

        AnalysisTask task = new AnalysisTask();
        task.setProjectId(projectId);
        task.setInterfacePath(interfacePath);
        task.setHttpMethod(httpMethod);
        task.setCodeHash(codeHash != null ? codeHash : "");
        task.setSlowSamples(slowSamples);
        task.setTrendData(trendData);
        task.setSourceCode(sourceCode);
        task.setStatus("PENDING");
        task.setCreatedAt(LocalDateTime.now());
        analysisTaskMapper.insert(task);

        // Push to Redis queue for worker processing
        redisService.lPush("perfscope:analysis:queue", String.valueOf(task.getId()));
        log.info("[Analysis] Task {} created and queued", task.getId());
        return task;
    }

    public AnalysisTask getTask(Long id) {
        return analysisTaskMapper.selectById(id);
    }

    public List<AnalysisTask> listByInterface(String projectId, String interfacePath) {
        return analysisTaskMapper.selectList(
                new QueryWrapper<AnalysisTask>()
                        .eq("project_id", projectId)
                        .eq("interface_path", interfacePath)
                        .orderByDesc("created_at"));
    }

    public void submitFeedback(Long taskId, boolean helpful, String comment) {
        AnalysisTask task = analysisTaskMapper.selectById(taskId);
        if (task == null) {
            throw new IllegalArgumentException("Task not found: " + taskId);
        }
        task.setFeedbackHelpful(helpful ? 1 : 0);
        task.setFeedbackComment(comment);
        analysisTaskMapper.updateById(task);
    }

    @Async("notificationExecutor")
    public CompletableFuture<Void> executeTask(Long taskId) {
        AnalysisTask task = analysisTaskMapper.selectById(taskId);
        if (task == null || !"PENDING".equals(task.getStatus())) {
            return CompletableFuture.completedFuture(null);
        }

        task.setStatus("RUNNING");
        task.setStartedAt(LocalDateTime.now());
        analysisTaskMapper.updateById(task);

        try {
            LlmProvider provider = selectProvider();
            String systemPrompt = promptBuilder.buildSystemPrompt();
            String userPrompt = buildUserPromptWithFallback(task);

            LlmResponse response = provider.chat(systemPrompt, userPrompt);

            if (response.isSuccess()) {
                ResultParser.ParsedResult parsed = resultParser.parse(response.getContent());
                task.setStatus(parsed.isValid() ? "SUCCESS" : "FAILED");
                task.setBottleneck(parsed.getBottleneck());
                task.setConfidence(parsed.getConfidence());
                task.setSuggestions(parsed.getSuggestionsJson());
                task.setResultJson(response.getContent());
                task.setModelProvider(provider.getName());
                task.setTokensUsed(response.getTokensUsed());
                task.setCostUsd(BigDecimal.valueOf(response.getCostUsd()));

                // Cache result
                if (task.getCodeHash() != null && !task.getCodeHash().isBlank()) {
                    redisService.set(CACHE_PREFIX + task.getProjectId() + ":" + task.getCodeHash(), response.getContent(), 86400);
                }
            } else {
                task.setStatus("FAILED");
                task.setBottleneck("LLM调用失败: " + response.getError());
            }
        } catch (Exception e) {
            log.error("[Analysis] Task {} execution failed", taskId, e);
            task.setStatus("FAILED");
            task.setBottleneck("执行异常: " + e.getMessage());
        }

        task.setCompletedAt(LocalDateTime.now());
        analysisTaskMapper.updateById(task);
        return CompletableFuture.completedFuture(null);
    }

    private String buildUserPromptWithFallback(AnalysisTask task) {
        String sourceCode = task.getSourceCode();
        if (sourceCode != null && !sourceCode.isBlank()) {
            try {
                CodeStructure structure = javaSourceParser.parse(sourceCode);
                if (structure != null) {
                    String json = objectMapper.writeValueAsString(structure);
                    task.setParsedMetadata(json);
                    return promptBuilder.buildEnrichedUserPrompt(task, structure);
                }
            } catch (Exception e) {
                log.warn("[Analysis] Java source parser failed for task {}, falling back to raw prompt. Error: {}",
                        task.getId(), e.getMessage());
                task.setParsedMetadata(null);
            }
        }
        return promptBuilder.buildUserPrompt(task);
    }

    private LlmProvider selectProvider() {
        for (LlmProvider provider : llmProviders) {
            if (provider.isAvailable()) {
                return provider;
            }
        }
        // Fallback to mock
        return llmProviders.stream()
                .filter(p -> "mock".equals(p.getName()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No LLM provider available"));
    }
}
