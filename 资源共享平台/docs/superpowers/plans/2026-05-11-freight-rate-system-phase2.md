# 运价智能分析与报价系统 — 第2期：上分析 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 实现三维度/四维度运价趋势分析看板，包括后端趋势查询接口和前端 ECharts 图表页。

**Architecture:** 后端提供 `/freight/analysis/trend3`（市场指数时间序列）和 `/freight/analysis/trend4`（市场线+历史报价打点）两个接口；前端 `TrendAnalysis.vue` 使用 ECharts 5 渲染双图表，按 `transport_type` Tab 切换集装箱/干散货视图。

**Tech Stack:** Spring Boot 3.5.5, MyBatis-Plus, ECharts 5, Vue 3 + Ant Design Vue 4

---

## 依赖前提

- 第1期已完成（数据库表、基础 CRUD、枚举、采集框架）
- `freight_index` 表中已有数据（可通过 Excel 导入或手工录入）
- `freight_quote_history` 表中已有历史报价数据

---

## 文件结构总览

### 后端（Java）

```
org.jeecg.modules.freight
├── controller/
│   └── FreightAnalysisController.java       # 新增：趋势分析接口
├── service/
│   └── IFreightAnalysisService.java         # 新增：分析服务接口
├── service/impl/
│   └── FreightAnalysisServiceImpl.java      # 新增：分析服务实现
├── vo/
│   ├── FreightTrend3VO.java                 # 三维度趋势数据体
│   └── FreightTrend4VO.java                 # 四维度趋势数据体
└── dto/
    └── TrendQueryDTO.java                   # 查询条件DTO
```

### 前端（Vue）

```
src/views/freight/analysis/
└── TrendAnalysis.vue                        # 修改：替换骨架为完整图表页
```

---

## Task 1: 查询条件 DTO 和趋势数据 VO

**Files:**
- Create: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/dto/TrendQueryDTO.java`
- Create: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/vo/FreightTrend3VO.java`
- Create: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/vo/FreightTrend4VO.java`

- [ ] **Step 1: TrendQueryDTO.java**

```java
package org.jeecg.modules.freight.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

@Data
public class TrendQueryDTO {
    private String transportType;   // CONTAINER / BULK
    private String routeCode;       // 航线代码
    private String portFrom;        // 启运港
    private String portTo;          // 目的港

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date periodStart;       // 周期起

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date periodEnd;         // 周期止
}
```

- [ ] **Step 2: FreightTrend3VO.java**

```java
package org.jeecg.modules.freight.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

@Data
public class FreightTrend3VO {
    private Date indexDate;         // 日期
    private String indexName;       // 指数名称（SCFI/CCFI/NCFI/BDI）
    private BigDecimal indexValue;  // 指数值
}
```

- [ ] **Step 3: FreightTrend4VO.java**

```java
package org.jeecg.modules.freight.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

@Data
public class FreightTrend4VO {
    // 市场趋势线
    private List<MarketPoint> marketLine;
    // 成本价打点
    private List<QuotePoint> costPoints;
    // 中标价打点
    private List<QuotePoint> winPoints;
    // 未中标打点
    private List<QuotePoint> losePoints;

    @Data
    public static class MarketPoint {
        private Date date;
        private BigDecimal value;
        private String indexName;
    }

    @Data
    public static class QuotePoint {
        private Date date;
        private BigDecimal value;
        private String customerName;
    }
}
```

- [ ] **Step 4: Commit**

```bash
git add jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/dto/
git add jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/vo/
git commit -m "feat(freight): add trend query DTO and VO for analysis"
```

---

## Task 2: 三维度趋势 Service 和 Controller

**Files:**
- Create: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/service/IFreightAnalysisService.java`
- Create: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/service/impl/FreightAnalysisServiceImpl.java`
- Create: `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/controller/FreightAnalysisController.java`

- [ ] **Step 1: IFreightAnalysisService.java**

```java
package org.jeecg.modules.freight.service;

