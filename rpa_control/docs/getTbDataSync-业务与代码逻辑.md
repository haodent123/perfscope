# `getTbDataSync` 业务与代码逻辑

## 1. 接口定位

- 控制层入口：`POST /rpa/getTbDataSync`
- 控制层方法：`RpaController#getTbDataSync`
- Service 方法：`RpaServiceImpl#getTbDataSync`
- 认证策略：当前在 `ShiroConfig` 中配置为 `anon`，可匿名访问

相关代码位置：

- `Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/demo/rpa/controller/RpaController.java`
- `Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/demo/rpa/service/impl/RpaServiceImpl.java`
- `Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/utils/common.java`

## 2. 这个接口是做什么的

`getTbDataSync` 的核心用途不是“查一条数据”，而是“发起一次单一窗口数据同步任务”。

它的行为分成两段：

1. 先根据时间范围和业务类型，去单一窗口估算本次需要同步的数据量 `total`
2. 如果 `total != 0`，再异步启动真正的明细同步，把数据写入本地库

所以，这个接口返回给前端/调用方的值，**本质上是待同步数量**，不是“同步完成后的结果”。

税单同步能力现已拆分为独立实时接口 `POST /rpa/getTaxData`：

1. 不复用 `getTbDataSync`
2. 直接返回聚合后的税单 JSON 结果
3. 同时在 `docs/tax-sync/` 落地一份解析后的 JSON 文件
4. 不写入数据库

## 3. 请求入参与语义

请求体使用 `CustomsDeclaration` 作为承载对象，`getTbDataSync` 主要使用这些字段：

| 字段 | 作用 |
| --- | --- |
| `type` | 同步类型，`1=报关`，`2=hezhu` |
| `company` | 当前使用哪套卡/哪家公司 cookie，同步互斥也按它控制 |
| `start_time` / `end_time` | 外部常用传参 |
| `startTime` / `endTime` | Service 内实际使用字段 |
| `etpsCategory` | 报关同步时传给单一窗口的企业类别 |
| `putrecName` | hezhu 查询条件 |
| `qryEntType` | hezhu 查询条件，企业类型 |
| `selTradeCode` | hezhu 查询条件，企业海关编码 |

代码里会先把：

- `start_time -> startTime`
- `end_time -> endTime`

做一次归一化。

## 4. 整体时序图

```mermaid
sequenceDiagram
    autonumber
    participant Client as 调用方
    participant Controller as RpaController
    participant Service as RpaServiceImpl
    participant SW as 单一窗口
    participant DB as 本地数据库
    participant Async as 异步线程

    Client->>Controller: POST /rpa/getTbDataSync(body)
    Controller->>Service: getTbDataSync(data)

    Service->>Service: 归一化时间参数
    Service->>Service: 校验 company 是否正在同步

    alt type = 1 报关
        loop 按时间段 × 出口/进口 × 是/否/保存
            Service->>SW: customQueryList(only_total=true)
            SW-->>Service: total/count
        end
    else type = 2 hezhu
        loop 按时间段 × 出口/进口
            Service->>SW: hezhuQueryList(only_total=true)
            SW-->>Service: total/count
        end
    end

    Service-->>Controller: total
    Controller-->>Client: Result(total)

    alt total != 0
        Service->>Async: CompletableFuture.runAsync(...)
        alt type = 1
            Async->>Service: getTbDataSyncDetailOne(data)
            loop 查询列表并逐条处理
                Async->>SW: customQueryList()
                SW-->>Async: rows
                Async->>DB: 查询 customs_declaration/customs_record
                alt 需要补详情
                    Async->>SW: customDetailQuery()
                    SW-->>Async: detail
                end
                Async->>SW: baoguanhuizhi()
                SW-->>Async: process
                Async->>DB: 保存/更新 customs_declaration
                Async->>DB: 保存/更新 customs_record
            end
        else type = 2
            Async->>Service: getTbDataSyncDetailTwo(data)
            Note over Async,Service: 当前主循环代码被整段注释，实际上没有完成明细落库
        end
    end
```

## 5. 控制层逻辑

`RpaController#getTbDataSync` 非常薄，只做三件事：

1. 接收 `@RequestBody CustomsDeclaration`
2. 调用 `rpaService.getTbDataSync(c)`
3. 把返回值塞进 `Result.result`

也就是说，真正的业务逻辑几乎全部都在 `RpaServiceImpl`。

## 6. 主方法 `getTbDataSync` 逻辑拆解

### 6.1 参数预处理

方法入口：

- `RpaServiceImpl#getTbDataSync(CustomsDeclaration data)`

处理顺序：

