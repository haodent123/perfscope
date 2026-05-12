# Phase 3 基础页面实施计划

> 对应设计文档：`docs/superpowers/specs/2026-05-12-freight-phase3-basic-pages-design.md`

---

## 任务列表

### Task 1: 数据字典 SQL
- [ ] 编写 `freight-dict.sql`（客户类型、中标结果、运输类型、指数名称）
- [ ] 放入 `jeecg-boot/db/`

### Task 2: 客户档案页面
- [ ] 重写 `CustomerManage.vue`（左右分栏：左侧卡片列表 + 右侧详情表单）
- [ ] 添加字典组件 `JDictSelectTag` 用于客户类型
- [ ] 联调后端 CRUD 接口

### Task 3: 指数管理页面
- [ ] 重写 `IndexManage.vue`（筛选栏 + 表格 + 分页 + 导入导出按钮）
- [ ] 使用 `JDictSelectTag` 绑定指数名称、运输类型字典
- [ ] 联调后端 import/export

### Task 4: 历史报价页面
- [ ] 重写 `QuoteHistory.vue`（统计卡片 + 筛选栏 + 表格 + 分页）
- [ ] 实现导入预览弹窗组件
- [ ] 完善 `FreightImportPreviewVO`
- [ ] 实现 `FreightImportServiceImpl.previewQuoteExcel()`
- [ ] 实现 `FreightImportServiceImpl.confirmImportQuote()`
- [ ] 联调导入预览/确认接口

### Task 5: 前后端联调验证
- [ ] 编译后端
- [ ] 编译前端
- [ ] 功能测试（增删改查、导入导出）

### Task 6: 提交代码
- [ ] 分批提交（客户档案 / 指数管理 / 历史报价 / 数据字典）

---

## 执行顺序

```
Task 1 (数据字典)
    ↓
Task 2 (客户档案) ──→ Task 5 (联调)
    ↓                  ↑
Task 3 (指数管理) ────┤
    ↓                  ↑
Task 4 (历史报价) ────┘
    ↓
Task 6 (提交)
```

---

## 关键文件

### 前端
- `src/views/freight/customer/CustomerManage.vue`
- `src/views/freight/data/IndexManage.vue`
- `src/views/freight/data/QuoteHistory.vue`
- `src/api/freight/customer.ts`（新建）
- `src/api/freight/index.ts`（新建）
- `src/api/freight/quoteHistory.ts`（新建）

### 后端
- `FreightImportServiceImpl.java`（重写导入逻辑）
- `FreightImportPreviewVO.java`（完善字段）
- `FreightQuoteHistoryController.java`（添加导入预览/确认接口）
- `freight-dict.sql`（新建）

---

*计划版本: v1.0*
*生成日期: 2026-05-12*