import org.jeecg.modules.freight.dto.TrendQueryDTO;
import org.jeecg.modules.freight.vo.FreightTrend3VO;
import org.jeecg.modules.freight.vo.FreightTrend4VO;

import java.util.List;

public interface IFreightAnalysisService {
    List<FreightTrend3VO> queryTrend3(TrendQueryDTO query);
    FreightTrend4VO queryTrend4(TrendQueryDTO query);
}
```

- [ ] **Step 2: FreightAnalysisServiceImpl.java**

```java
package org.jeecg.modules.freight.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.freight.dto.TrendQueryDTO;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.jeecg.modules.freight.entity.FreightQuoteHistory;
import org.jeecg.modules.freight.mapper.FreightIndexMapper;
import org.jeecg.modules.freight.mapper.FreightQuoteHistoryMapper;
import org.jeecg.modules.freight.service.IFreightAnalysisService;
import org.jeecg.modules.freight.vo.FreightTrend3VO;
import org.jeecg.modules.freight.vo.FreightTrend4VO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class FreightAnalysisServiceImpl implements IFreightAnalysisService {

    @Autowired
    private FreightIndexMapper indexMapper;

    @Autowired
    private FreightQuoteHistoryMapper quoteMapper;

    @Override
    public List<FreightTrend3VO> queryTrend3(TrendQueryDTO query) {
        LambdaQueryWrapper<FreightIndex> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(query.getTransportType())) {
            wrapper.eq(FreightIndex::getTransportType, query.getTransportType());
        }
        if (StringUtils.hasText(query.getRouteCode())) {
            wrapper.eq(FreightIndex::getRouteCode, query.getRouteCode());
        }
        if (query.getPeriodStart() != null) {
            wrapper.ge(FreightIndex::getIndexDate, query.getPeriodStart());
        }
        if (query.getPeriodEnd() != null) {
            wrapper.le(FreightIndex::getIndexDate, query.getPeriodEnd());
        }

        wrapper.orderByAsc(FreightIndex::getIndexDate);
        List<FreightIndex> list = indexMapper.selectList(wrapper);

        return list.stream().map(item -> {
            FreightTrend3VO vo = new FreightTrend3VO();
            vo.setIndexDate(item.getIndexDate());
            vo.setIndexName(item.getIndexName());
            vo.setIndexValue(item.getIndexValue());
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public FreightTrend4VO queryTrend4(TrendQueryDTO query) {
        FreightTrend4VO result = new FreightTrend4VO();

        // 1. 市场趋势线（同trend3）
        List<FreightTrend3VO> trend3 = queryTrend3(query);
        result.setMarketLine(trend3.stream().map(item -> {
            FreightTrend4VO.MarketPoint p = new FreightTrend4VO.MarketPoint();
            p.setDate(item.getIndexDate());
            p.setValue(item.getIndexValue());
            p.setIndexName(item.getIndexName());
            return p;
        }).collect(Collectors.toList()));

        // 2. 历史报价打点
        LambdaQueryWrapper<FreightQuoteHistory> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getTransportType())) {
            wrapper.eq(FreightQuoteHistory::getTransportType, query.getTransportType());
        }
        if (StringUtils.hasText(query.getRouteCode())) {
            wrapper.eq(FreightQuoteHistory::getRouteCode, query.getRouteCode());
        }
        if (query.getPeriodStart() != null) {
            wrapper.ge(FreightQuoteHistory::getPeriodStart, query.getPeriodStart());
        }
        if (query.getPeriodEnd() != null) {
            wrapper.le(FreightQuoteHistory::getPeriodEnd, query.getPeriodEnd());
        }

        List<FreightQuoteHistory> quotes = quoteMapper.selectList(wrapper);

        List<FreightTrend4VO.QuotePoint> costPoints = new ArrayList<>();
        List<FreightTrend4VO.QuotePoint> winPoints = new ArrayList<>();
        List<FreightTrend4VO.QuotePoint> losePoints = new ArrayList<>();

        for (FreightQuoteHistory q : quotes) {
            // 成本价打点
            if (q.getCostPrice() != null) {
                FreightTrend4VO.QuotePoint p = new FreightTrend4VO.QuotePoint();
                p.setDate(q.getBidDate());
                p.setValue(q.getCostPrice());
                p.setCustomerName(q.getCustomerName());
                costPoints.add(p);
            }

            // 报价打点（按中标结果分类）
            if (q.getQuotePrice() != null) {
                FreightTrend4VO.QuotePoint p = new FreightTrend4VO.QuotePoint();
                p.setDate(q.getBidDate());
                p.setValue(q.getQuotePrice());
                p.setCustomerName(q.getCustomerName());
                if (q.getBidResult() != null && q.getBidResult() == 1) {
                    winPoints.add(p);
                } else {
                    losePoints.add(p);
                }
            }
        }

        result.setCostPoints(costPoints);
        result.setWinPoints(winPoints);
        result.setLosePoints(losePoints);

        return result;
    }
}
```

- [ ] **Step 3: FreightAnalysisController.java**

```java
package org.jeecg.modules.freight.controller;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.modules.freight.dto.TrendQueryDTO;
import org.jeecg.modules.freight.service.IFreightAnalysisService;
import org.jeecg.modules.freight.vo.FreightTrend3VO;
import org.jeecg.modules.freight.vo.FreightTrend4VO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import org.apache.shiro.authz.annotation.RequiresPermissions;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/freight/analysis")
public class FreightAnalysisController {

