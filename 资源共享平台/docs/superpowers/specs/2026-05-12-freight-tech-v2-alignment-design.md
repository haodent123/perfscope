# 运价模块对齐技术方案 v2 — 设计文档

> 日期: 2026-05-12 | 范围: Schema + 采集器重构 + XXL-Job 调度

## 目标

将 jeecg-module-freight 模块全面对齐《运价指数数据采集技术方案 v2》，补齐 CCFI/SCFI/NCFI/FBX 四大指数自动采集能力。

## 一、Schema 调整

### 1.1 freight_index 新增字段

| 字段 | 类型 | 说明 |
|------|------|------|
| `area_from` | VARCHAR(32) | 启运区域（如"东亚"） |
| `area_to` | VARCHAR(32) | 目的区域（如"美西"） |

上期值/涨跌幅不冗余存储，查询时通过 `LAG() OVER (...)` 窗口函数计算。采集时的涨跌幅写入 `remark` 字段做审计备注。

### 1.2 新增 freight_index_route_mapping 表

```sql
CREATE TABLE freight_index_route_mapping (
    id BIGINT PRIMARY KEY,
    index_name VARCHAR(32) NOT NULL,        -- CCFI/SCFI/NCFI/FBX
    index_route_code VARCHAR(32) NOT NULL,   -- 指数源航线代码（如 CCFI-S01）
    index_route_name VARCHAR(64),            -- 指数源航线名称（如 日本航线）
    system_route_code VARCHAR(32),           -- 系统航线代码（如 CNSHA-JPOSA）
    port_from VARCHAR(32),
    port_to VARCHAR(32),
    area_from VARCHAR(32),
    area_to VARCHAR(32),
    unit VARCHAR(16),
    weight_pct DECIMAL(5,2),                 -- SCFI 权重
    remark VARCHAR(255),
    create_time DATETIME,
    UNIQUE KEY uk_index_route (index_name, index_route_code)
);
```

**用途**：采集时充当外部指数代码 → 系统航线代码的翻译层。爬虫拿到原始数据后查映射表获取 `system_route_code` / `port_from` / `port_to` / `area_from` / `area_to` / `unit`，再写入 `freight_index`。

**关系**：两张表通过 `(index_name, index_route_code)` 逻辑关联，无需外键。mapping 表是静态配置，index 表是时间序列。

预置数据量：CCFI 13 条 + SCFI 14 条 + NCFI 22 条 + FBX 待定。

### 1.3 freight-tables.sql 同步

`jeecg-boot/db/freight-tables.sql` 更新为与 `freight-init.sql` 一致（补齐 `transport_type`、`port_type`、`container_type` 等字段），并新增 mapping 表。

### 1.4 数据字典

`freight-dict.sql` 的 `freight_index_name` 字典新增一条 FBX（Freightos Baltic Index）。

---

## 二、采集器架构

### 2.1 接口：IndexCrawler

重构现有 `FreightCollector` 为 `IndexCrawler`：

```java
public interface IndexCrawler {
    String getIndexName();
    List<FreightIndex> fetchLatest();
    List<FreightIndex> fetchHistory(LocalDate fromDate, LocalDate toDate);
    List<FreightIndexRouteMapping> getRoutes();
    boolean isUpdated();
}
```

### 2.2 爬虫实现

| 实现类 | 指数 | 采集技术 | 数据源 URL |
|--------|------|---------|-----------|
| `CcfiCrawler` | CCFI | Jsoup HTML 解析 | sse.net.cn/index/singleIndex?indexType=ccfi |
| `ScfiCrawler` | SCFI | Jsoup HTML 解析 | sse.net.cn/index/singleIndex?indexType=scfi |
| `NcfiCrawler` | NCFI | Playwright 浏览器自动化 | msri.cn/#/ncfi/ncfisearch |
| `FbxCrawler` | FBX | Playwright 浏览器自动化 | app.terminal.freightos.com/fbx |

每个爬虫内部流程：
1. 采集原始数据
2. 调用 `FreightIndexRouteMappingService` 做航线代码映射
3. 调用 `FreightIndexService.saveIfNotExists()` 去重写入

### 2.3 工厂：CrawlerRegistry

```java
@Component
public class CrawlerRegistry {
    @Autowired
    private List<IndexCrawler> crawlers;

    public IndexCrawler getCrawler(String indexName) { ... }
    public List<IndexCrawler> getAll() { ... }
}
```

Spring 自动注入所有 `IndexCrawler` 实现，无需手动注册。

### 2.4 ManualCollector 保留

`ManualCollector` 改为实现 `IndexCrawler`，作为手工录入的兜底方案。

---

## 三、Service 层变更

### 3.1 IFreightIndexService 新增方法

```java
boolean exists(String indexName, String indexCode, Date indexDate);
boolean saveIfNotExists(FreightIndex entity);
```

`saveIfNotExists` 通过 `(index_name, index_code, index_date)` 三元组去重，与数据库唯一索引无关（同一航线同一日期允许不同指数值）。

### 3.2 新增 IFreightIndexRouteMappingService

```java
FreightIndexRouteMapping getByIndexAndCode(String indexName, String indexRouteCode);
```

### 3.3 新增 FreightIndexRouteMappingMapper

```java
FreightIndexRouteMapping selectByIndexAndCode(@Param("indexName") String indexName,
                                               @Param("indexRouteCode") String indexRouteCode);
```

---

## 四、XXL-Job 定时调度

