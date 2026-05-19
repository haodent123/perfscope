# AI 项目分析流水线 — 详细解析文档

> 项目: `idserver-analysis` (Qoder Web 服务)
> 版本: 2.0
> 目标: 对 Java 项目（JEECG 3.7.x / Spring MVC + Hibernate）进行三阶段代码分析

---

## 一、总体架构

```
┌─────────────┐     ┌─────────────────┐     ┌─────────────────┐
│  Phase 1    │────▶│    Phase 2      │────▶│    Phase 3      │
│  元数据提取  │     │  规则引擎+AI分析 │     │  报告生成        │
└─────────────┘     └─────────────────┘     └─────────────────┘
  · 扫描 Java 文件     · 框架SQL分析           · 聚合结果
  · 正则解析源码        · 规则引擎(5维度)       · HTML 报告
  · 构建类/包索引       · AI 智能体增强         · Markdown 摘要
  · 模块分组           · 表SQL分析             · 增强报告(AI)
                       · SQL推导分析           · LLM 输入文件
```

### 三种执行模式

| 模式 | 入口 | 用途 |
|------|------|------|
| CLI 直跑 | `src/core/orchestrator.ts` → `main()` | 开发调试、手动分析 |
| Bull 队列 | `src/jobs/analysis.ts` → `runAnalysisJob()` | 异步任务、Web 触发 |
| HTTP API | `src/server/routes/analysis.ts` | Web UI 触发 |

### 输出目录结构

```
<项目>/docs/code-analysis/
├── metadata/
│   ├── project-index.json    # Phase 1 产出：全量类索引
│   └── module-index.json     # Phase 1 产出：模块分组索引
├── analysis/
│   ├── rules/
│   │   ├── group-<name>.json          # 每个模块组的分析结果
│   │   ├── framework-sql-report.md    # 框架SQL报告
│   │   ├── framework-sql-derived-report.md
│   │   └── table-analysis-results.json
│   ├── llm-input/             # 为外部 LLM 准备的输入文件
│   └── aggregated-result.json # Phase 3 聚合结果
└── report/
    ├── analysis-report.html   # 完整 HTML 报告（含交互图表）
    ├── analysis-summary.md    # Markdown 摘要
    └── enhanced-report.md     # AI 智能体增强报告
```

---

## 二、Phase 1：元数据提取

**文件**: `src/core/phases/phase1-metadata.ts`
**导出**: `executePhase1(config, progress) → Phase1Result`

### 执行流程

```
scanJavaFiles() → parseJavaFileEnhanced() × N → buildPackageInfos()
                                                    ↓
    moduleIndex ← groupModules() ← buildModuleInfos() + calculateStatistics()
                                                    ↓
                                          projectIndex (JSON)
```

### 1.1 文件扫描 (`src/core/utils/java-parser.ts`)

- `scanJavaFiles(sourcePath, excludePatterns)` — 递归遍历，返回所有 `.java` 文件路径
- 排除: `node_modules`, `.git`, `target`, `build`, `.idea`, `test*`, `__tests__`

### 1.2 源码解析 (`parseJavaFileEnhanced`)

**基于正则的解析器**（非 AST/ANTLR），核心能力：

| 提取项 | 方法 | 说明 |
|--------|------|------|
| 类声明 | 正则匹配 `public class/interface/enum Name` | 含父类、接口 |
| 包名 | `package com.xxx.yyy` | |
| 导入 | `import xxx.yyy.Zzz` | 用于依赖分析 |
| 方法 | 正则 + 大括号平衡器 | 含返回类型、参数、修饰符、注解、行数、起始行 |
| 字段 | 正则匹配 `private Type name` | 修饰符、注解 |
| 注解 | 详细解析单值和键值参数 | `@Table("x")` / `@Cache(key="x")` |
| SQL | 提取注解 SQL、字符串 SQL | MiniDao @Sql、HQL、JDBC |
| 复杂度 | 基于分支/循环关键字估算 | `if/for/while/switch/case/catch/&&/||/?:` |

**大文件处理**: >200KB 的文件走 `parseLargeFileBasic` 降级路径，只提取类名、包、层分类。