1. 读取 `type`
2. 把 `start_time/end_time` 写回 `startTime/endTime`
3. 校验时间范围不能为空
4. 用 `cardSpeedMap` 按 `company` 做同步中的互斥控制

这里有个细节问题：时间校验写成了

```java
if(oConvertUtils.isEmpty(data.getStartTime()) || oConvertUtils.isEmpty(data.getStartTime()))
```

实际上检查了两次 `startTime`，没有真正检查 `endTime`。正确意图应该是：

```java
startTime 为空 || endTime 为空
```

### 6.2 为什么要先算 `total`

主方法并不直接做大批量同步，而是先统计“本次有多少条可能要同步”。

这样做的效果是：

- 接口能很快返回
- 调用方可以拿到一个数量反馈
- 真正耗时的明细同步改成后台线程执行

## 7. `type = 1` 报关同步逻辑

### 7.1 统计阶段

报关统计阶段会构造 6 组查询条件：

1. 出口 + 是
2. 出口 + 否
3. 进口 + 是
4. 进口 + 否
5. 出口 + 保存
6. 进口 + 保存

其中：

- `是` 对应单一窗口查询里 `cusDecStatus=10`，也就是“结关”
- `否` 对应 `cusDecStatus` 为空，也就是未结关/非结关集合
- `保存` 对应 `cusDecStatus=1`

之后按时间段循环调用：

- `common.customQueryList(canshu)`
- 且带 `only_total=true`

累计规则是：

- 普通项累加
- `tableFlag="1"` 的“保存”项累减

也就是：

```text
total = (出口是 + 出口否 + 进口是 + 进口否) - (出口保存 + 进口保存)
```

业务意图可以理解为：  
统计真正需要同步的报关数据时，把“仅保存未申报”的单据扣掉。

### 7.2 明细同步阶段

如果 `total != 0`，异步进入：

- `getTbDataSyncDetailOne(data)`

这个方法才是真正的“落库逻辑”。

#### 7.2.1 取列表

它按时间段、按四组组合查询完整列表：

1. 出口 + 是
2. 出口 + 否
3. 进口 + 是
4. 进口 + 否

对应调用：

- `common.customQueryList(canshu)`，这次不带 `only_total`

#### 7.2.2 过滤无效数据

每条列表数据会先过滤：

- `cusDecStatus = 1`，即“保存”
- `entryId` 为空

这两类不会继续同步。

#### 7.2.3 查本地主表和详情表

本地用两张表承载：

- 主表：`customs_declaration`
- 详情表：`customs_record`

匹配规则：

- 用 `entryId` 查主表
- 用 `customs_declaration_id` 查详情表

如果本地已存在，且 `statusName` 与当前列表状态名完全一致，则直接跳过，不做后续处理。

#### 7.2.4 什么情况下强制补拉详情

代码里的 `must` 条件如下：

- 本地主表不存在
- 本地详情不存在
- 本地状态是 `0`，而当前单一窗口状态是 `10`
- 本地状态是 `2`，且状态名是 `退单`

满足这些条件时，会重新拉详情。

#### 7.2.5 拉单一窗口详情

详情同步流程：

1. 从 `sys_cookie` 读取 `type=19`，作为详情接口 URL
2. 调 `common.customDetailQuery(...)`
3. 再从 `sys_cookie` 读取 `type=18` 作为解密 key
4. 用 `common.nodeParse("MuData_KXC_COMMON", ...)` 解密
5. 从结果里取 `preDecHeadVo`
6. 存到 `customs_record.content`

如果第一次没拿到 `result`，会再重试一次。再失败就发邮件告警，然后跳过该条。

#### 7.2.6 拉报关回执 process

当状态发生变化，或者刚刚做了强制补详情时，代码会再调用：

- `common.baoguanhuizhi(...)`

拿到回执流程后写入：

- `content.process`

如果回执中包含：

- `口岸检查`
- `目的地检查`

还会调用：

- `common.sendInspection(...)`

把检查信息回写主表，并触发外部平台通知。

#### 7.2.7 主表状态更新规则

同步结束前会统一更新主表状态：

- `cusDecStatus != 10` -> `status = 0`
- `cusDecStatus == 10` -> `status = 1`
- `cusDecStatus in (8, 6)`，即删单/退单 -> 也直接记为结束态，并把 `updateBy = 0`

此外 `actionTime` 也会更新：

- 已结关：直接写当前时间
- 未结关：如果已有值，就在原值上加 1 秒

这里的意图看起来是让未结关数据在后续排序/轮询中继续有变化。

## 8. `type = 2` hezhu 同步逻辑

### 8.1 统计阶段

`type=2` 时，会按时间段查询两组：

1. 出口 `impExpMarkCd = E`
2. 进口 `impExpMarkCd = I`

