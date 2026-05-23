# Agent JDK 8 兼容化改造 — 工作进度

## 背景

用户需要将 `perf-agent` 的 jar 包放到一个 **JDK 8 + Tomcat 9.0.115 + JEECG 3.7.2 (Spring MVC 4.0.9)** 的老项目中使用。启动时报类文件版本不支持（version 61.0 / Java 17）。

## 已完成改造

### 1. JDK 8 编译兼容性

| 模块 | 改动 |
|------|------|
| `perf-common/pom.xml` | 覆盖 `maven-compiler-plugin` source/target 为 1.8 |
| `perf-agent/pom.xml` | 同上，同时保留 shade plugin 配置 |

**验证结果**：`javap -verbose` 确认 class 文件版本为 **52.0 (Java 1.8)**。

### 2. 代码层面 JDK 8 不兼容点修复（3 处）

| 文件 | 原语法（JDK 版本） | 修复后 |
|------|-------------------|--------|
| `AgentConfig.java` | Switch 箭头表达式（JDK 14+） | 传统 `case xxx: ... break;` |
| `SelfProtectionMonitor.java` | `instanceof` 模式匹配（JDK 16+） | 传统强转 `((Type) obj)` |
| `ConfigUpdater.java` | `String.isBlank()`（JDK 11+） | `trim().isEmpty()` |

### 3. 依赖兼容性确认

| 依赖 | Class 版本 | 结论 |
|------|-----------|------|
| kafka-clients 3.6.1 | 52.0 (Java 8) | ✅ 兼容 |
| byte-buddy 1.14.14 | 49.0 (Java 5) | ✅ 兼容 |
| jackson 2.15.4 | 52.0 (Java 8) | ✅ 兼容 |

### 4. 日志输出修复

- `perf-agent/pom.xml` 中 `slf4j-simple` 的 `scope` 从 `provided` 改为默认（compile），打包进 shaded jar。
- 解决 "No SLF4J providers were found" 警告。

### 5. Server 端 Project 自动注册

- `PerformanceEventConsumer.ensureInterfaceConfig()` 中新增 `ensureProject()` 方法。
- 收到 agent 上报数据时，若 `project_config` 表不存在该 `project_id`，自动插入一条记录。
- 解决后台配置管理页面看不到新项目的问题。

### 6. Agent 配置解析 Bug 修复

**问题**：`AgentConfig.fromArgs()` 漏了解析 `maxMemoryMb` 和 `maxCpuPercent`。

**影响**：用户启动参数写了 `maxMemoryMb=4096` 但根本没生效，一直使用默认值。

**修复**：在 `AgentConfig.fromArgs()` 的 switch 中补了这两个 case。

### 7. 自保护内存阈值调整

| 阶段 | 默认值 | 说明 |
|------|--------|------|
| 原始 | 128MB | 老项目 Tomcat 堆内存很容易超过，导致频繁降级 |
| 第一次调整 | 512MB | 仍可能超过 |
| 第二次调整 | 2048MB | 用户 IDEA 内存占用 6-7G，Tomcat 进程堆内存也超过了 2048MB |
| **最终** | **0（不监控）** | 避免误降级；用户可通过启动参数 `maxMemoryMb=xxx` 自行开启 |

### 8. ByteBuddy 拦截策略调整（多次迭代）

| 迭代 | 匹配策略 | 结果 |
|------|---------|------|
| 1 | `namedOneOf("javax.servlet.Filter", "DispatcherServlet")` | 只匹配精确类名，不匹配子类/实现类 |
| 2 | `hasSuperType(named("Filter"))` / `hasSuperType(named("DispatcherServlet"))` | 类加载时解析继承链可能失败 |
| 3 | `nameMatches(".*[Ff]ilter.*")` + `namedOneOf("DispatcherServlet")` | 类名匹配成功，但加载时拦截没收到通知 |
| 4 | 延迟 retransform 机制 | 能扫描到已加载的 `DispatcherServlet` 并调用 `retransformClasses` |
| 5 | `method(named("doDispatch"))` | retransform 后 `TRANSFORMED` 未打印，Advice 未生效 |
| 6 | `method(any())` + 完整 listener 追踪 | **待验证** |