### 4.1 Job: FreightCollectionJob

```java
@Component
public class FreightCollectionJob {

    @XxlJob("ccfiCollection")    // 每周五 17:30
    @XxlJob("scfiCollection")    // 每周五 17:30
    @XxlJob("ncfiCollection")    // 每周五 17:30
    @XxlJob("fbxCollection")     // 每周五 23:00
    @XxlJob("fullCollection")    // 每月 1 日凌晨 2:00 全量补采
}
```

### 4.2 调度中心配置（XXL-Job 管理台人工录入）

| 任务名称 | Cron | 说明 |
|---------|------|------|
| ccfiCollection | `0 30 17 ? * FRI` | CCFI 周度采集 |
| scfiCollection | `0 30 17 ? * FRI` | SCFI 周度采集 |
| ncfiCollection | `0 30 17 ? * FRI` | NCFI 周度采集 |
| fbxCollection | `0 0 23 ? * FRI` | FBX 周度采集 |
| fullCollection | `0 0 2 1 * ?` | 月度全量补采 |

---

## 五、重试与校验

### 5.1 CrawlerRetryPolicy

指数退避重试（1s → 2s → 4s），最多 3 次。最终失败时更新 `freight_collection_config.last_collect_status = FAIL` 并记录错误日志。

### 5.2 IndexDataValidator

```java
public void validate(List<FreightIndex> data, String indexName) {
    // 航线数达标检查：CCFI>=12, SCFI>=13, NCFI>=21, FBX>=12
    // 数值合理性：index_value > 0，不满足的标记到 remark
    // 去重由 saveIfNotExists 保证
}
```

日期连续性检查（断点检测）暂不做自动实现，试运行阶段人工观察。

---

## 六、Maven 依赖

freight 模块 pom.xml 新增：

| 依赖 | 版本 | 用途 |
|------|------|------|
| `org.jsoup:jsoup` | 1.18.1 | CCFI/SCFI HTML 解析 |
| `com.microsoft.playwright:playwright` | 1.48.0 | NCFI/FBX 浏览器自动化 |
| `com.xuxueli:xxl-job-core` | `${xxl-job-core.version}` (2.4.1) | 定时任务调度 |

---

## 七、文件变更清单

### DB 层（3 个文件）
| 文件 | 操作 |
|------|------|
| `jeecg-boot/db/freight-tables.sql` | 更新：同步字段 + 新增 mapping 表 |
| `jeecg-boot/db/freight-dict.sql` | 更新：+FBX 字典项 |
| `.../resources/db/freight-init.sql` | 更新：+mapping 表 + area_from/to |

### Entity/Mapper 层（5 个文件）
| 文件 | 操作 |
|------|------|
| `entity/FreightIndex.java` | 更新：+areaFrom, +areaTo |
| `entity/FreightIndexRouteMapping.java` | 新增 |
| `mapper/FreightIndexMapper.java` | 更新：+existsByIndexAndDate |
| `mapper/FreightIndexRouteMappingMapper.java` | 新增 |
| `mapper/FreightIndexMapper.xml` | 新增自定义 SQL |

### Service 层（4 个文件）
| 文件 | 操作 |
|------|------|
| `service/IFreightIndexService.java` | 更新：+exists, +saveIfNotExists |
| `service/IFreightIndexRouteMappingService.java` | 新增 |
| `service/impl/FreightIndexServiceImpl.java` | 更新 |
| `service/impl/FreightIndexRouteMappingServiceImpl.java` | 新增 |

### 采集器层（8 个文件）
| 文件 | 操作 |
|------|------|
| `collection/IndexCrawler.java` | 新增（替代 FreightCollector） |
| `collection/FreightCollector.java` | 删除 |
| `collection/ManualCollector.java` | 更新：实现 IndexCrawler |
| `collection/CrawlerRegistry.java` | 新增 |
| `collection/impl/CcfiCrawler.java` | 新增 |
| `collection/impl/ScfiCrawler.java` | 新增 |
| `collection/impl/NcfiCrawler.java` | 新增 |
| `collection/impl/FbxCrawler.java` | 新增 |

### 调度/校验（3 个文件）
| 文件 | 操作 |
|------|------|
| `job/FreightCollectionJob.java` | 新增 |
| `collection/CrawlerRetryPolicy.java` | 新增 |
| `collection/IndexDataValidator.java` | 新增 |

### 配置（1 个文件）
| 文件 | 操作 |
|------|------|
| `pom.xml` | 更新：+jsoup, +playwright, +xxl-job-core |

### Service 适配（1 个文件）
| 文件 | 操作 |
|------|------|
| `service/impl/FreightCollectionServiceImpl.java` | 更新：适配 CrawlerRegistry |

---

总计 **25 个文件**（14 新增 / 9 修改 / 2 删除）。

## 八、注意事项

1. **Playwright 初始化**：首次运行需执行 `mvn exec:java -e -D exec.mainClass=com.microsoft.playwright.CLI -D exec.args="install chromium"` 下载浏览器内核
2. **SSE 网站反爬**：请求间隔 > 2s，设置合理 User-Agent
3. **中国节假日**：节假日期间指数可能停发，Job 执行后无新数据属于正常情况
4. **FBX 登录**：使用 haodent@outlook.com / Wl407408 模拟登录（仅用于合法数据采集）
5. **数据版权**：SSE 和 NBSE 数据有版权，商业使用前需联系授权