底层调用：

- `common.hezhuQueryList(canshu)`

查询时会把：

- `putrecName`
- `qryEntType`
- `selTradeCode`

一起传给单一窗口接口。

### 8.2 明细阶段现状

理论上，`total != 0` 后会异步调用：

- `getTbDataSyncDetailTwo(data)`

但是这个方法里的核心同步主循环目前整段被注释掉了。  
也就是说：

- 统计能跑
- 异步任务也会启动
- 但真正的 hezhu 明细落库逻辑现在基本没有执行

所以当前 `type=2` 更像是“能算数量，但同步未完成的半成品实现”。

## 9. 落库对象与数据流

### 9.1 报关主表 `customs_declaration`

主表保存的是列表层面的摘要字段，例如：

- `cusCiqNo`
- `entryId`
- `cname`
- `ccode`
- `billNo`
- `ieDate`
- `cddeName`
- `contrNo`
- `goodsNum`
- `trafName`
- `cusVoNo`
- `statusName`
- `chFlagName`
- `agentName`
- `cusIeFlagName`
- `customMasterName`
- `portName`
- `contaCount`
- `ddate`
- `status`
- `actionTime`

### 9.2 报关详情表 `customs_record`

详情表非常轻：

- `customsDeclarationId`
- `content`

其中 `content` 存的是一个 JSON 字符串，主要来自单一窗口详情解析结果 `preDecHeadVo`，后续还会追加：

- `cusDecStatus`
- `cusDecStatusName`
- `process`

## 10. 关键依赖方法

### 10.1 `common.customQueryList`

作用：

- 查报关列表
- 支持分页递归拉全量
- 支持 `only_total=true` 只返回总数

它会根据：

- `cusIEFlag`
- `tableFlag`
- `start_time`
- `end_time`
- `etps_category`

拼单一窗口查询 URL。

### 10.2 `common.customDetailQuery`

作用：

- 根据 `cusCiqNo + encryptString + url` 查询报关详情

### 10.3 `common.baoguanhuizhi`

作用：

- 查询报关回执/过程流转

### 10.4 `common.sendInspection`

作用：

- 从回执列表中识别 `口岸检查/目的地检查`
- 回写到 `customs_declaration.inspection`
- 向外部平台发送检查通知

### 10.5 `common.hezhuQueryList`

作用：

- 查询 hezhu 列表
- 支持 `only_total=true`

## 11. 当前代码里的几个关键问题

### 11.1 时间参数校验有 bug

主方法校验把 `startTime` 写了两次，没有真正检查 `endTime`。

影响：

- 可能传了开始时间、没传结束时间，也不会被正确拦截

### 11.2 同步互斥有时间窗口问题

`getTbDataSync` 主方法在 `finally` 里会先 `cardSpeedMap.remove(company)`，然后才启动异步线程；而异步线程开始时又会重新 `put(company)`。

这中间存在一个短暂窗口：

- 主线程已释放锁
- 异步线程还没重新占住锁

如果此时来了第二个请求，可能会再次发起同步，造成并发任务重叠。

### 11.3 `type=2` 明细同步未真正实现

`getTbDataSyncDetailTwo` 主循环整段注释，当前只有壳。

### 11.4 返回值语义容易误解

接口直接返回 `total`，但很多人会误以为这是“同步完成条数”。  
实际上它只是：

- 预估待同步数量
- 真正同步在后台异步执行

如果调用方不知道这一点，很容易误判接口行为。

## 12. 一句话总结

`getTbDataSync` 是一个“按时间范围发起单一窗口数据同步”的入口：

- `type=1` 报关：实现是完整的，先统计数量，再异步拉列表、补详情、补回执并落库
- `type=2` hezhu：目前只完成了统计，总体同步明细逻辑还没有真正启用

对于报关场景，它同步的是：

- 单一窗口报关列表
- 单一窗口报关详情
- 单一窗口报关回执/检查流程

并分别落到：

- `customs_declaration`
- `customs_record`

## 13. 源码定位

- 控制层入口：`Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/demo/rpa/controller/RpaController.java`
- Service 主入口：`Rpa_Server/jeecg-boot-master/jeecg-module-demo/src/main/java/org/jeecg/modules/demo/rpa/service/impl/RpaServiceImpl.java`
- 报关明细同步：`RpaServiceImpl#getTbDataSyncDetailOne`
- hezhu 明细同步：`RpaServiceImpl#getTbDataSyncDetailTwo`
- 报关列表查询：`common#customQueryList`
- 报关详情查询：`common#customDetailQuery`
- 报关回执查询：`common#baoguanhuizhi`
- hezhu 列表查询：`common#hezhuQueryList`
