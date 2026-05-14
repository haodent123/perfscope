# 运价趋势分析页面改版设计

## 背景

当前运价趋势分析页面的查询条件使用手动输入框（航线代码、启运港、目的港），且图表存在日期轴重复展示的问题。本次改版将查询条件改为下拉框联动模式，并修复图表渲染问题。

## 目标

1. 查询区去除启运港、目的港输入框，新增"出口区域"下拉框
2. 航线代码改为下拉框，与出口区域联动过滤
3. 下拉框数据来源：`freight_index_route_mapping` 表
4. 修复趋势图日期轴重复问题
5. 默认展示各指数综合指数；传入出口区域时展示该区域下所有航线

## 前端改动

### TrendAnalysis.vue

**查询区调整：**

| 字段 | 变更 | 说明 |
|------|------|------|
| 航线 | 输入框 → 下拉框 | `a-select`，展示格式：`index_route_code + ' ' + index_route_name`，value 传 `index_route_code` |
| 启运港 | **删除** | 不再使用 |
| 目的港 | **删除** | 不再使用 |
| 出口区域 | **新增** | `a-select`，allowClear，placeholder="请选择出口区域" |
| 周期起/止 | 不变 | 日期范围选择 |

**联动逻辑：**
- 页面加载时：先加载出口区域列表，默认选中空（展示综合指数）
- 选择出口区域后：航线下拉框自动加载该区域下的航线列表，航线默认选中空
- 清空出口区域后：航线下拉框清空，恢复展示综合指数

**图表渲染修复（chart3）：**

当前 `renderChart3` 直接使用 `data.map` 生成日期数组，导致同一日期重复出现，且 series 数据与日期轴错位。

修复后逻辑：
1. 先对全部数据的日期去重排序，生成统一的 X 轴日期数组
2. 每个 series 按日期对齐，缺失日期填充 `'-'`
3. series 名称仍使用 `indexName`（SCFI、CCFI 等）

**图表渲染修复（chart4）：**

`renderChart4` 中的市场指数线存在同样的日期错位问题，使用相同方式修复。

### analysis.ts

`TrendQueryParams` 接口调整：
- 删除 `portFrom`、`portTo`
- 新增 `areaTo?: string`
- `routeCode` 保留

新增 API 调用：
```typescript
export const getAreaToList = () => {
  return defHttp.get({ url: '/freight/indexRouteMapping/areaToList' });
};

export const getRoutesByAreaTo = (areaTo: string) => {
  return defHttp.get({ url: '/freight/indexRouteMapping/listByAreaTo', params: { areaTo } });
};
```

## 后端改动

### TrendQueryDTO

```java
@Data
public class TrendQueryDTO {
    private String transportType;
    private String routeCode;
    // 删除 portFrom、portTo
    private String areaTo;        // 新增：出口区域

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date periodStart;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date periodEnd;
}
```

### FreightAnalysisController

修改 `trend3()` 和 `trend4()` 的查询逻辑：

```java
boolean hasRouteFilter = query.getRouteCode() != null && !query.getRouteCode().trim().isEmpty();
boolean hasAreaFilter = query.getAreaTo() != null && !query.getAreaTo().trim().isEmpty();

if (hasRouteFilter) {
    wrapper.eq("index_code", query.getRouteCode());
} else if (hasAreaFilter) {
    wrapper.eq("area_to", query.getAreaTo());
} else {
    // 默认展示各指数综合指数
    wrapper.apply("index_code like '%-T'");
}
```

**注意**：当按 `areaTo` 查询时，`freight_index` 表中综合指数的 `area_to` 为 NULL，因此不会混入综合指数数据。

### FreightIndexRouteMappingController（新增接口）

在现有 `FreightIndexRouteMappingController` 中新增两个方法：

```java
@GetMapping("/areaToList")
public Result<List<String>> areaToList() {
    List<String> list = routeMappingService.selectDistinctAreaTo();
    return Result.ok(list);
}

@GetMapping("/listByAreaTo")
public Result<List<FreightIndexRouteMapping>> listByAreaTo(@RequestParam String areaTo) {
    List<FreightIndexRouteMapping> list = routeMappingService.list(
        new QueryWrapper<FreightIndexRouteMapping>()
            .eq("area_to", areaTo)
            .orderByAsc("index_name", "index_route_code")
    );
    return Result.ok(list);
}
```

### IFreightIndexRouteMappingService / FreightIndexRouteMappingServiceImpl

新增方法：
```java
List<String> selectDistinctAreaTo();
```

实现：
```java
@Override
public List<String> selectDistinctAreaTo() {
    return baseMapper.selectObjs(
        new QueryWrapper<FreightIndexRouteMapping>()
            .select("DISTINCT area_to")
            .isNotNull("area_to")
            .orderByAsc("area_to")
    ).stream()
     .map(Object::toString)
     .collect(Collectors.toList());
}
```

## 数据流

```
页面加载
  → 调用 getAreaToList() 加载出口区域下拉框
  → 默认空选 → 调用 getTrend3/Trend4({}) → 后端返回综合指数数据

用户选择出口区域
  → 调用 getRoutesByAreaTo(areaTo) 加载航线下拉框
  → 用户可选具体航线或留空
  → 点击查询 → 调用 getTrend3/Trend4({ areaTo, routeCode })
    → 有 routeCode：后端 eq("index_code")
    → 无 routeCode 有 areaTo：后端 eq("area_to")
    → 都无：后端 apply("index_code like '%-T'")
```

## 关键决策

1. **航线 series 名称**：仍使用 `indexName`（SCFI/CCFI/NCFI/FBX）。同一区域下不同指数到该区域的航线各成一条线，便于横向对比。
2. **综合指数排除**：按 `areaTo` 查询时，综合指数的 `area_to` 为 NULL，自然被排除，无需额外过滤。
3. **日期对齐**：X 轴取所有数据的日期并集，每个 series 按日期补 `'-'`，避免错位。
4. **干散货 TAB**：当前 mapping 表无干散货数据，切换干散货 TAB 后区域/航线下拉框为空，保持现状即可。

## 影响范围

| 文件 | 变更类型 |
|------|---------|
| `jeecgboot-vue3/src/views/freight/analysis/TrendAnalysis.vue` | 修改 |
| `jeecgboot-vue3/src/api/freight/analysis.ts` | 修改 |
| `jeecg-boot/.../dto/TrendQueryDTO.java` | 修改 |
| `jeecg-boot/.../controller/FreightAnalysisController.java` | 修改 |
| `jeecg-boot/.../service/IFreightIndexRouteMappingService.java` | 修改 |
| `jeecg-boot/.../service/impl/FreightIndexRouteMappingServiceImpl.java` | 修改 |
| `jeecg-boot/.../controller/FreightIndexRouteMappingController.java` | 修改 |