**层分类 (`inferLayerType`)**: 按包名+类名后缀推断 → `controller`, `service`, `service-impl`, `dao`, `entity`, `page`, `vo`, `dto`, `util`, `config`, `filter`, `interceptor`, `other`

### 1.3 模块分组 (`src/core/utils/module-grouper.ts`)

两步走：

1. **`buildModuleInfos(classes)`** — 按 `moduleName`（从包名提取）聚合类，统计每模块的层次分布、跨模块依赖
2. **`groupModules(moduleInfos)`** — 按预定义的 24 个业务域前缀规则分组，未匹配的按首字母归入 `misc-*`

业务域示例: `order-core`(子单), `order-main`(主订单), `customs`(报关), `finance`(费用), `system`(系统配置), `workflow`(流程), `risk`(风控) 等。

### 1.4 产出类型

**`ProjectIndex`**:
- `meta`: 项目名、扫描时间、源路径、文件数/解析数/错误
- `classes: ClassMetadata[]` — 每个类含方法、字段、注解、SQL、依赖
- `packages: PackageInfo[]` — 包名、类数、子包
- `statistics: ProjectStatistics` — 类/方法/字段/行数总计，层次/类型分布，平均复杂度

**`ModuleIndex`**:
- `modules: ModuleInfo[]` — 每个模块的层次覆盖、类列表、跨模块依赖
- `groups: ModuleGroup[]` — 按业务域分组的模块集合

---

## 三、Phase 2：规则引擎 + AI 智能体分析

**文件**: `src/core/phases/phase2-analysis.ts`
**导出**: `executePhase2(projectIndex, moduleIndex, config, progress) → Phase2Result`

### 3.1 框架 SQL 分析

**独立于模块组，面向全量类**：

#### 3.1.1 静态 SQL 提取 (`src/core/rules/framework-sql-analyzer.ts`)

对每个类调用 `analyzeFrameworkSQL(cls)`，识别三种框架模式：

| 模式 | 检测目标 | 示例 |
|------|---------|------|
| MiniDao | `@Sql("SELECT ...")` 注解 | `@Sql("SELECT * FROM ld_order WHERE id=:id")` |
| CriteriaQuery | JEECG CriteriaQuery API 链 | `criteria.eq("status", 1).like("name", kw)` |
| HQL | Hibernate HQL 字符串 | `from LdOrder where status = :status` |

产出 `FrameworkSQLInfo[]`，含类型、SQL 文本、表名、参数化状态。

#### 3.1.2 动态 SQL 推导 (`src/core/rules/framework-sql-deriver.ts`)

两阶段推导：

1. **`FrameworkScanner`** — 扫描框架源码 (`org/jeecgframework/core/common/hibernate/`)，解析公共方法体，构建方法→SQL 映射表
2. **`FrameworkSQLDeriver`** — 扫描项目代码中调用框架方法的位置，用映射表推导实际执行的 SQL，检测性能问题（如全表扫描、无 LIMIT）

#### 3.1.3 表 SQL 分析 (`src/core/rules/table-sql-analyzer.ts`)

按配置文件 (`doc-config.json`) 中指定的关键表，分析 SQL 引用与表结构的关系：
- 检测缺失索引
- 类型不匹配
- 表扫描风险

### 3.2 规则引擎（5 维度）

**统一入口**: `RuleOptimizerAgent` (`src/agents/rule-optimizer-agent.ts`)

这是核心规则编排器，封装了全部 5 个规则引擎，通过 `IAgent` 接口统一调用。内部按维度的私有方法：

```
analyze(context)
  ├── analyzeArchitecture(classes, groupName)   → RuleEngineResult
  ├── analyzeQuality(classes, groupName)        → RuleEngineResult
  ├── analyzeSecurity(classes, groupName)       → RuleEngineResult
  ├── analyzePerformance(classes, groupName)    → RuleEngineResult
  └── analyzeSQL(classes, groupName)            → RuleEngineResult
```

#### 3.2.1 架构规则

