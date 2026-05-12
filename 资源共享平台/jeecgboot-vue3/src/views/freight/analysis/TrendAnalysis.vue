<template>
  <div>
    <PageWrapper title="运价趋势分析">
      <a-card>
        <!-- 筛选条件 -->
        <a-form layout="inline" :model="queryParam">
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

        <a-tabs v-model:activeKey="activeKey" @change="onTabChange">
          <a-tab-pane key="CONTAINER" tab="集装箱">
            <!-- 三维度趋势图 -->
            <a-divider>三维度运价趋势（市场指数）</a-divider>
            <div ref="chart3Ref" style="width: 100%; height: 400px;"></div>

            <!-- 四维度趋势图 -->
            <a-divider>四维度运价趋势（市场指数 + 历史报价打点）</a-divider>
            <div ref="chart4Ref" style="width: 100%; height: 400px;"></div>
          </a-tab-pane>
          <a-tab-pane key="BULK" tab="干散货">
            <!-- 三维度趋势图 -->
            <a-divider>三维度运价趋势（市场指数）</a-divider>
            <div ref="chart3RefBulk" style="width: 100%; height: 400px;"></div>

            <!-- 四维度趋势图 -->
            <a-divider>四维度运价趋势（市场指数 + 历史报价打点）</a-divider>
            <div ref="chart4RefBulk" style="width: 100%; height: 400px;"></div>
          </a-tab-pane>
        </a-tabs>
      </a-card>
    </PageWrapper>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, nextTick, watch } from 'vue';
import { PageWrapper } from '/@/components/Page';
import { useECharts } from '/@/hooks/web/useECharts';
import { defHttp } from '/@/utils/http/axios';
import dayjs from 'dayjs';

const chart3Ref = ref<HTMLDivElement | null>(null);
const chart4Ref = ref<HTMLDivElement | null>(null);
const chart3RefBulk = ref<HTMLDivElement | null>(null);
const chart4RefBulk = ref<HTMLDivElement | null>(null);

const { setOptions: setChart3 } = useECharts(chart3Ref);
const { setOptions: setChart4 } = useECharts(chart4Ref);
const { setOptions: setChart3Bulk } = useECharts(chart3RefBulk);
const { setOptions: setChart4Bulk } = useECharts(chart4RefBulk);

const activeKey = ref('CONTAINER');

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

    if (activeKey.value === 'CONTAINER') {
      renderChart3(trend3Res, setChart3);
      renderChart4(trend4Res, setChart4);
    } else {
      renderChart3(trend3Res, setChart3Bulk);
      renderChart4(trend4Res, setChart4Bulk);
    }
  } catch (error) {
    console.error('加载趋势数据失败', error);
  }
};

const renderChart3 = (data: any[], setOptions: (opts: any) => void) => {
  if (!data || data.length === 0) {
    setOptions({ title: { text: '暂无数据', left: 'center' } });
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

  setOptions({
    tooltip: { trigger: 'axis' },
    legend: { data: Object.keys(seriesMap) },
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
    routeCode: '',
    periodStart: null,
    periodEnd: null,
  };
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
  nextTick(() => {
    loadData();
  });
});
</script>
