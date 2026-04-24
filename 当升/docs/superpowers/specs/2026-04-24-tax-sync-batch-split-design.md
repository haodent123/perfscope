# 税单同步按90天自动拆分设计方案

## 背景

当前 `taxdetail` 模块的税单同步功能限制最大查询范围为90天。用户希望放开前端限制，由后端自动将大日期范围拆分为多个90天批次，串行依次同步。

## 目标

- 前端不再限制90天查询范围
- 后端自动按90天拆分日期范围
- 各批次串行执行，失败不影响后续批次
- 进度按批次粗粒度展示

## 现有架构

当前同步流程（`TaxDetailServiceImpl`）：

```
startSyncTaxDataTask()
  → runSyncTaxDataTask()
    → syncTaxData(orgCode)
      → executeSyncTaxData(taskState, orgCode)
        → createRpaJob(startDate, endDate)
        → pollRpaJobStatus(jobId)
        → fetchAllRpaResults(jobId)
        → upsertTaxRow()
```

## 设计方案

### 1. 日期拆分逻辑

新增 `buildDateBatches(LocalDate start, LocalDate end)` 方法：

- 输入：用户选择的起止日期
- 输出：`List<DateRange>`，每个范围 ≤ 90 天
- 拆分规则：从 start 开始，每次 +90 天，最后一个批次可能不足90天
- 各批次首尾相接、不重叠

示例：2024-01-01 ~ 2024-12-31
- 批次1: 2024-01-01 ~ 2024-03-31
- 批次2: 2024-04-01 ~ 2024-06-30
- 批次3: 2024-07-01 ~ 2024-09-30
- 批次4: 2024-10-01 ~ 2024-12-31

### 2. 多批次串行执行

新增 `runMultiBatchSyncTask(taskState, orgCode, batches)` 方法：

```
for i, batch in batches:
  progressBase = i / totalBatches * 100
  updateTaskProgress(taskState, progressBase, "正在同步第i/total批次 (start ~ end)")
  
  try:
    summary = executeSyncTaxData(taskState, orgCode, batch.start, batch.end)
    successBatches++
    totalTaxRows += summary.taxRows
    record success
  catch Exception:
    failedBatches++
    errors.add("第i批次 (start ~ end): " + e.message)
    record failure
    continue  // 继续下一批次

// 汇总
if failedBatches == 0: status = "SUCCESS"
else if successBatches > 0: status = "PARTIAL"
else: status = "FAILED"
```

### 3. executeSyncTaxData 改造

- 接收单个批次的起止日期（字符串或 LocalDate）
- 同步完成后返回批次结果摘要对象（成功/失败、税单行数、错误信息）
- 不复用 `CURRENT_SYNC_TASK` ThreadLocal（避免多批次互相覆盖）

### 4. 进度与消息

| 阶段 | 进度 | 消息示例 |
|------|------|---------|
| 任务提交 | 0% | 已提交同步任务，共4个批次 |
| 批次1执行 | 0%~24% | 正在同步第1/4批次 (2024-01-01 ~ 2024-03-31) |
| 批次1完成 | 25% | 第1批次完成，同步123条税单 |
| 批次2执行 | 25%~49% | 正在同步第2/4批次 ... |
| 全部完成 | 100% | 同步完成：4批次成功，共500条税单 |

### 5. 错误处理

- 单批次失败 → 记录错误，继续下一批次
- 最终状态：
  - 全部成功 → SUCCESS
  - 部分成功 → PARTIAL（新增状态）
  - 全部失败 → FAILED
- 返回摘要包含每个批次的明细

### 6. 前端变更

**JSP (`taxDetailList.jsp`)**：
- 保留日期选择控件
- 无需修改

**JS (`taxDetailList.js`)**：
- 移除 `syncTaxData()` 中 >90 天的拦截校验
- 确认弹窗显示批次数量预估（可选）

## 数据流图

```
用户选择日期范围 (如 2024-01-01 ~ 2024-12-31)
  ↓
前端提交 startDate + endDate
  ↓
Controller → Service.startSyncTaxDataTask(startDate, endDate)
  ↓
buildDateBatches() → [4个90天批次]
  ↓
for batch in batches:
  executeSyncTaxData(batch.start, batch.end)
    → createRpaJob → poll → fetch → upsert
  ↓
汇总结果 → 返回前端
```

## 涉及文件

| 文件 | 变更类型 |
|------|---------|
| `TaxDetailServiceImpl.java` | 新增日期拆分、多批次执行逻辑 |
| `taxDetailList.js` | 移除90天前端限制 |

## 兼容性

- 不传日期时仍走默认15天逻辑
- 传了日期但 ≤90 天时，拆分为1个批次，行为与之前一致
- `SyncTaskState` 新增 `PARTIAL` 状态，前端进度轮询无需修改（已能处理任意 status 字符串）