    @Autowired
    private IFreightAnalysisService analysisService;

    @AutoLog(value = "运价管理-三维度趋势查询")
    @GetMapping("/trend3")
    @RequiresPermissions("freight:analysis:trend3")
    public Result<List<FreightTrend3VO>> trend3(TrendQueryDTO query) {
        List<FreightTrend3VO> list = analysisService.queryTrend3(query);
        return Result.OK(list);
    }

    @AutoLog(value = "运价管理-四维度趋势查询")
    @GetMapping("/trend4")
    @RequiresPermissions("freight:analysis:trend4")
    public Result<FreightTrend4VO> trend4(TrendQueryDTO query) {
        FreightTrend4VO vo = analysisService.queryTrend4(query);
        return Result.OK(vo);
    }
}
```

- [ ] **Step 4: Compile**

Run: `cd F:/workspace/资源共享平台/jeecg-boot && export JAVA_HOME="/c/Program Files/Java/jdk-21.0.10" && export PATH="$JAVA_HOME/bin:$PATH" && mvn clean compile -pl jeecg-boot-module/jeecg-module-freight -am`

Expected: BUILD SUCCESS

- [ ] **Step 5: Commit**

```bash
git add jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/java/org/jeecg/modules/freight/
git commit -m "feat(freight): add trend3 and trend4 analysis APIs"
```

---

## Task 3: 前端分析看板页（ECharts 图表）

**Files:**
- Modify: `jeecgboot-vue3/src/views/freight/analysis/TrendAnalysis.vue`

- [ ] **Step 1: 替换骨架页面为完整图表页**

```vue
<template>
  <div>
    <PageWrapper title="运价趋势分析">
      <a-card>
        <!-- 筛选条件 -->
        <a-form layout="inline" :model="queryParam">
          <a-form-item label="业务类型">
            <j-dict-select-tag v-model:value="queryParam.transportType" dictCode="transport_type" placeholder="请选择" />
          </a-form-item>
          <a-form-item label="航线">
            <a-input v-model:value="queryParam.routeCode" placeholder="航线代码" />
          </a-form-item>
          <a-form-item label="周期起">
            <a-date-picker v-model:value="queryParam.periodStart" format="YYYY-MM-DD" />
          </a-form-item>
          <a-form-item label="周期止">
            <a-date-picker v-model:value="queryParam.periodEnd" format="YYYY-MM-DD" />
          </a-form-item>
          <a-form-item>
            <a-button type="primary" @click="loadData">查询</a-button>
            <a-button @click="resetQuery">重置</a-button>
          </a-form-item>
        </a-form>

        <!-- 三维度趋势图 -->
        <a-divider>三维度运价趋势（市场指数）</a-divider>
        <div ref="chart3Ref" style="width: 100%; height: 400px;"></div>

        <!-- 四维度趋势图 -->
        <a-divider>四维度运价趋势（市场指数 + 历史报价打点）</a-divider>
        <div ref="chart4Ref" style="width: 100%; height: 400px;"></div>
      </a-card>
    </PageWrapper>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, nextTick } from 'vue';
