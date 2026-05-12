# 运价智能分析与报价系统 — Phase 3 基础页面设计文档

> 阶段：Phase 3（基础数据管理页面）
> 日期：2026-05-12
> 前置依赖：Phase 1（骨架）+ Phase 2（趋势分析看板）

---

## 一、概述

Phase 3 补齐数据采集相关的基础管理页面，为后续分析预测提供数据基础。

**范围**：
- 客户档案管理
- 运价指数管理
- 历史报价管理

**不包含**（Phase 4 处理）：
- 采集配置（启用/禁用、手动触发、日志监控）
- 价格预测、客户策略、报价测算

---

## 二、页面设计

### 2.1 客户档案 (`CustomerManage.vue`)

**布局**：左右分栏
- 左侧（30%）：客户卡片列表，支持滚动、搜索
- 右侧（70%）：选中客户详情展示 + 编辑表单

**左侧卡片内容**：
- 客户名称（加粗）
- 客户编码
- 客户类型标签
- 联系人 + 电话

**右侧表单字段**：
- 客户编码（必填）
- 客户名称（必填）
- 客户类型（字典下拉：直客/货代/船东/其他）
- 联系人
- 电话
- 邮箱
- 所属行业
- 客户来源

**交互**：
- 点击卡片 → 右侧加载详情
- 新增按钮 → 右侧清空表单进入新增模式
- 保存 → 调用 add/edit API，刷新左侧列表
- 删除 → 确认弹窗后删除，自动选中下一个

**后端**：
- `FreightCustomerController`：已有完整 CRUD，无需改动
- `FreightCustomerServiceImpl`：标准 CRUD，无需自定义方法

---

### 2.2 指数管理 (`IndexManage.vue`)

**布局**：顶部筛选栏 + 数据表格 + 底部分页 + 导入/导出按钮

**筛选条件**：
- 指数名称（下拉：SCFI/CCFI/NCFI/BDI/CCBFI）
- 航线代码
- 日期范围（起止）
- 运输类型（CONTAINER/BULK）

**表格列**：
| 列名 | 字段 | 说明 |
|------|------|------|
| 指数名称 | indexName | |
| 指数代码 | indexCode | |
| 航线 | routeCode | |
| 日期 | indexDate | |
| 数值 | indexValue | |
| 单位 | unit | |
| 数据来源 | dataSource | |
| 操作 | - | 编辑/删除 |

**导入功能**：
- 按钮："导入指数"
- 上传 Excel（.xlsx），表头需匹配字段名
- 导入后直接写入数据库，返回成功/失败行数
- 使用 Jeecg 的 `@ImportExcel` 注解解析

**导出功能**：
- 按钮："导出"
- 按当前筛选条件导出 Excel
- 使用 Jeecg 的 `@AutoLog` + 导出方法

**后端**：
- `FreightIndexController`：已有完整 CRUD，import/export 方法已由代码生成器生成
- `FreightIndexServiceImpl`：标准 CRUD，无需自定义方法

---

### 2.3 历史报价 (`QuoteHistory.vue`)

**布局**：顶部统计卡片 + 筛选栏 + 数据表格 + 底部分页

**统计卡片（4 个）**：
1. 总报价数 — 表格数据总行数
2. 中标数 — bidResult=1 的数量
3. 未中标数 — bidResult=0 的数量
4. 中标率 — 中标数 / 总报价数 * 100%

**筛选条件**：
- 客户名称（输入框）
- 航线代码
- 启运港 / 目的港
- 日期范围（投标日期）
- 中标结果（下拉：全部/已中/未中）
- 运输类型（CONTAINER/BULK）

**表格列**：
| 列名 | 字段 |
|------|------|
| 客户名称 | customerName |
| 航线 | routeCode |
| 启运港 | portFrom |
| 目的港 | portTo |
| 成本价 | costPrice |
| 报价 | quotePrice |
| 中标结果 | bidResult（标签：绿色"已中"/红色"未中"）|
| 投标日期 | bidDate |
| 货量 | volume |
| 操作 | 编辑/删除 |

**导入功能**：
- 按钮："导入预览"
- 上传 Excel → 后端解析 → 弹出预览弹窗
- 预览弹窗展示：有效行数、无效行数、错误原因列表、数据预览表格
- 确认后调用 `confirmImportQuote` 写入数据库

**导出功能**：
- 按钮："导出"
- 按当前筛选条件导出

**后端**：
- `FreightQuoteHistoryController`：已有完整 CRUD
- `FreightImportServiceImpl`：需要真正实现：
  - `previewQuoteExcel(MultipartFile)`：解析 Excel，返回预览数据
  - `confirmImportQuote(MultipartFile, String)`：确认写入数据库
- 需要完善 `FreightImportPreviewVO`：
  - totalRows, validRows, invalidRows
  - previewData: List<Map<String, Object>>
  - warnings: List<String>

---

## 三、后端接口清单

### 3.1 客户档案

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/freight/customer/list` | 列表查询 |
| POST | `/freight/customer/add` | 新增 |
| PUT | `/freight/customer/edit` | 编辑 |
| DELETE | `/freight/customer/delete?id=xxx` | 删除 |
| DELETE | `/freight/customer/deleteBatch` | 批量删除 |

### 3.2 指数管理

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/freight/index/list` | 列表查询 |
| POST | `/freight/index/add` | 新增 |
| PUT | `/freight/index/edit` | 编辑 |
| DELETE | `/freight/index/delete?id=xxx` | 删除 |
| POST | `/freight/index/importIndex` | Excel 导入 |
| GET | `/freight/index/exportXls` | Excel 导出 |

### 3.3 历史报价

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/freight/quoteHistory/list` | 列表查询 |
| POST | `/freight/quoteHistory/add` | 新增 |
| PUT | `/freight/quoteHistory/edit` | 编辑 |
| DELETE | `/freight/quoteHistory/delete?id=xxx` | 删除 |
| POST | `/freight/quoteHistory/importQuote/preview` | 导入预览 |
| POST | `/freight/quoteHistory/importQuote/confirm` | 确认导入 |
| GET | `/freight/quoteHistory/exportXls` | Excel 导出 |

---

## 四、数据字典

需要在 `sys_dict` 中配置：

| 字典编码 | 字典项 | 说明 |
|----------|--------|------|
| freight_customer_type | 直客/货代/船东/其他 | 客户类型 |
| freight_bid_result | 0-未中/1-已中 | 中标结果 |
| freight_transport_type | CONTAINER/BULK | 运输类型 |
| freight_index_name | SCFI/CCFI/NCFI/BDI/CCBFI | 指数名称 |

---

## 五、工作量评估

| 模块 | 前端 | 后端 | 预估 |
|------|------|------|------|
| 客户档案 | 自定义左右分栏布局 | 无（已有 CRUD）| 中等 |
| 指数管理 | 表格 + 导入导出 | 无（已有 CRUD）| 小 |
| 历史报价 | 统计卡片 + 表格 + 导入预览 | 导入预览/确认实现 | 大 |
| 数据字典 | — | 4 个字典 SQL | 小 |

---

*文档版本: v1.0*
*生成日期: 2026-05-12*