| 规则 ID | 严重度 | 检测内容 |
|---------|--------|---------|
| `ARCH-LAYER-VIOLATION` | medium | 层间依赖违规（如 controller → dao） |
| `ARCH-CTRL-DAO` | high | Controller 直接 import DAO 层 |
| `ARCH-MISS-SERVICE` | medium | 有 Controller 无对应 Service |
| `ARCH-CIRCULAR` | medium | 模块间双向依赖（循环依赖） |

**允许的依赖关系**:
- `controller` → service, service-impl, entity, page, vo, dto, util, config
- `service` → service, dao, entity, vo, dto, util, config
- `dao` → entity, util, config
- `entity` → entity, util

#### 3.2.2 质量规则

| 规则 ID | 阈值 | 严重度 |
|---------|------|--------|
| `QUAL-GOD-CLASS-HIGH` | 方法数 > 50 | high |
| `QUAL-GOD-CLASS-MED` | 方法数 > 30 | medium |
| `QUAL-LARGE-FILE` | 行数 > 2000 | high |
| `QUAL-LONG-METHOD` | 方法行数 > 100 | high |
| `QUAL-HIGH-COMPLEXITY` | 圈复杂度 > 20 | high |
| `QUAL-TOO-MANY-PARAMS` | 参数 > 7 | medium |

#### 3.2.3 安全规则

| 规则 ID | 严重度 | 检测模式 |
|---------|--------|---------|
| `SEC-SQL-INJECTION` | critical | 字符串拼接 + SQL 关键字（排除 final 常量和日志行） |
| `SEC-HARDCODED-CRED` | critical | `password/apiKey/secret/token = "..."` 硬编码 |
| `SEC-WEAK-CRYPTO` | high | MD5 / SHA-1 / DES（`MessageDigest.getInstance("MD5")`) |

**层过滤**: entity/page/vo/dto 层跳过凭证检查；test 目录整体跳过安全扫描。

#### 3.2.4 性能规则

| 规则 ID | 严重度 | 检测内容 |
|---------|--------|---------|
| `PERF-NESTED-LOOP` | high | ≥3 层嵌套循环 |
| `PERF-STRING-CONCAT` | medium | 循环内 `+=` 字符串拼接（未使用 StringBuilder） |
| `PERF-RESOURCE-LEAK` | high | `new FileInputStream/Connection` 无 try-with-resources |

**上下文跟踪**: 逐行扫描时维护 `inLoop` / `loopDepth` / `currentMethod` 状态。

#### 3.2.5 SQL 规则

| 规则 ID | 严重度 | 检测内容 |
|---------|--------|---------|
| `SQL-N-PLUS-1` | high | `for(...) { dao/ mapper.method() }` 模式 |

同时统计 SELECT/INSERT/UPDATE/DELETE 出现次数作为指标。

### 3.3 AI 智能体增强

Phase 2 中为每个模块组创建 `AnalysisContext`，通过 `sharedData` 传递已解析的类列表。当前通过 `RuleOptimizerAgent` 统一执行全部规则引擎。架构上预留了更多智能体插槽（`DependencyAnalyzerAgent`, `CodeSmellDetectorAgent`, `ArchitectureValidatorAgent` 已导入但未在循环中独立调用，其能力已整合到 RuleOptimizerAgent 的 5 个私有方法中）。

### 3.4 评分计算 (`calculateScores`)

```
每个引擎起始分 = 100
每个发现扣分 = severity_weight × confidence
  critical → -5
  high     → -3
  medium   → -1
  low/info → -0.5

综合分 = 架构×0.15 + 质量×0.2 + 安全×0.3 + 性能×0.2 + SQL×0.15
```

安全权重最高 (0.3)，架构最低 (0.15)。

### 3.5 规则权重系统

`RuleOptimizerAgent` 维护持久化的规则权重配置 (`data/rule-weights.json`)：

- **`getAdjustedConfidence(ruleId, baseConfidence)`** — 用权重系数调整置信度
- **`setRuleWeight(ruleId, weight)`** — 动态调整规则权重
- **`setRuleEnabled(ruleId, enabled)`** — 启用/禁用规则
- **`generateOptimizations()`** — 分析高频命中规则和低置信度规则，给出优化建议
- **`updateStats(findings)`** — 累计每条规则的命中次数和平均置信度

