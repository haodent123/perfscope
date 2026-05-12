# 运价智能分析与报价系统 — 工作进度总览

> 最后更新: 2026-05-12
> 当前任务: 对齐技术方案 v2（采集器重构）
> 分支: `backend-i18n`

---

## 文档索引

| 文档 | 路径 |
|---|---|
| 系统设计规格文档 | `docs/superpowers/specs/2026-05-11-运价智能分析与报价系统-design.md` |
| 技术方案 v2 对齐设计 | `docs/superpowers/specs/2026-05-12-freight-tech-v2-alignment-design.md` |
| 技术方案 v2 实施计划 | `docs/superpowers/plans/2026-05-12-freight-tech-v2-alignment.md` |
| Phase 3 基础页面设计 | `docs/superpowers/specs/2026-05-12-freight-phase3-basic-pages-design.md` |
| 本进度文档 | `docs/superpowers/PROGRESS.md` |

---

## ✅ 已完成: 对齐技术方案 v2

> 实施计划: `docs/superpowers/plans/2026-05-12-freight-tech-v2-alignment.md`（14 个任务）
> 设计文档: `docs/superpowers/specs/2026-05-12-freight-tech-v2-alignment-design.md`

### 进度: 14/14 (100%)

| # | 任务 | 状态 | 提交 |
|---|------|------|------|
| 1 | Maven 依赖 (pom.xml) | ✅ | `167b041` |
| 2 | Schema — mapping 表 + SQL 同步 + dict | ✅ | `d52650c` |
| 3 | Entity — FreightIndex + 新增 Mapping 实体 | ✅ | `7282653` |
| 4 | Mapper — MappingMapper + XML | ✅ | `0773d5c` |
| 5 | Service — 扩展 IndexService + 新增 MappingService | ✅ | `0dad38c` |
| 6 | 重构 FreightCollector → IndexCrawler | ✅ | `d2f1fe0` |
| 7 | CrawlerRegistry 工厂 | ✅ | `481885f` |
| 8 | CcfiCrawler (Jsoup) | ✅ | `de15746` |
| 9 | ScfiCrawler (Jsoup) | ✅ | `c2a746b` |
| 10 | NcfiCrawler (Playwright) | ✅ | `bacb489` |
| 11 | FbxCrawler (Playwright) | ✅ | `fcb14a4` |
| 12 | CrawlerRetryPolicy + IndexDataValidator | ✅ | `77ae689` |
| 13 | FreightCollectionJob (XXL-Job) | ✅ | `fc51f64` |
| 14 | 编译验证 + 最终检查 | ✅ | `fc51f64` |

### 交付文件清单 (25 个文件: 14 新增 / 9 修改 / 2 删除)

**Entity/Mapper 层 (5)** ✅
- `entity/FreightIndex.java` — +areaFrom, +areaTo
- `entity/FreightIndexRouteMapping.java` — 新增
- `mapper/FreightIndexMapper.java` — +existsByIndexAndDate
- `mapper/FreightIndexRouteMappingMapper.java` — 新增
- `resources/mapper/FreightIndexRouteMappingMapper.xml` — 新增

**Service 层 (4)** ✅
- `service/IFreightIndexService.java` — +exists, +saveIfNotExists
- `service/IFreightIndexRouteMappingService.java` — 新增
- `service/impl/FreightIndexServiceImpl.java` — 更新
- `service/impl/FreightIndexRouteMappingServiceImpl.java` — 新增

**采集器层 (8)** ✅
- `collection/IndexCrawler.java` — 新增
- `collection/FreightCollector.java` — 删除
- `collection/ManualCollector.java` — 更新
- `collection/CrawlerRegistry.java` — 新增
- `collection/impl/CcfiCrawler.java` — 新增
- `collection/impl/ScfiCrawler.java` — 新增
- `collection/impl/NcfiCrawler.java` — 新增
- `collection/impl/FbxCrawler.java` — 新增

**调度/校验 (3)** ✅
- `job/FreightCollectionJob.java` — 新增
- `collection/CrawlerRetryPolicy.java` — 新增
- `collection/IndexDataValidator.java` — 新增

**配置 (1)** ✅
- `pom.xml` — +jsoup, +playwright, +xxl-job-core

**适配 (1)** ✅
- `service/impl/FreightCollectionServiceImpl.java` — 更新

