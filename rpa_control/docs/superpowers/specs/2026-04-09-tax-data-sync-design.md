# Tax Data Sync Design

## Goal

新增一个独立的税单获取接口，供外部系统实时调用。本系统收到请求后，按约定的 3 类税单类型和 3 个状态接口同步拉取加密数据，完成解密后直接返回给调用方；同时保留一份解析后的 JSON 文件到本地，不做数据库入库。

## Why A Separate Endpoint

现有 `getTbDataSync` 的语义是：

- 先统计待同步数量
- 再异步落库

这次税单需求的语义是：

- 请求即执行
- 执行完成后直接返回结果
- 不入库

两者行为模型不同。如果把税单能力硬塞到 `getTbDataSync` 的 `type=3` 里，会导致现有接口语义混乱，也会增加调用方理解成本。因此税单能力采用独立接口实现。

## Endpoint Design

新增接口建议：

- `POST /rpa/getTaxData`

控制层建议位置：

- `org.jeecg.modules.demo.rpa.controller.RpaController`

Service 建议位置：

- `IRpaService`
- `RpaServiceImpl`

## Request Model

新增请求 DTO，最小字段建议如下：

- `company`
  - 必填
  - 指定使用哪张卡/哪套 cookie
- `startDate`
  - 可选
  - 不传时按默认规则自动生成
- `endDate`
  - 可选
  - 不传时按默认规则自动生成
- `saveFile`
  - 可选，默认 `true`
  - 是否落地解析后的 JSON 文件

如果没有强需求，默认规则为：

- `endDate = 当前日期 + 1 天`
- `startDate = 当前日期 - 14 天`

与附件样例保持一致，例如：

- 当前日期 `2026-04-09`
- 则时间范围应为 `2026-03-26 ~ 2026-04-10`

## Query Matrix

接口每次调用都需要执行完整的 9 组查询。

### Tax Category

`extendField3` 固定执行以下三类：

- `1` 普通货物税单
- `7` 低值快速货物税单
- `9` 单证册滞报金

### Tax Status APIs

每个 `extendField3` 都要请求以下三个接口：

1. 未支付
   - URL: `queryCusEpiTaxRecodes`
   - 日期字段: `genDateStart` / `genDateEnd`

2. 支付处理中
   - URL: `querySwEpiTaxPreocessRecodes`
   - 日期字段: `updateTimeStart` / `updateTimeEnd`

3. 已支付
   - URL: `querySwHisEpiTaxSuccessRecodes`
   - 日期字段: `dealTimeStart` / `dealTimeEnd`

因此总请求矩阵为：

- 3 个税单类型
- 3 个状态接口
- 合计 9 组请求

## Data Fetch Flow

整体流程如下：

1. 接口接收请求
2. 计算默认日期范围
3. 生成 9 组请求参数
4. 对每组请求调用单一窗口税单接口
5. 获取返回的加密串
6. 使用已有解密逻辑解密
7. 解析成 JSON 对象
8. 把 9 组结果聚合成统一响应
9. 可选落地解析后的 JSON 文件
10. 直接返回给外部系统

## Decryption Strategy

本次不重新发明解密逻辑，直接复用项目里已有的解密能力。

设计原则：

- 新增税单专用底层方法
- 底层方法内部复用已有的 `nodeParse(...)` 或同类解密流程
- 税单的解密 key、cookie 获取方式应复用现有 `sys_cookie` / `SpringContextUtils` 模式

实现时如果税单接口对应了新的解密算法名或新的 key 类型：

- 只在底层方法里新增
- 不污染报关/hezhu 现有逻辑

## Response Design

响应遵循“尽量保持对方原始 JSON 结构不变”的原则。

因此建议定义最小 DTO 包装外层结构：

- `TaxSyncResponse`
  - `errCode`
  - `errMsg`
  - `unSafeBusinessData`

- `TaxBusinessData`
  - `total`
  - `rows`

- `TaxBillRecord`
  - 承载 `rows` 中原始字段