### 9. 延迟 Retransform 机制

**原因**：IDEA + Tomcat 9 的 `ParallelWebappClassLoader` 加载 Spring MVC 类时，Java agent 的 `ClassFileTransformer.transform()` **收不到通知**（裸 transformer 也验证过）。

**方案**：启动一个守护线程，每 5 秒扫描 `inst.getAllLoadedClasses()`，发现 `DispatcherServlet` 或 `Filter` 就主动 `retransformClasses()`。

**当前状态**：延迟 retransform 能发现 `DispatcherServlet`，但 `Advice` 代码未成功注入。

## 剩余核心问题

### 🔴 问题 A：Advice 代码在 retransform 时未注入

**现象**：
- 延迟 retransform 成功调用了 `inst.retransformClasses(DispatcherServlet.class)`
- ByteBuddy listener 的 `onTransformation` 未打印 `TRANSFORMED`
- 请求进来时 `INTERCEPTOR CALLED` 无输出

**排查方向**：
1. ByteBuddy 的 `type` matcher（`named("org.springframework.web.servlet.DispatcherServlet")`）在 retransform 时是否匹配失败？
2. `method` matcher（`named("doDispatch")` 或 `any()`）在 retransform 时是否匹配失败？
3. Advice 内联时引用了 `PerfInterceptor` 的静态字段，目标类加载器（`ParallelWebappClassLoader`）是否无法访问 agent 的类？
4. retransform 的字节码限制：不能添加新方法。`DispatcherServlet` 的 `service`/`doGet` 等是继承方法，`doDispatch` 是自身声明的，但 `any()` 可能触及构造函数/静态块导致失败。

**下一步验证**：
- 观察 `DISCOVERY`/`COMPLETE`/`IGNORED`/`TRANSFORM ERROR` 日志，定位 ByteBuddy 处理 `DispatcherServlet` 的完整流程。

### 🟡 问题 B：Filter 拦截未验证

即使 `DispatcherServlet` 的拦截通了，`Filter.doFilter` 的拦截也需要同样的延迟 retransform 机制。目前未验证。

### 🟢 问题 C：数据发送链路未验证

Kafka topic 中一直没有数据，但如果采集端（Interceptor）不工作，发送链路自然无法验证。需在采集端通后验证：
- KafkaProducer 初始化
- 消息发送成功/失败
- 文件 spill 兜底

## 文件变更汇总

```
perf-common/pom.xml                                    — JDK 8 编译配置
perf-common/src/main/java/.../AgentConfig.java         — switch 语法 + maxMemoryMb/maxCpuPercent 解析 + 默认值改 0
perf-agent/pom.xml                                     — JDK 8 编译配置 + slf4j-simple scope
perf-agent/src/main/java/.../PerfAgent.java            — premain try-catch + 延迟 retransform + ByteBuddy 配置迭代
perf-agent/src/main/java/.../PerfInterceptor.java      — instanceof 模式匹配 + isBlank + 诊断日志
perf-agent/src/main/java/.../SelfProtectionMonitor.java — instanceof 模式匹配
perf-server/src/main/java/.../PerformanceEventConsumer.java — 自动创建 project_config
```

## 待办

- [ ] 验证 `DispatcherServlet` 的 `DISCOVERY`/`TRANSFORMED`/`TRANSFORM ERROR` 日志
- [ ] 若 ByteBuddy retransform 始终失败，考虑换用 ASM 直接修改字节码
- [ ] 验证 Filter 拦截
- [ ] 验证 Kafka 发送链路
- [ ] 验证后台数据展示
