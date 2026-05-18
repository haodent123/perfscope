# 06 — LLM 分析引擎细化方案

> 模块: LLM Analysis Engine  
> 对应总方案: [3.6 LLM 大模型分析模块](../性能监控平台设计方案-v2.1.md#36-llm-大模型分析模块)  
> 版本: v1.0 | 日期: 2026-05-17

---

## 目录

1. [概述](#1-概述)
2. [架构设计](#2-架构设计)
3. [异步任务调度](#3-异步任务调度)
4. [上下文收集](#4-上下文收集)
5. [AST 代码切片](#5-ast-代码切片)
6. [Prompt 工程](#6-prompt-工程)
7. [LLM 调用与结果处理](#7-llm-调用与结果处理)
8. [成本与安全控制](#8-成本与安全控制)
9. [反馈与持续优化](#9-反馈与持续优化)
10. [配置说明](#10-配置说明)
11. [实现要点](#11-实现要点)
12. [验收标准](#12-验收标准)
13. [附录](#13-附录)

---

## 1. 概述

### 1.1 模块职责

LLM 分析引擎利用大语言模型的代码理解和推理能力，**自动分析慢请求背后的性能瓶颈**，并提供可执行的优化建议。核心职责：

1. **异步任务调度**: 管理分析任务的创建、排队、执行和状态追踪
2. **上下文收集**: 聚合接口的慢请求样本、性能趋势、源码等上下文
3. **代码切片**: 从源码中提取最相关的代码片段（入口方法 + 调用链）
4. **Prompt 工程**: 构建高质量的 Few-shot + CoT Prompt
5. **结果解析**: 验证 LLM 输出，提取结构化结果
6. **成本与安全**: 控制 Token 消耗，保护代码隐私

### 1.2 设计目标

| 目标 | 指标 |
|------|------|
| 分析延迟 | p95 完成时间 < 60s |
| 输出质量 | JSON 解析成功率 > 95% |
| 成本可控 | 单次分析 < $0.05 (Claude Sonnet) |
| 缓存命中率 | > 60%（代码未变更时） |
| 用户满意度 | 反馈 helpful 率 > 70% |

### 1.3 模块边界

```
上游: API 服务 (04)
  │
  ├─ POST /analysis/async        创建分析任务
  ├─ GET  /analysis/result/{id}  查询结果
  └─ POST /analysis/feedback     提交反馈
  │
  ▼
┌─────────────────────────────────────────────────────────────┐
│                   LLM 分析引擎 (本模块)                      │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────┐ │
│  │  Task       │  │  Context    │  │  LLM                │ │
│  │  Scheduler  │  │  Collector  │  │  Invoker            │ │
│  │             │  │             │  │                     │ │
│  │ ├─ Redis    │  │ ├─ Slow     │  │ ├─ Anthropic SDK   │ │
│  │ │   Queue   │  │ │   Samples │  │ ├─ OpenAI SDK      │ │
│  │ ├─ Worker   │  │ ├─ Trend    │  │ ├─ Local Model     │ │
│  │ │   Pool    │  │ │   Data    │  │ └─ Streaming       │ │
│  │ └─ Status   │  │ ├─ Source   │  │                     │ │
│  │     Track   │  │ │   Code    │  │                     │ │
│  └──────┬──────┘  │ └─ AST      │  │                     │ │
│         │         │   Slice     │  └─────────────────────┘ │
│         │         └──────┬──────┘            │              │
│         │                │                   │              │
│         └────────────────┴───────────────────┘              │
│                          │                                  │
│                   ┌──────┴──────┐                          │
│                   │  Result     │                          │
│                   │  Parser     │                          │
│                   │  & Cache    │                          │
│                   └─────────────┘                          │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
下游: 数据存储层 (03) ←────── 分析结果写入 MySQL (analysis_task)
```

---

## 2. 架构设计

### 2.1 整体架构

```
用户点击 "AI 分析"
  │
  ├─ POST /analysis/async
  │   │
  │   ├─ 1. 检查缓存 (code_hash + interface)
  │   │   ├─ 命中 ──→ 直接返回缓存结果
  │   │   └─ 未命中 ──→ 继续
  │   │
  │   ├─ 2. 检查限流 (项目/用户/全局)
  │   │   ├─ 超限 ──→ 返回 429
  │   │   └─ 通过 ──→ 继续
  │   │
  │   ├─ 3. 创建 analysis_task (MySQL)
  │   ├─ 4. 入队 Redis Sorted Set (score=priority)
  │   └─ 5. 返回 task_id + estimated_time
  │
  └─ GET /analysis/result/{task_id} (轮询/SSE)

AnalysisWorker (×3 并发)
  │
  ├─ loop:
  │   ├─ 1. BRPOP Redis 队列取任务
  │   ├─ 2. 更新 task status=running
  │   │
  │   ├─ 3. 收集上下文
  │   │   ├─ 慢请求样本 (最多 10 条)
  │   │   ├─ 7 天趋势数据
  │   │   ├─ 源码文件 (通过 code_path)
  │   │   └─ AST 代码切片
  │   │
  │   ├─ 4. 构建 Prompt (Few-shot + CoT)
  │   ├─ 5. Token 预算检查 (截断 if > 6000)
  │   │
  │   ├─ 6. 调用 LLM API (流式)
  │   │   ├─ SSE 推送进度给前端
  │   │   └─ 收集完整输出
  │   │
  │   ├─ 7. 解析 JSON Schema
  │   │   ├─ 成功 ──→ 验证字段完整性
  │   │   └─ 失败 ──→ 重试 (最多 2 次)
  │   │
  │   ├─ 8. 存储结果到 MySQL
  │   ├─ 9. 写入缓存 (Redis)
  │   └─ 10. 更新 task status=completed
```

### 2.2 时序图

```
Frontend    API Service    TaskScheduler    AnalysisWorker    LLM API     MySQL
   │              │               │                 │             │          │
   │  点击分析    │               │                 │             │          │
   │ ──────────> │               │                 │             │          │
   │              │  createTask   │                 │             │          │
   │              │ ─────────────>│                 │             │          │
   │              │               │  enqueue        │             │          │
   │              │               │ ───────────────>│             │          │
   │              │  task_id      │                 │             │          │
   │              │ <─────────────│                 │             │          │
   │  task_id     │               │                 │             │          │
   │ <─────────── │               │                 │             │          │
   │              │               │                 │ poll task   │          │
   │              │               │                 │ <───────────│          │
   │              │               │  status=running │             │          │
   │              │               │ <───────────────│             │          │
   │  进度更新    │               │                 │             │          │
   │ <─────────── │               │                 │ SSE stream  │          │
   │              │               │                 │ ─────────────────────> │
   │              │               │                 │             │          │
   │              │               │                 │ 调用 LLM    │          │
   │              │               │                 │ ───────────────────>   │
   │  结果片段    │               │                 │             │          │
   │ <─────────── │               │                 │ <────────────────────  │
   │              │               │                 │             │          │
   │              │               │  status=completed              │          │
   │              │               │ <──────────────────────────────│          │
   │  查看结果    │               │                 │             │          │
   │ ──────────> │               │                 │             │          │
   │  结果        │               │                 │             │          │
   │ <─────────── │               │                 │             │          │
```

---

## 3. 异步任务调度

### 3.1 任务队列设计

```java
@Component
public class AnalysisTaskScheduler {
    
    private static final String QUEUE_KEY = "perf:analysis:queue";
    private static final String WORKER_LOCK_KEY = "perf:analysis:worker:%s";
    
    @Autowired
    private StringRedisTemplate redisTemplate;
    
    @Autowired
    private AnalysisTaskMapper taskMapper;
    
    /**
     * 创建分析任务
     */
    public AnalysisTask createTask(CreateTaskRequest req) {
        // 检查缓存
        String codeHash = calculateCodeHash(req.getProjectId(), req.getInterfacePath());
        Optional<AnalysisTask> cached = findCachedResult(codeHash);
        if (cached.isPresent()) {
            return cached.get();
        }
        
        // 检查限流
        checkRateLimit(req.getProjectId(), req.getUserId());
        
        // 创建任务
        AnalysisTask task = new AnalysisTask();
        task.setTaskId(UUID.randomUUID().toString());
        task.setProjectId(req.getProjectId());
        task.setInterfacePath(req.getInterfacePath());
        task.setTraceId(req.getTraceId());
        task.setCodeHash(codeHash);
        task.setStatus("queued");
        task.setCreatedAt(LocalDateTime.now());
        
        taskMapper.insert(task);
        
        // 入队 (score = 优先级时间戳，支持插队)
        double score = System.currentTimeMillis() + getPriorityOffset(req);
        redisTemplate.opsForZSet().add(QUEUE_KEY, task.getTaskId(), score);
        
        return task;
    }
    
    /**
     * Worker 取任务
     */
    public Optional<AnalysisTask> pollTask(String workerId) {
        // 分布式锁，防止多个 Worker 取到同一任务
        String lockKey = String.format(WORKER_LOCK_KEY, workerId);
        
        Set<String> tasks = redisTemplate.opsForZSet()
            .rangeByScore(QUEUE_KEY, 0, System.currentTimeMillis(), 0, 1);
        
        if (tasks == null || tasks.isEmpty()) {
            return Optional.empty();
        }
        
        String taskId = tasks.iterator().next();
        
        // 移除队列
        Long removed = redisTemplate.opsForZSet().remove(QUEUE_KEY, taskId);
        if (removed == null || removed == 0) {
            return Optional.empty();  // 已被其他 Worker 取走
        }
        
        AnalysisTask task = taskMapper.selectByTaskId(taskId);
        task.setStatus("running");
        taskMapper.updateStatus(task);
        
        return Optional.of(task);
    }
}
```

### 3.2 Worker 实现

```java
@Component
public class AnalysisWorker implements Runnable {
    
    @Autowired
    private AnalysisTaskScheduler scheduler;
    
    @Autowired
    private ContextCollector contextCollector;
    
    @Autowired
    private LlmInvoker llmInvoker;
    
    @Autowired
    private ResultParser resultParser;
    
    @Autowired
    private SseEmitterManager sseManager;
    
    @Override
    public void run() {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                Optional<AnalysisTask> taskOpt = scheduler.pollTask(getWorkerId());
                if (taskOpt.isEmpty()) {
                    Thread.sleep(1000);
                    continue;
                }
                
                AnalysisTask task = taskOpt.get();
                processTask(task);
                
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.error("Worker error", e);
            }
        }
    }
    
    private void processTask(AnalysisTask task) {
        try {
            // 1. 收集上下文
            AnalysisContext ctx = contextCollector.collect(task);
            
            // 2. 构建 Prompt
            String prompt = buildPrompt(ctx);
            
            // 3. Token 预算检查
            int inputTokens = estimateTokens(prompt);
            if (inputTokens > 6000) {
                prompt = truncatePrompt(prompt, 6000);
            }
            
            // 4. 调用 LLM
            LlmResult result = llmInvoker.invoke(prompt, task.getTaskId());
            
            // 5. 解析结果
            AnalysisResult analysisResult = resultParser.parse(result.getText());
            
            // 6. 保存结果
            task.setStatus("completed");
            task.setResultJson(JSON.toJSONString(analysisResult));
            task.setInputTokens(result.getInputTokens());
            task.setOutputTokens(result.getOutputTokens());
            task.setDurationMs(result.getDurationMs());
            task.setCompletedAt(LocalDateTime.now());
            taskMapper.update(task);
            
            // 7. 缓存
            cacheResult(task);
            
            // 8. 通知前端
            sseManager.sendComplete(task.getTaskId(), analysisResult);
            
        } catch (Exception e) {
            task.setStatus("failed");
            task.setErrorMessage(e.getMessage());
            taskMapper.update(task);
            sseManager.sendError(task.getTaskId(), e.getMessage());
        }
    }
}
```

---

## 4. 上下文收集

### 4.1 上下文组件

```java
@Component
public class ContextCollector {
    
    @Autowired
    private SlowRequestRepository slowRequestRepository;
    
    @Autowired
    private ClickHouseRepository clickHouseRepository;
    
    @Autowired
    private SourceCodeLoader sourceCodeLoader;
    
    public AnalysisContext collect(AnalysisTask task) {
        AnalysisContext ctx = new AnalysisContext();
        ctx.setTask(task);
        
        // 1. 慢请求样本 (最多 10 条，按耗时倒序)
        ctx.setSlowSamples(
            slowRequestRepository.findTop10ByProjectAndInterface(
                task.getProjectId(), task.getInterfacePath()
            )
        );
        
        // 2. 7 天趋势数据
        ctx.setTrendData(
            clickHouseRepository.query7DayTrend(
                task.getProjectId(), task.getInterfacePath()
            )
        );
        
        // 3. 项目配置
        ctx.setProjectConfig(
            projectConfigRepository.findByProjectId(task.getProjectId())
        );
        
        // 4. 源码文件
        String codePath = ctx.getProjectConfig().getCodePath();
        if (StringUtils.isNotBlank(codePath)) {
            ctx.setSourceFiles(sourceCodeLoader.load(codePath, task.getInterfacePath()));
        }
        
        return ctx;
    }
}
```

### 4.2 源码加载器

```java
@Component
public class SourceCodeLoader {
    
    /**
     * 根据接口路径推断源码文件位置
     */
    public List<SourceFile> load(String codePath, String interfacePath) {
        List<SourceFile> files = new ArrayList<>();
        
        // 从接口路径提取 Controller/Handler 类名
        String controllerName = inferControllerName(interfacePath);
        
        // 查找源码文件
        Path controllerFile = findFile(codePath, controllerName + ".java");
        if (controllerFile != null) {
            files.add(new SourceFile(controllerFile));
        }
        
        // 查找 Service 层 (通过 Controller 的 import/引用)
        List<String> serviceNames = extractReferencedClasses(controllerFile);
        for (String serviceName : serviceNames) {
            Path serviceFile = findFile(codePath, serviceName + ".java");
            if (serviceFile != null) {
                files.add(new SourceFile(serviceFile));
            }
        }
        
        return files;
    }
    
    private Path findFile(String codePath, String fileName) {
        try (Stream<Path> paths = Files.walk(Paths.get(codePath))) {
            return paths
                .filter(p -> p.getFileName().toString().equals(fileName))
                .findFirst()
                .orElse(null);
        }
    }
}
```

---

## 5. AST 代码切片

### 5.1 切片策略

```
简单截断 (旧方案)          AST 代码切片 (新方案)
  │                          │
  ▼                          ▼
┌─────────────┐          ┌─────────────────┐
│ 读取文件    │          │ 解析 AST         │
│ 取前 200 行 │          │ 找到入口方法     │
│ 截断        │          │ 提取方法体       │
│             │          │ 递归提取下游调用 │
│ 问题:       │          │ 直到第三方库边界 │
│ 上下文断裂  │          │                 │
│ 无关代码多  │          │ 优点:           │
└─────────────┘          │ 上下文完整      │
                         │ 代码精简        │
                         │ 逻辑连贯        │
                         └─────────────────┘
```

### 5.2 Java AST 切片实现

```java
@Component
public class AstCodeSlicer {
    
    /**
     * 使用 JavaParser 提取调用链相关代码
     */
    public String slice(String sourceCode, String entryMethodName, int maxTokens) {
        CompilationUnit cu = StaticJavaParser.parse(sourceCode);
        
        StringBuilder result = new StringBuilder();
        int estimatedTokens = 0;
        
        // 1. 找到入口方法
        Optional<MethodDeclaration> entryMethod = cu.findAll(MethodDeclaration.class)
            .stream()
            .filter(m -> m.getNameAsString().equals(entryMethodName))
            .findFirst();
        
        if (entryMethod.isEmpty()) {
            // 退化为简单截断
            return simpleTruncate(sourceCode, maxTokens);
        }
        
        // 2. 提取入口方法
        String methodCode = entryMethod.get().toString();
        result.append(methodCode).append("\n\n");
        estimatedTokens += estimateTokens(methodCode);
        
        // 3. 提取方法内调用的其他方法 (递归，限制深度)
        Set<String> visitedMethods = new HashSet<>();
        visitedMethods.add(entryMethodName);
        
        List<MethodCallExpr> calls = entryMethod.get().findAll(MethodCallExpr.class);
        for (MethodCallExpr call : calls) {
            if (estimatedTokens >= maxTokens * 0.8) break;
            
            String methodName = call.getNameAsString();
            if (visitedMethods.contains(methodName)) continue;
            
            // 查找方法定义 (同一文件内)
            Optional<MethodDeclaration> callee = cu.findAll(MethodDeclaration.class)
                .stream()
                .filter(m -> m.getNameAsString().equals(methodName))
                .findFirst();
            
            if (callee.isPresent()) {
                String calleeCode = callee.get().toString();
                result.append(calleeCode).append("\n\n");
                estimatedTokens += estimateTokens(calleeCode);
                visitedMethods.add(methodName);
            }
        }
        
        return result.toString();
    }
    
    /**
     * Token 估算 (粗略: 1 token ≈ 0.75 英文单词)
     */
    private int estimateTokens(String text) {
        return text.split("\\s+").length * 4 / 3;
    }
}
```

---

## 6. Prompt 工程

### 6.1 分层 Prompt 结构

```
┌─────────────────────────────────────────────────────────────┐
│ Layer 1: System Prompt (角色 + 约束 + Few-shot 示例)          │
├─────────────────────────────────────────────────────────────┤
│ Layer 2: Interface Context (性能数据 + 慢请求样本)             │
├─────────────────────────────────────────────────────────────┤
│ Layer 3: Source Code (AST 切片后的代码)                       │
├─────────────────────────────────────────────────────────────┤
│ Layer 4: Output Schema (强制 JSON 格式)                       │
└─────────────────────────────────────────────────────────────┘
```

### 6.2 完整 Prompt 示例

```markdown
# System Prompt

你是一位资深 Java 性能优化专家。请根据提供的性能数据和源代码，分析接口的性能瓶颈并给出优化建议。

## 约束规则
1. 仅分析提供的代码，不推测未提供的部分
2. 每个优化建议必须包含代码对比 (before/after)
3. 输出严格使用指定的 JSON schema
4. 不确定的地方标注 "需进一步确认"
5. 请按照以下步骤分析：
   Step 1: 理解接口的数据特征和性能指标
   Step 2: 逐行分析代码中的潜在瓶颈
   Step 3: 按优先级给出优化建议
   Step 4: 给出预期收益和置信度评估

## 示例 1: N+1 查询优化

### 输入
```java
public List<Order> getOrdersByUser(Long userId) {
    List<Order> orders = orderDao.findByUserId(userId);
    for (Order order : orders) {
        order.setItems(itemDao.findByOrderId(order.getId()));  // N+1 问题
    }
    return orders;
}
```

### 输出
```json
{
  "bottlenecks": [
    {
      "location": "OrderService.java:15",
      "type": "N+1_query",
      "description": "循环中逐条查询订单明细，导致数据库查询次数随订单数线性增长",
      "severity": "critical"
    }
  ],
  "optimizations": [
    {
      "priority": 1,
      "category": "query",
      "description": "使用 JOIN 或 IN 查询批量获取订单明细",
      "before_code": "for (Order order : orders) {\n    order.setItems(itemDao.findByOrderId(order.getId()));\n}",
      "after_code": "List<Long> orderIds = orders.stream().map(Order::getId).collect(Collectors.toList());\nMap<Long, List<Item>> itemMap = itemDao.findByOrderIds(orderIds).stream()\n    .collect(Collectors.groupingBy(Item::getOrderId));\nfor (Order order : orders) {\n    order.setItems(itemMap.getOrDefault(order.getId(), Collections.emptyList()));\n}",
      "expected_impact": "p95 reduced by 70%"
    }
  ],
  "quick_wins": [
    {
      "description": "为 order_id 字段添加索引",
      "effort": "low"
    }
  ],
  "confidence": "high",
  "needs_more_info": []
}
```

---

# Interface Context

<interface_context>
  <path>POST /api/order/create</path>
  <language>Java</language>
  <avg_duration>850ms</avg_duration>
  <p95_duration>2100ms</p95_duration>
  <p99_duration>5200ms</p99_duration>
  <threshold>1000ms</threshold>
  <slow_rate_7d>12.3%</slow_rate_7d>
  <recent_samples>
    <sample trace_id="abc123" duration="5230ms" time="14:30:00">
      params: {"userId": "u_xxx", "items": [{"sku":"...","qty":2}]}
      stack: com.example.OrderService.create(OrderService.java:42) →
             com.example.InventoryService.check(InventoryService.java:88) →
             java.net.SocketInputStream.read(...)
    </sample>
  </recent_samples>
</interface_context>

---

# Source Code

<source_code>
// File: OrderService.java, Lines 30-95
// AST 切片: 入口方法 + 直接下游调用
```java
public Order createOrder(CreateOrderRequest req) {
    // 参数校验
    validate(req);
    
    // 1. 检查库存 (逐条查询 - 潜在 N+1)
    for (ItemRequest item : req.getItems()) {
        Inventory inv = inventoryService.check(item.getSku(), item.getQty());
        if (inv.getAvailable() < item.getQty()) {
            throw new InsufficientInventoryException(item.getSku());
        }
    }
    
    // 2. 创建订单
    Order order = orderDao.insert(req);
    
    // 3. 扣减库存 (逐条更新)
    for (ItemRequest item : req.getItems()) {
        inventoryService.deduct(item.getSku(), item.getQty());
    }
    
    // 4. 同步调用支付接口 (外部 HTTP 调用)
    PaymentResult payment = paymentService.charge(order.getId(), req.getTotalAmount());
    if (!payment.isSuccess()) {
        throw new PaymentFailedException();
    }
    
    // 5. 发送通知
    notificationService.sendOrderCreated(order);
    
    return order;
}

// InventoryService.java
public Inventory check(String sku, int qty) {
    return inventoryDao.findBySku(sku);  // 单条查询
}
```
</source_code>

---

# Output Schema

<output_schema>
```json
{
  "bottlenecks": [
    { "location": "file:line", "type": "N+1_query|slow_io|lock|serialization|external_call", "description": "...", "severity": "critical|high|medium|low" }
  ],
  "optimizations": [
    { "priority": 1, "category": "code|query|cache|async|architecture", "description": "...", "before_code": "...", "after_code": "...", "expected_impact": "p95 reduced by X%" }
  ],
  "quick_wins": [
    { "description": "...", "effort": "low|medium|high" }
  ],
  "confidence": "high|medium|low",
  "needs_more_info": ["..."]
}
```
</output_schema>

请严格按上述 JSON schema 输出，不要添加任何额外说明。
```

---

## 7. LLM 调用与结果处理

### 7.1 LLM 调用器

```java
@Component
public class LlmInvoker {
    
    @Autowired
    private LlmProviderFactory providerFactory;
    
    @Autowired
    private SseEmitterManager sseManager;
    
    public LlmResult invoke(String prompt, String taskId) {
        LlmProvider provider = providerFactory.getDefaultProvider();
        
        LlmRequest request = LlmRequest.builder()
            .prompt(prompt)
            .maxTokens(2000)
            .temperature(0.2)  // 低温度，提高确定性
            .build();
        
        StringBuilder fullResponse = new StringBuilder();
        long startTime = System.currentTimeMillis();
        
        // 流式调用
        provider.stream(request, chunk -> {
            fullResponse.append(chunk.getText());
            
            // SSE 推送给前端
            sseManager.sendChunk(taskId, chunk.getText());
        });
        
        long durationMs = System.currentTimeMillis() - startTime;
        
        return LlmResult.builder()
            .text(fullResponse.toString())
            .inputTokens(estimateTokens(prompt))
            .outputTokens(estimateTokens(fullResponse.toString()))
            .durationMs(durationMs)
            .build();
    }
}
```

### 7.2 结果解析器

```java
@Component
public class ResultParser {
    
    private static final int MAX_RETRIES = 2;
    
    public AnalysisResult parse(String llmOutput) {
        // 1. 提取 JSON 部分
        String json = extractJson(llmOutput);
        
        // 2. 解析 JSON
        AnalysisResult result;
        try {
            result = JSON.parseObject(json, AnalysisResult.class);
        } catch (Exception e) {
            throw new ParseException("JSON 解析失败: " + e.getMessage());
        }
        
        // 3. 验证必填字段
        validateResult(result);
        
        return result;
    }
    
    private String extractJson(String text) {
        // 提取 ```json ... ``` 或纯 JSON
        Pattern pattern = Pattern.compile("```json\\s*(\\{.*?\\})\\s*```", Pattern.DOTALL);
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            return matcher.group(1);
        }
        
        // 尝试直接找 JSON 对象
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return text.substring(start, end + 1);
        }
        
        throw new ParseException("无法从输出中提取 JSON");
    }
    
    private void validateResult(AnalysisResult result) {
        if (result.getBottlenecks() == null || result.getBottlenecks().isEmpty()) {
            throw new ValidationException("bottlenecks 不能为空");
        }
        
        for (Bottleneck b : result.getBottlenecks()) {
            if (StringUtils.isBlank(b.getLocation())) {
                throw new ValidationException("bottleneck.location 不能为空");
            }
            if (!Arrays.asList("critical", "high", "medium", "low").contains(b.getSeverity())) {
                throw new ValidationException("无效的 severity: " + b.getSeverity());
            }
        }
    }
}
```

---

## 8. 成本与安全控制

### 8.1 限流配置

```java
@Component
public class AnalysisRateLimiter {
    
    @Autowired
    private StringRedisTemplate redisTemplate;
    
    public void checkLimit(String projectId, String userId) {
        // 项目级限制: 每小时 10 次
        String projectKey = "perf:analysis:limit:project:" + projectId;
        Long projectCount = redisTemplate.opsForValue().increment(projectKey);
        if (projectCount == 1) {
            redisTemplate.expire(projectKey, 1, TimeUnit.HOURS);
        }
        if (projectCount != null && projectCount > 10) {
            throw new RateLimitException("项目每小时分析次数超限");
        }
        
        // 用户级限制: 每小时 20 次
        String userKey = "perf:analysis:limit:user:" + userId;
        Long userCount = redisTemplate.opsForValue().increment(userKey);
        if (userCount == 1) {
            redisTemplate.expire(userKey, 1, TimeUnit.HOURS);
        }
        if (userCount != null && userCount > 20) {
            throw new RateLimitException("用户每小时分析次数超限");
        }
    }
}
```

### 8.2 代码隐私保护

```java
@Component
public class CodePrivacyFilter {
    
    // Secret 检测规则 (gitleaks + 自定义)
    private static final List<Pattern> SECRET_PATTERNS = Arrays.asList(
        Pattern.compile("(?i)(api[_-]?key|apikey)\\s*[=:]\\s*['\"]?([\\w-]{16,})['\"]?"),
        Pattern.compile("(?i)(password|passwd|pwd)\\s*[=:]\\s*['\"]?([^'\"\\s]{8,})['\"]?"),
        Pattern.compile("(?i)(secret|token)\\s*[=:]\\s*['\"]?([\\w-]{16,})['\"]?"),
        Pattern.compile("-----BEGIN (RSA |EC |DSA |OPENSSH )?PRIVATE KEY-----")
    );
    
    public String filter(String sourceCode) {
        String result = sourceCode;
        for (Pattern pattern : SECRET_PATTERNS) {
            result = pattern.matcher(result).replaceAll("[REDACTED]");
        }
        return result;
    }
}
```

---

## 9. 反馈与持续优化

### 9.1 反馈收集

```java
@Service
public class FeedbackService {
    
    @Autowired
    private AnalysisTaskMapper taskMapper;
    
    public void submitFeedback(String taskId, boolean helpful, String comment) {
        AnalysisTask task = taskMapper.selectByTaskId(taskId);
        if (task == null) {
            throw new NotFoundException("任务不存在");
        }
        
        task.setHelpful(helpful ? 1 : 0);
        task.setFeedback(comment);
        taskMapper.update(task);
        
        // 记录到反馈数据集 (用于后续微调)
        feedbackDatasetRepository.save(FeedbackRecord.builder()
            .taskId(taskId)
            .interfacePath(task.getInterfacePath())
            .codeHash(task.getCodeHash())
            .prompt(task.getPromptSnapshot())  // 需保存 Prompt 快照
            .result(task.getResultJson())
            .helpful(helpful)
            .comment(comment)
            .build()
        );
    }
}
```

### 9.2 反馈数据统计

```sql
-- 分析 helpful 率按接口维度
SELECT 
    interface_path,
    COUNT(*) as total,
    SUM(CASE WHEN helpful = 1 THEN 1 ELSE 0 END) as helpful_count,
    SUM(CASE WHEN helpful = 1 THEN 1 ELSE 0 END) / COUNT(*) as helpful_rate
FROM analysis_task
WHERE status = 'completed'
  AND helpful IS NOT NULL
GROUP BY interface_path
ORDER BY helpful_rate ASC;
```

---

## 10. 配置说明

```yaml
llm:
  # 提供商配置
  providers:
    - name: claude
      api_key: ${CLAUDE_API_KEY}
      model: claude-sonnet-4-6
      max_tokens: 2000
      timeout: 60s
      default: true
      # 隐私设置
      privacy:
        do_not_train: true
        retention: false
    
    - name: openai
      api_key: ${OPENAI_API_KEY}
      model: gpt-4o
      max_tokens: 2000
      timeout: 60s
    
    - name: local
      endpoint: http://ollama.internal:11434
      model: qwen3:32b
      max_tokens: 2000
      timeout: 120s
  
  # 缓存
  cache:
    enabled: true
    ttl_hours: 168  # 7 天 (代码变更直接失效)
  
  # 限流
  rate_limit:
    per_project_per_hour: 10
    per_user_per_hour: 20
    global_concurrent: 3
  
  # Token 预算
  token_budget:
    input_max: 6000
    output_max: 2000
    truncate_strategy: "remove_oldest_samples"  # 移除最旧的样本
  
  # Prompt
  prompt:
    few_shot_examples_path: "classpath:/prompts/examples.json"
    enable_cot: true
    system_prompt_template: "classpath:/prompts/system.md"
  
  # 代码切片
  code_slice:
    enabled: true
    max_tokens: 3000
    max_depth: 3  # 递归提取下游调用的最大深度
    include_comments: false
  
  # 结果解析
  result_parser:
    max_retries: 2
    retry_temperature: 0.1  # 重试时更低温度
```

---

## 11. 实现要点

### 11.1 关键技术决策

| 决策点 | 选择 | 理由 |
|--------|------|------|
| 队列实现 | Redis Sorted Set | 支持优先级、持久化、分布式 |
| 流式输出 | SSE (Server-Sent Events) | 比 WebSocket 简单，单向推送足够 |
| AST 解析 | JavaParser | Java 生态成熟，支持 Java 8-17 |
| Token 估算 | 粗略估算 (words × 4/3) | 无需精确，留出余量 |
| 缓存失效 | code_hash 变更时 | 代码变更必导致分析结果变化 |
| 重试策略 | 2 次重试，降低 temperature | 减少随机性，提高成功率 |

### 11.2 常见问题

| 问题 | 现象 | 处理方案 |
|------|------|---------|
| JSON 解析失败 | LLM 输出格式不对 | 1. 增加示例 2. 降低 temperature 3. 重试 |
| Token 超限 | 输入 > 6000 tokens | 1. 减少样本数 2. 精简代码 3. 截断堆栈 |
| LLM API 超时 | 60s 未返回 | 1. 超时降级到本地模型 2. 返回排队中 |
| 缓存不命中 | 相同接口反复分析 | 1. 检查 code_hash 计算 2. 增加缓存 TTL |
| 结果不准确 | 优化建议无效 | 1. 收集反馈 2. 调整 Prompt 3. 增加代码上下文 |

---

## 12. 验收标准

### 12.1 功能验收

| 编号 | 测试项 | 验收标准 |
|------|--------|---------|
| LLM-001 | 任务创建 | 成功创建任务并返回 task_id |
| LLM-002 | 队列调度 | 3 并发 Worker，任务不丢失 |
| LLM-003 | 上下文收集 | 正确收集样本、趋势、源码 |
| LLM-004 | AST 切片 | 提取入口方法 + 下游调用，准确率 > 90% |
| LLM-005 | Prompt 构建 | 包含 Few-shot + CoT + 完整上下文 |
| LLM-006 | 流式输出 | SSE 实时推送给前端 |
| LLM-007 | JSON 解析 | 解析成功率 > 95% |
| LLM-008 | 结果缓存 | 代码未变更时命中缓存 |
| LLM-009 | 限流 | 超限返回 429 |
| LLM-010 | 反馈收集 | 用户可提交 helpful/unhelpful |
| LLM-011 | 本地模型 | 外部模型不可用时降级到本地模型 |

### 12.2 性能验收

| 编号 | 测试项 | 验收标准 |
|------|--------|---------|
| PERF-M01 | 分析延迟 | p95 < 60s |
| PERF-M02 | 并发处理 | 3 Worker 同时运行不阻塞 |
| PERF-M03 | 缓存命中 | > 60% |
| PERF-M04 | 成本 | 单次分析 < $0.05 |
| PERF-M05 | Token 使用 | 平均 input < 4000, output < 1500 |

---

## 13. 附录

### 13.1 与总方案对照表

| 本文档章节 | 总方案章节 | 说明 |
|-----------|-----------|------|
| 3.1 任务调度 | 3.6.1 | 细化 Redis 队列 + Worker 实现 |
| 4.0 上下文收集 | 3.6.1 | 新增源码加载器 |
| 5.0 AST 切片 | — | 新增 (替代简单截断) |
| 6.0 Prompt | 3.6.3 | 补充完整 Few-shot + CoT 示例 |
| 7.0 LLM 调用 | 3.6.1 | 补充流式调用 + 结果解析 |
| 8.0 安全控制 | 3.6.2 | 细化 Secret 检测规则 |
| 9.0 反馈 | — | 新增反馈闭环 |
| 10.0 配置 | 附录 A | 补充 AST / Prompt / Parser 配置 |

### 13.2 相关文档

- [03 — 数据存储层细化方案](03-data-storage-layer.md)
- [04 — API 服务与看板细化方案](04-api-and-dashboard.md)
- [07 — 安全与权限体系细化方案](07-security-and-compliance.md)
