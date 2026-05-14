<template>
  <div>
    <PageWrapper title="运价趋势分析">
      <a-card>
        <!-- 筛选条件 -->
        <a-form layout="inline" :model="queryParam">
          <a-form-item label="出口区域">
            <a-select
              v-model:value="queryParam.areaTo"
              placeholder="请选择出口区域"
              allowClear
              style="width: 160px"
              @change="onAreaToChange"
            >
              <a-select-option v-for="area in areaToOptions" :key="area" :value="area">
                {{ area }}
              </a-select-option>
            </a-select>
          </a-form-item>
          <a-form-item label="航线">
            <a-select
              v-model:value="queryParam.routeCode"
              placeholder="请选择航线"
              allowClear
              style="width: 220px"
              :disabled="!queryParam.areaTo"
            >
              <a-select-option v-for="route in routeOptions" :key="route.indexRouteCode" :value="route.indexRouteCode">
                {{ route.indexRouteCode }} {{ route.indexRouteName }}
              </a-select-option>
            </a-select>
          </a-form-item>
          <a-form-item label="周期起">
            <a-date-picker v-model:value="queryParam.periodStart" format="YYYY-MM-DD" />
          </a-form-item>
          <a-form-item label="周期止">
            <a-date-picker v-model:value="queryParam.periodEnd" format="YYYY-MM-DD" />
          </a-form-item>
          <a-form-item>
            <a-button type="primary" @click="loadData" :loading="loading">查询</a-button>
            <a-button @click="resetQuery">重置</a-button>
          </a-form-item>
        </a-form>

        <a-tabs v-model:activeKey="activeKey" @change="onTabChange">
          <a-tab-pane key="CONTAINER" tab="集装箱"></a-tab-pane>
          <a-tab-pane key="BULK" tab="干散货"></a-tab-pane>
        </a-tabs>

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
import { ref, onMounted, nextTick, watch } from 'vue';
import { PageWrapper } from '/@/components/Page';
import { useECharts } from '/@/hooks/web/useECharts';
import { getTrend3, getTrend4, getAreaToList, getRoutesByAreaTo } from '/@/api/freight/analysis';
import dayjs from 'dayjs';

const chart3Ref = ref<HTMLDivElement | null>(null);
const chart4Ref = ref<HTMLDivElement | null>(null);

const { setOptions: setChart3 } = useECharts(chart3Ref);
const { setOptions: setChart4 } = useECharts(chart4Ref);

const activeKey = ref('CONTAINER');
const loading = ref(false);
const areaToOptions = ref<string[]>([]);
const routeOptions = ref<any[]>([]);

const queryParam = ref({
  transportType: 'CONTAINER',
  routeCode: undefined as string | undefined,
  areaTo: undefined as string | undefined,
  periodStart: null as any,
  periodEnd: null as any,
});

const loadAreaToOptions = async () => {
  try {
    const res = await getAreaToList();
    areaToOptions.value = res || [];
  } catch (error) {
    console.error('加载出口区域失败', error);
  }
};

const onAreaToChange = async (areaTo: string) => {
  queryParam.value.routeCode = undefined;
  routeOptions.value = [];
  if (areaTo) {
    try {
      const res = await getRoutesByAreaTo(areaTo);
      routeOptions.value = res || [];
    } catch (error) {
      console.error('加载航线列表失败', error);
    }
  }
};

const loadData = async () => {
  loading.value = true;
  try {
    const params: any = {
      transportType: queryParam.value.transportType,
      routeCode: queryParam.value.routeCode,
      areaTo: queryParam.value.areaTo,
    };
    if (queryParam.value.periodStart) {
      params.periodStart = dayjs(queryParam.value.periodStart).format('YYYY-MM-DD');
    }
    if (queryParam.value.periodEnd) {
      params.periodEnd = dayjs(queryParam.value.periodEnd).format('YYYY-MM-DD');
    }

    const [trend3Res, trend4Res] = await Promise.all([
      getTrend3(params),
      getTrend4(params),
    ]);

    renderChart3(trend3Res, setChart3);
    renderChart4(trend4Res, setChart4);
  } catch (error) {
    console.error('加载趋势数据失败', error);
  } finally {
    loading.value = false;
  }
};