---

## 四、Phase 3：报告生成

**文件**: `src/core/phases/phase3-report.ts`
**导出**: `executePhase3(projectIndex, groupAnalyses, config, progress) → void`

### 4.1 聚合 (`aggregateResults`)

```
所有模块组的 5 个引擎发现 → allFindings[]
    ↓ 按严重度+置信度排序
topIssues (前30)  +  crossModuleIssues (循环依赖等)
    ↓ 加权平均
globalScores (按类数加权)
```

### 4.2 报告产出

| 文件 | 生成器 | 说明 |
|------|--------|------|
| `analysis-report.html` | `src/core/templates/report-template.ts` | 完整单页 HTML，含 6 个交互式分区：仪表盘（分数卡片、严重度分布图）、架构（层次分布、违规依赖）、巨型类、质量（方法长度/复杂度分布）、安全（漏洞分类）、性能（问题分类）、SQL（发现列表）、模块（按组详细分解） |
| `analysis-summary.md` | `src/modules/analysis/application/report-renderer.ts` | Markdown 摘要，含项目统计表、全局分数表、按严重度列出发现、按类别列出规则引擎结果 |
| `enhanced-report.md` | `ReportCustomizerAgent` (AI 智能体) | 通过 AI 智能体对聚合数据做二次加工生成的增强报告 |
| `aggregated-result.json` | 直接 JSON 序列化 | 完整结构化数据，供下游消费 |
| `llm-input/` 目录 | `src/core/utils/llm-bridge.ts` | 为外部 LLM 准备的输入文件 |

### 4.3 HTML 报告特性

- 响应式 CSS（侧边栏导航、卡片、表格、徽章）
- JavaScript 交互（侧边栏切换、选项卡切换、表格排序、tooltips）
- 6 大分区：仪表盘、架构、巨型类、质量、安全、性能、SQL、模块

### 4.4 定向报告

另有 `src/core/templates/targeted-report-template.ts` → `generateTargetedHTMLReport()` 用于针对特定目标类/包的聚焦分析报告。

---

## 五、Agent 体系

### 5.1 核心接口

```typescript
interface IAgent {
  name: string;
  analyze(context: AnalysisContext): Promise<AgentResult>;
}

interface AnalysisContext {
  projectPath: string;
  sourcePath: string;
  options: AnalysisOptions;
  sharedData: Map<string, any>;  // 跨 Agent 共享数据
}

interface AgentResult {
  agentName: string;
  success: boolean;
  data: any;
  errors: string[];
  warnings: string[];
  executionTime: number;
}
```

### 5.2 Agent 分类

#### A. 流水线内置 Agent（Phase 2/3 直接调用）

| Agent | 文件 | 职责 |
|-------|------|------|
| **RuleOptimizerAgent** | `src/agents/rule-optimizer-agent.ts` | Phase 2 核心：封装全部 5 个规则引擎，权重管理，评分计算，优化建议 |
| **ReportCustomizerAgent** | `src/agents/report-customizer-agent.ts` | Phase 3 增强报告：基于规则发现和聚合数据生成增强 Markdown |
| **DependencyAnalyzerAgent** | `src/agents/dependency-analyzer-agent.ts` | 解析 pom.xml/build.gradle，依赖版本分析，已知漏洞匹配 |
| **CodeSmellDetectorAgent** | `src/agents/code-smell-detector-agent.ts` | 14 种代码异味检测（重复代码、长方法、大类、魔法数字、死代码等） |
| **ArchitectureValidatorAgent** | `src/agents/architecture-validator-agent.ts` | 命名层验证 + 跨模块耦合检测 |

#### B. 独立分析 Agent