- `TaxDateValue`
  - 承载形如 `addTime / billDate / genDate / updateTime` 的时间对象

如果项目里当前对这类“字段很多、结构稳定、需要原样透传”的响应更偏向使用 `JSONObject`，实现阶段可以采用折中方式：

- 控制层返回 `Result`
- `result` 中放聚合后的 `JSONObject`

这样能减少字段映射成本，同时保持对方字段不变。

## Aggregation Model

最终返回建议不要只返回扁平化 `rows`，而是保留调用来源上下文，便于外部系统区分数据来源。

建议响应结构：

- `dateRange`
  - `startDate`
  - `endDate`
- `company`
- `items`
  - 每个元素代表一组查询结果
  - 包含：
    - `extendField3`
    - `taxCategoryName`
    - `statusType`
    - `statusName`
    - `sourceUrl`
    - `dateFieldStart`
    - `dateFieldEnd`
    - `raw` 或 `data`

其中 `data` 建议直接放解密后的原始 JSON 对象，不要再次二次裁剪。

## File Retention

本次需求明确：

- 不入库
- 允许保留一份解析后的 JSON 文件

因此建议：

- 每次接口调用生成一个汇总 JSON 文件
- 文件内容保存整个聚合响应
- 文件路径放在项目 `docs` 或可配置目录下的 `tax-sync/`

建议文件命名格式：

- `tax-sync-<company>-<yyyyMMdd-HHmmss>.json`

例如：

- `tax-sync-3206980081-20260409-143000.json`

文件写入失败不应影响主流程返回，但需要：

- 记录日志
- 在响应中附带 `fileSaved=false` 或 `filePath` 为空

## Persistence Constraint

本次明确不做数据库持久化，因此不新增：

- tax 主表
- tax 详情表
- 第三方记录表入库

也不复用：

- `tb_data_record`

原因：

- 当前需求目标是“实时获取并转发”
- 不是“沉淀本地业务数据”
- 入库会引入去重、重试、清理和查询语义，超出当前范围

## Concurrency And Safety

建议沿用现有按 `company` 做速率/互斥控制的思路，但单独为税单接口使用独立 key，避免与报关同步互相干扰。

建议：

- `taxSyncSpeedMap`
  - key: `tax:<company>`

避免：

- 复用当前 `getTbDataSync` 的 `cardSpeedMap` key 规则

因为税单接口是同步返回，和报关异步同步的时间跨度不同，混用会增加误判概率。

## Error Handling

错误处理按以下层级处理：

1. 单组请求失败
   - 不直接让整个接口失败
   - 该组结果记录错误信息
   - 继续跑剩余请求

2. 全部请求失败
   - 整体返回失败信息

3. 文件保存失败
   - 不影响主业务返回
   - 返回里注明未保存

4. 解密失败
   - 记录原始返回摘要
   - 返回该组失败说明

因此响应中建议包含：

- `success`
- `message`
- `items`
- `errors`

## Testing Strategy

实现阶段按 TDD 拆分：

1. 测日期窗口生成
2. 测 9 组请求参数构造
3. 测不同状态接口日期字段映射
4. 测 `extendField3` 三类循环
5. 测聚合响应结构
6. 测文件保存行为
7. 测单组失败不影响其他组

## Files Likely To Change

预计涉及：

- `RpaController.java`
- `IRpaService.java`
- `RpaServiceImpl.java`
- `common.java`

预计新增：

- 税单请求 DTO
- 税单响应 DTO 或聚合 VO
- 税单参数常量 / 枚举
- 税单文件保存辅助类或内部私有方法

## Recommendation

推荐按以下方式实现：

- 独立接口 `getTaxData`
- Service 内同步执行 9 组请求
- 复用现有解密逻辑
- 聚合后直接返回
- 同时落地一份 JSON 文件
- 不入库

这是当前需求下改动最小、接口语义最清晰、对现有报关同步侵入最小的方案。
