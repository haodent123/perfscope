# NCFI/FBX 爬虫 HTTP 化设计

> 日期: 2026-05-13
> 范围: `NcfiCrawler` + `FbxCrawler` 从 Playwright 重构为纯 HTTP

---

## 一、背景

当前 `NcfiCrawler` 和 `FbxCrawler` 使用 Playwright 浏览器自动化拦截 API 响应，JSON 解析逻辑为 TODO。用户已捕获真实 API：

- NCFI: `http://www.msri.cn/api/ncfi/names` + `/api/ncfi/line`
- FBX: `https://app.terminal.freightos.com/api/v1/users/login` + `/api/v1/fbx/data`

两个数据源均可纯 HTTP 采集，无需浏览器。

## 二、目标

1. `NcfiCrawler`：Playwright → `RestTemplate` HTTP
2. `FbxCrawler`：Playwright → `RestTemplate` HTTP（登录获取 Token + 调数据接口）
3. 补全 JSON 解析逻辑，返回 `List<FreightIndex>`

## 三、NCFI 采集流程

```
GET  /api/ncfi/names  → 航线列表（22条）
POST /api/ncfi/line   → FormData(name[]=...&startDate=...&endDate=...)
```

### 3.1 请求参数

| 参数 | 说明 |
|------|------|
| `name[]` | 航线名称，多值。如 `name[]=综合指数&name[]=欧洲` |
| `startDate` | 可选，格式 `YYYY-MM-DD` |
| `endDate` | 可选，格式 `YYYY-MM-DD` |

`fetchLatest()` 不传日期参数，取全部数据后取最新日期那期。

### 3.2 响应解析

```json
{
  "code": 200,
  "data": [
    {
      "name": "综合指数",
      "detail": [
        {"date": "2026-05-08", "value": 1462.62, "range": "7.68"}
      ]
    }
  ]
}
```

解析路径：`data[].name` → 航线名称，`data[].detail[].date/value/range` → 数据点。

### 3.3 航线映射

调用 `routeMappingService.getByIndexAndCode("NCFI", name)`，将中文航线名映射到系统航线代码。

## 四、FBX 采集流程

```
POST /api/v1/users/login    → 获取 JWT Token
GET  /api/v1/fbx/data       → 使用 Token 调用数据接口
```

### 4.1 登录接口

```http
POST https://app.terminal.freightos.com/api/v1/users/login
Content-Type: application/json

{"email":"haodent@outlook.com","password":"Wl407408","ipAddress":"58.221.162.162"}
```

响应：`{"token":"eyJhbGciOiJIUzI1Ni..."}`

### 4.2 数据接口

```http
GET https://app.terminal.freightos.com/api/v1/fbx/data?tickers=FBX01,FBX03,FBX11,FBX13&version=weekly&from_date=2026-02-13&to_date=2026-05-13
authorization: Bearer {token}
```

### 4.3 响应解析

```json
{
  "indexPoints": [
    {"ticker": "FBX01", "indexDate": "2026-05-09", "value": 2800.96}
  ]
}
```

解析路径：`indexPoints[].ticker/indexDate/value`。

### 4.4 Token 缓存

Token 在内存中缓存 30 分钟，避免每次采集都登录。使用 `AtomicReference<String>` + 过期时间戳实现简单缓存。

### 4.5 航线映射

调用 `routeMappingService.getByIndexAndCode("FBX", ticker)`，将 `FBX01` 等代码映射到系统航线。

## 五、统一构造 FreightIndex

两个爬虫解析后统一构造：

```java
FreightIndex index = new FreightIndex();
index.setIndexName("NCFI");           // 或 "FBX"
index.setIndexCode(mapping.getSystemRouteCode());
index.setRouteCode(mapping.getSystemRouteCode());
index.setPortFrom(mapping.getPortFrom());
index.setPortTo(mapping.getPortTo());
index.setAreaFrom(mapping.getAreaFrom());
index.setAreaTo(mapping.getAreaTo());
index.setUnit(mapping.getUnit());
index.setIndexDate(parseDate(dateStr));
index.setIndexValue(new BigDecimal(value));
index.setDataSource("NCFI");          // 或 "FBX"
```

## 六、异常处理

| 场景 | 行为 |
|------|------|
| HTTP 超时/失败 | 记 ERROR，返回空列表，由 `CrawlerRetryPolicy` 重试 |
| HTTP 非 200 | 记 ERROR，返回空列表 |
| JSON 解析失败 | 记 ERROR，返回空列表 |
| 航线映射不存在 | 记 WARN，跳过该条数据 |

## 七、关键设计决策

| 决策 | 选择 | 理由 |
|------|------|------|
| HTTP 客户端 | `RestTemplate` | 简单直接，无需引入新依赖 |
| FBX Token 获取 | 自定义登录接口（非 Auth0 OAuth） | 用户已捕获真实登录端点，比 Auth0 更简单 |
| FBX Token 缓存 | 内存缓存 30 分钟 | 减少重复登录，Token 有效期通常较长 |
| `fetchHistory()` | 简单实现或留空 | 当前需求以 `fetchLatest()` 为主 |

---

*文档版本: v1.0 | 生成日期: 2026-05-13*