import { PageWrapper } from '/@/components/Page';
import { useECharts } from '/@/hooks/web/useECharts';
import { defHttp } from '/@/utils/http/axios';
import dayjs from 'dayjs';

const chart3Ref = ref<HTMLDivElement | null>(null);
const chart4Ref = ref<HTMLDivElement | null>(null);

const { setOptions: setChart3 } = useECharts(chart3Ref);
const { setOptions: setChart4 } = useECharts(chart4Ref);

const queryParam = ref({
  transportType: 'CONTAINER',
  routeCode: '',
  periodStart: null,
  periodEnd: null,
});

const loadData = async () => {
  const params: any = { ...queryParam.value };
  if (params.periodStart) {
    params.periodStart = dayjs(params.periodStart).format('YYYY-MM-DD');
  }
  if (params.periodEnd) {
    params.periodEnd = dayjs(params.periodEnd).format('YYYY-MM-DD');
  }

  try {
    const [trend3Res, trend4Res] = await Promise.all([
      defHttp.get({ url: '/freight/analysis/trend3', params }),
      defHttp.get({ url: '/freight/analysis/trend4', params }),
    ]);

    renderChart3(trend3Res);
    renderChart4(trend4Res);
  } catch (error) {
    console.error('加载趋势数据失败', error);
  }
};

const renderChart3 = (data: any[]) => {
  if (!data || data.length === 0) {
    setChart3({ title: { text: '暂无数据', left: 'center' } });
    return;
  }

  const dates = data.map((item: any) => item.indexDate);
  const seriesMap: Record<string, number[]> = {};

  data.forEach((item: any) => {
    if (!seriesMap[item.indexName]) {
      seriesMap[item.indexName] = [];
    }
    seriesMap[item.indexName].push(item.indexValue);
  });

  const series = Object.keys(seriesMap).map((name) => ({
    name,
    type: 'line',
    data: seriesMap[name],
    smooth: true,
  }));

  setChart3({
    tooltip: { trigger: 'axis' },
    legend: { data: Object.keys(seriesMap) },
    xAxis: { type: 'category', data: dates },
    yAxis: { type: 'value', name: '指数值' },
    series,
  });
};

const renderChart4 = (data: any) => {
  if (!data) {
    setChart4({ title: { text: '暂无数据', left: 'center' } });
    return;
  }

  const marketLine = data.marketLine || [];
  const costPoints = data.costPoints || [];
  const winPoints = data.winPoints || [];
  const losePoints = data.losePoints || [];

  const allDates = [...new Set(marketLine.map((item: any) => item.date))].sort();

  const series: any[] = [];

  // 市场指数线
  const indexNames = [...new Set(marketLine.map((item: any) => item.indexName))];
  indexNames.forEach((name) => {
    const items = marketLine.filter((item: any) => item.indexName === name);
    const dataMap = new Map(items.map((item: any) => [item.date, item.value]));
    series.push({
      name: name as string,
      type: 'line',
      data: allDates.map((date) => dataMap.get(date) || '-'),
      smooth: true,
    });
  });

  // 成本价散点
  if (costPoints.length > 0) {
    series.push({
      name: '成本价',
      type: 'scatter',
      symbol: 'circle',
      data: costPoints.map((item: any) => [item.date, item.value]),
    });
  }

  // 中标价散点
  if (winPoints.length > 0) {
    series.push({
      name: '中标价',
      type: 'scatter',
      symbol: 'triangle',
      itemStyle: { color: '#52c41a' },
      data: winPoints.map((item: any) => [item.date, item.value]),
    });
  }

  // 未中标散点
  if (losePoints.length > 0) {
    series.push({
      name: '未中标',
      type: 'scatter',
      symbol: 'diamond',
      itemStyle: { color: '#ff4d4f' },
      data: losePoints.map((item: any) => [item.date, item.value]),
    });
  }

  setChart4({
    tooltip: { trigger: 'axis' },
    legend: { data: series.map((s) => s.name) },
    xAxis: { type: 'category', data: allDates },
    yAxis: { type: 'value', name: '运价 (USD)' },
    series,
  });
};