const renderChart3 = (data: any[], setOptions: (opts: any) => void) => {
  if (!data || data.length === 0) {
    setOptions({ title: { text: '暂无数据', left: 'center' } });
    return;
  }

  // 日期去重排序，生成统一 X 轴
  const dates = [...new Set(data.map((item: any) => dayjs(item.indexDate).format('YYYY-MM-DD')))].sort();

  // 按 indexName 分组，按日期对齐数据
  const seriesDataMap: Record<string, Record<string, number>> = {};
  data.forEach((item: any) => {
    const date = dayjs(item.indexDate).format('YYYY-MM-DD');
    if (!seriesDataMap[item.indexName]) {
      seriesDataMap[item.indexName] = {};
    }
    seriesDataMap[item.indexName][date] = item.indexValue;
  });

  const series = Object.keys(seriesDataMap).map((name) => ({
    name,
    type: 'line',
    data: dates.map((date) => seriesDataMap[name][date] ?? '-'),
    smooth: true,
  }));

  setOptions({
    tooltip: { trigger: 'axis' },
    legend: { data: Object.keys(seriesDataMap) },
    xAxis: { type: 'category', data: dates },
    yAxis: { type: 'value', name: '指数值' },
    series,
  });
};

const renderChart4 = (data: any, setOptions: (opts: any) => void) => {
  if (!data) {
    setOptions({ title: { text: '暂无数据', left: 'center' } });
    return;
  }

  const marketLine = data.marketLine || [];
  const costPoints = data.costPoints || [];
  const winPoints = data.winPoints || [];
  const losePoints = data.losePoints || [];

  // 日期去重排序
  const allDates = [...new Set(marketLine.map((item: any) => dayjs(item.date).format('YYYY-MM-DD')))].sort();

  const series: any[] = [];

  // 市场指数线 - 按日期对齐
  const indexNames = [...new Set(marketLine.map((item: any) => item.indexName))];
  indexNames.forEach((name) => {
    const items = marketLine.filter((item: any) => item.indexName === name);
    const dataMap = new Map(items.map((item: any) => [dayjs(item.date).format('YYYY-MM-DD'), item.value]));
    series.push({
      name: name as string,
      type: 'line',
      data: allDates.map((date) => dataMap.get(date) ?? '-'),
      smooth: true,
    });
  });

  // 成本价散点
  if (costPoints.length > 0) {
    series.push({
      name: '成本价',
      type: 'scatter',
      symbol: 'circle',
      data: costPoints.map((item: any) => [dayjs(item.date).format('YYYY-MM-DD'), item.value]),
    });
  }

  // 中标价散点
  if (winPoints.length > 0) {
    series.push({
      name: '中标价',
      type: 'scatter',
      symbol: 'triangle',
      itemStyle: { color: '#52c41a' },
      data: winPoints.map((item: any) => [dayjs(item.date).format('YYYY-MM-DD'), item.value]),
    });
  }

  // 未中标散点
  if (losePoints.length > 0) {
    series.push({
      name: '未中标',
      type: 'scatter',
      symbol: 'diamond',
      itemStyle: { color: '#ff4d4f' },
      data: losePoints.map((item: any) => [dayjs(item.date).format('YYYY-MM-DD'), item.value]),
    });
  }

  setOptions({
    tooltip: { trigger: 'axis' },
    legend: { data: series.map((s) => s.name) },
    xAxis: { type: 'category', data: allDates },
    yAxis: { type: 'value', name: '运价 (USD)' },
    series,
  });
};

const resetQuery = () => {
  queryParam.value = {
    transportType: activeKey.value,
    routeCode: undefined,
    areaTo: undefined,
    periodStart: null,
    periodEnd: null,
  };
  routeOptions.value = [];
  loadData();
};

const onTabChange = (key: string) => {
  queryParam.value.transportType = key;
  nextTick(() => {
    loadData();
  });
};

watch(activeKey, (val) => {
  queryParam.value.transportType = val;
});

onMounted(() => {
  loadAreaToOptions();
  nextTick(() => {
    loadData();
  });
});
</script>