| Agent | 职责 |
|-------|------|
| **MethodAnalyzerAgent** | 方法级分析，按命名约定分类（CRUD / business / callback / utility / lifecycle） |
| **SecurityScannerAgent** | 独立安全扫描：SQL 注入、硬编码凭证、敏感数据暴露、路径遍历、反序列化、SSRF、开放重定向 |
| **PerformanceAnalyzerAgent** | 独立性能热点检测：CPU、内存、I/O、并发 |
| **SQLAnalyzerAgent** | 独立 SQL 分析：内联 SQL、注解 SQL、XML 映射，N+1、表扫描、缺失索引 |
| **TestCoverageAgent** | 测试覆盖率分析 |
| **DocAnalyzerAgent** | 文档目录分析（`.md` / `.txt`），提取关键点 |
| **GodClassAnalyzerAgent** | 上帝类检测与拆分建议 |
| **CallChainAnalyzerAgent** | 调用链分析 |

#### C. 重构操作 Agent

| Agent | 职责 |
|-------|------|
| **ControllerSplitGeneratorAgent** | 生成 Controller 拆分代码 |
| **CrossReferenceAuditAgent** | 交叉引用审计 |
| **CrossReferenceFixAgent** | 交叉引用修复 |
| **MethodMigrationAgent** | 方法迁移 |
| **SplitValidatorAgent** | 拆分验证 |
| **CompileFixAgent** | 编译错误自动修复（含子模块: error-parser, fix-strategies, fix-applier, source-index） |
| **UnitTestGeneratorAgent** | 单元测试生成 |

#### D. 开发助手子系统 (`src/agents/dev-assistant/`)

| Agent | 职责 |
|-------|------|
| **CodeGeneratorAgent** | 基于需求的代码生成 |
| **DataAccessAgent** | 数据访问模式分析 |
| **FormAssistantAgent** | EasyUI 表单配置生成 |
| **PermissionAssistantAgent** | JEECG 权限配置助手 |

#### E. 元 Agent

| Agent | 职责 |
|-------|------|
| **AgentGenerator** | 元 Agent，用于生成新 Agent |
| **SmartDevWorkflow** | 开发工作流编排器 |

---

## 六、LLM / AI Provider 集成

### 6.1 架构层次

```
src/modules/ai-gateway/          ← 应用层
  application/
    ai-provider-service.ts       ← 提供者管理 API（chat, switchProvider, health check）

src/services/ai-provider/        ← 抽象层
  types.ts                       ← IAIProvider 接口定义
  index.ts                       ← AIProviderFactory, callAI()
  providers/
    minimax.ts                   ← MiniMax 实现
    qoder.ts                     ← Qoder CLI 实现

src/modules/ai-gateway/
  infrastructure/
    openclaw-client.ts           ← OpenClaw REST 客户端（OpenAI 兼容格式）
```

### 6.2 关键说明

**核心分析流水线（Phase 1-3）中不直接调用外部 LLM API**。所有规则引擎和 Agent 的检测逻辑都是本地 TypeScript 代码。LLM 集成用于：

- **增强报告**: `ReportCustomizerAgent` 可通过 LLM 生成自然语言报告
- **开发助手**: 代码生成、表单助手、权限助手等功能
- **Web UI**: 通过 `/api/ai-provider` 端点交互式对话
- **外部消费**: Phase 3 输出 LLM 输入文件（`llm-input/`），供外部 LLM 工具使用

---

## 七、类型系统概览

### 核心领域类型 (全部定义在 `src/core/types/index.ts`)

**元数据层**:
- `ClassMetadata` — 类完整元数据（id, name, package, layer, moduleName, methods, fields, annotations, sqlStatements, dependencies, 复杂度指标）
- `MethodMetadata` — 方法元数据（含 startLine, complexity, annotations, parameters）
- `FieldMetadata` / `AnnotationInfo` / `SQLMetadata`

**索引层**:
- `ProjectIndex` — Phase 1 产出（meta + classes + packages + statistics）
- `ModuleIndex` / `ModuleInfo` / `ModuleGroup`

**分析结果层**:
- `RuleFinding` — 单条发现（ruleId, category, severity, description, filePath, lineNumber, confidence, suggestion, codeSnippet, fixedCodeSnippet）
- `RuleEngineResult` — 单个引擎结果（findings + metrics + executionTime）
- `ModuleGroupAnalysis` — 模块组 5 维度结果 + 评分
- `AggregatedAnalysis` — 全局聚合（globalScores, allFindings, topIssues, crossModuleIssues）