const resetQuery = () => {
  queryParam.value = {
    transportType: 'CONTAINER',
    routeCode: '',
    periodStart: null,
    periodEnd: null,
  };
  loadData();
};

onMounted(() => {
  nextTick(() => {
    loadData();
  });
});
</script>
```

- [ ] **Step 2: 编译检查**

Run: `cd F:/workspace/资源共享平台/jeecgboot-vue3 && pnpm build 2>&1 | tail -20`

Expected: build successfully

- [ ] **Step 3: Commit**

```bash
git add jeecgboot-vue3/src/views/freight/analysis/TrendAnalysis.vue
git commit -m "feat(freight): implement trend analysis dashboard with ECharts"
```

---

## Task 4: 添加数据字典（transport_type）

**Files:**
- 需要在 JeecgBoot 后台添加数据字典 `transport_type`

- [ ] **Step 1: 在数据库中插入字典（如果后台无法直接操作）**

```sql
-- 字典类型
INSERT INTO sys_dict (id, dict_name, dict_code, description, del_flag, create_time)
VALUES ('20240511010', '运输类型', 'transport_type', '集装箱/干散货', 0, NOW())
ON DUPLICATE KEY UPDATE dict_name = '运输类型';

-- 字典项
INSERT INTO sys_dict_item (id, dict_id, item_text, item_value, description, sort_order, del_flag, status)
VALUES
('20240511011', '20240511010', '集装箱', 'CONTAINER', '集装箱海运', 1, 0, '1'),
('20240511012', '20240511010', '干散货', 'BULK', '干散货海运', 2, 0, '1')
ON DUPLICATE KEY UPDATE item_text = VALUES(item_text);
```

- [ ] **Step 2: 验证字典**

登录 JeecgBoot 后台，确认 "运输类型" 字典已存在。

---

## Task 5: 后端启动 + Swagger 验证

- [ ] **Step 1: 启动后端**

Run: `cd F:/workspace/资源共享平台/jeecg-boot/jeecg-module-system/jeecg-system-start && export JAVA_HOME="/c/Program Files/Java/jdk-21.0.10" && export PATH="$JAVA_HOME/bin:$PATH" && mvn spring-boot:run`

- [ ] **Step 2: 验证 Swagger 接口**

打开浏览器访问 `http://localhost:8080/jeecg-boot/doc.html`

Expected: 能看到 `FreightAnalysisController` 下的两个接口：
- GET /freight/analysis/trend3
- GET /freight/analysis/trend4

- [ ] **Step 3: Commit（如果一切正常）**

```bash
git commit --allow-empty -m "chore(freight): phase 2 analysis verification passed"
```

---

## Self-Review Checklist

### 1. Spec Coverage

| Spec 需求 | 对应 Task |
|---|---|
| 三维度趋势接口 | Task 2 |
| 四维度趋势接口（市场线+历史报价打点） | Task 2 |
| ECharts 图表页 | Task 3 |
| 按 transport_type 筛选 | Task 2 (DTO) + Task 3 (前端筛选) |

### 2. Placeholder Scan

- [ ] 无 "TBD" / "TODO"
- [ ] 无 "implement later"
- [ ] 每个步骤都有完整代码

### 3. 前后端一致性

- [ ] `/freight/analysis/trend3` 和 `/freight/analysis/trend4` 路径前后端一致
- [ ] `FreightTrend4VO` 的数据结构与前端 `renderChart4` 匹配

---

*计划版本: v1.0*  
*对应设计文档: docs/superpowers/specs/2026-05-11-运价智能分析与报价系统-design.md*  
*生成日期: 2026-05-11*