**DB (3)** ✅
- `db/freight-tables.sql` — 同步 + 新增 mapping 表 + 54 条数据
- `db/freight-init.sql` — 同步 + 新增 mapping 表 + 54 条数据
- `db/freight-dict.sql` — +FBX 字典项

---

## ✅ 已完成

### Phase 1: 骨架搭建

- [x] 创建 `jeecg-module-freight` Maven 模块
- [x] 10 张数据库表 + Entity/Mapper/Service/Controller（代码生成器风格 CRUD）
- [x] 4 个枚举类：TransportType, IndexType, CollectType, BidResult
- [x] 采集框架：FreightCollector 接口 + ManualCollector 实现
- [x] 8 个前端页面骨架 + 路由 + 菜单权限 SQL
- [x] 后端/前端编译通过

### Phase 2: 趋势分析看板

- [x] 三维度/四维度趋势分析 API（市场趋势线 + 历史报价打点）
- [x] 前端 TrendAnalysis.vue（ECharts + Tab 切换 CONTAINER/BULK）
- [x] 代码评审修复（11 项）

### Phase 3-1: 基础管理页面

- [x] 数据字典 SQL（4 个字典类型）
- [x] 客户档案 / 指数管理 / 历史报价 页面（含导入预览）
- [x] 代码评审修复（9 项）

### 数据库脚本

- [x] `jeecg-boot/db/freight-tables.sql` — 10+1 张业务表
- [x] `jeecg-boot/db/freight-menu.sql` — 菜单权限 SQL
- [x] `jeecg-boot/db/freight-dict.sql` — 数据字典 SQL（含 FBX）
- [x] `freight-init.sql` — 模块内建初始化脚本

---

## ⏳ 待执行

### 后续工作

### Phase 3-2: 采集配置页面

| 模块 | 内容 |
|---|---|
| 采集配置 | `CollectionConfig.vue`：CRUD + 启用/禁用开关 + 手动触发采集按钮 |
| 采集监控 | 查看上次采集状态/时间、采集日志列表 |
| 后端 | 手动触发采集接口 |

### Phase 4: 预测与策略

| 模块 | 内容 |
|---|---|
| 价格预测 | 移动平均 + 偏差修正 |
| 客户策略 | 中标率统计 + 建议报价 |
| 前端 | `RouteForecast.vue`, `CustomerStrategy.vue` |

### Phase 5: 报价测算器

| 功能 | 内容 |
|---|---|
| 验证报价 | 输入成本+报价，系统评判合理性 |
| 反推报价 | 输入成本+目标中标率，反推建议报价区间 |

---

## 关键技术决策

| 决策 | 结论 |
|---|---|
| 模块架构 | 统一模块 `jeecg-module-freight`，`transport_type` 区分 CONTAINER/BULK |
| 数据采集 | IndexCrawler 接口 + CrawlerRegistry 工厂 + XXL-Job 2.4.1 调度 |
| 采集技术 | CCFI/SCFI → Jsoup HTML 解析；NCFI/FBX → Playwright 浏览器自动化 |
| 航线映射 | `freight_index_route_mapping` 配置表，采集时翻译外部代码 → 系统代码 |
| 数据库 ID | MyBatis-Plus `IdType.ASSIGN_ID`（Snowflake） |
| 导入缓存 | Caffeine Cache（TTL 30min，max 1000） |

---

## 已知问题 / 注意事项

1. **Java 版本**: 项目需要 JDK 17+，编译时需设置 `JAVA_HOME`
2. **Playwright 初始化**: 首次需下载 Chromium 内核
3. **NCFI/FBX 爬虫**: API 接口需浏览器 DevTools 捕获后补全 JSON 解析
4. **XXL-Job**: 调度配置需在管理台人工录入 5 个任务
5. **数据版权**: SSE 和 NBSE 数据商业使用前需联系授权

---

## 继续工作指引（给下一个 AI）

1. **读取本进度**: `docs/superpowers/PROGRESS.md`
2. **当前状态**: 技术方案 v2 对齐已全部完成（14/14 任务）
3. **分支**: `backend-i18n`
4. **下一步**: Phase 3-2（采集配置页面）或 NCFI/FBX 爬虫 JSON 解析补全

### 快速验证

```bash
# 后端编译
cd jeecg-boot
export JAVA_HOME="/c/Program Files/Java/jdk-21.0.10"
export PATH="$JAVA_HOME/bin:$PATH"
mvn compile -pl jeecg-boot-module/jeecg-module-freight -am -q
```

---

*文档版本: v3.0 | 生成日期: 2026-05-12*