**Agent 层**:
- `IAgent` / `AnalysisContext` / `AgentResult` / `AnalysisOptions`

**专项分析类型**:
- `SecurityVulnerability` / `SecurityScanResult` — 安全
- `SQLStatement` / `SQLAnalysisResult` / `NPlusOneIssue` — SQL
- `PerformanceHotspot` / `PerformanceAnalysisResult` — 性能
- `TestCoverageResult` / `CoverageMetrics` — 测试
- `GodClassAnalysis` / `BusinessDomain` / `ClassifiedMethod` — God Class 拆分

---

## 八、数据流全景

```
                          ┌──────────────────────────┐
                          │     Java 源码目录          │
                          │  src/main/java/**/*.java  │
                          └──────────┬───────────────┘
                                     │
                          ┌──────────▼───────────────┐
                          │   Phase 1: 元数据提取      │
                          │                           │
                          │  scanJavaFiles()          │
                          │    → 2000+ .java 文件     │
                          │  parseJavaFileEnhanced()  │
                          │    → ClassMetadata[]      │
                          │  buildModuleInfos()       │
                          │    → ModuleInfo[]         │
                          │  groupModules()           │
                          │    → ~25 ModuleGroup[]    │
                          └──────────┬───────────────┘
                                     │ ProjectIndex + ModuleIndex
                          ┌──────────▼───────────────┐
                          │   Phase 2: 规则+AI分析     │
                          │                           │
                          │  全量:                     │
                          │  ├── analyzeFrameworkSQL  │
                          │  ├── FrameworkSQLDeriver  │
                          │  └── analyzeTableSQL      │
                          │                           │
                          │  按模块组(×25):            │
                          │  └── RuleOptimizerAgent   │
                          │      ├── Architecture     │
                          │      ├── Quality          │
                          │      ├── Security         │
                          │      ├── Performance      │
                          │      └── SQL              │
                          └──────────┬───────────────┘
                                     │ ModuleGroupAnalysis[]
                          ┌──────────▼───────────────┐
                          │   Phase 3: 报告生成        │
                          │                           │
                          │  aggregateResults()       │
                          │  renderHTMLReport()       │
                          │  renderMarkdownReport()   │
                          │  ReportCustomizerAgent    │
                          │  writeLLMInputs()         │
                          └──────────┬───────────────┘
                                     │
                          ┌──────────▼───────────────┐
                          │   输出文件                  │
                          │   · analysis-report.html  │
                          │   · analysis-summary.md   │
                          │   · enhanced-report.md    │
                          │   · aggregated-result.json│
                          │   · llm-input/*           │
                          └──────────────────────────┘
```

---

## 九、关键设计决策与架构特点

1. **正则解析而非 AST**: Java 解析基于正则匹配，非 ANTLR/JavaParser AST。优点是零依赖、速度快；缺点是准确度受限于正则，大文件(>200KB)降级处理。

2. **规则引擎内置而非 LLM 调用**: 核心检测逻辑（架构违规、安全漏洞、性能问题）完全是确定性的 TypeScript 代码，不依赖外部 LLM API。这保证了结果的可复现性和零 API 成本。

3. **模块分组策略**: 将 200+ 业务模块按预定义的 24 个业务域前缀聚合成分析组，每组独立评分。避免大项目全量分析的噪音，使结果按业务域可比较。

4. **可配置权重系统**: 规则权重持久化到 `data/rule-weights.json`，支持动态调整规则的置信度和启用/禁用，无需改代码。

5. **统一 Agent 接口**: 所有分析组件实现 `IAgent` 接口，通过 `sharedData` Map 传递上下文，支持灵活的 Agent 组合和替换。

6. **评分公式安全优先**: 综合评分中安全占 30% 权重、质量/性能各 20%、架构/SQL 各 15%，体现代码安全优先的价值取向。

7. **三层报告输出**: HTML（交互式可视化）+ Markdown（文本摘要）+ 增强报告（AI 二次加工），覆盖不同消费场景。

8. **框架感知**: 专门针对 JEECG 框架的 MiniDao `@Sql`、CriteriaQuery API、HQL 做深度解析，非通用 Java 分析工具。
