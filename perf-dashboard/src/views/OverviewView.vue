<template>
  <div>
    <div class="toolbar">
      <select v-model="projectId">
        <option value="test-project">test-project</option>
      </select>
      <select v-model="range">
        <option value="1h">{{ $t('overview.last1h') }}</option>
        <option value="6h">{{ $t('overview.last6h') }}</option>
        <option value="24h">{{ $t('overview.last24h') }}</option>
        <option value="7d">{{ $t('overview.last7d') }}</option>
      </select>
    </div>

    <div v-if="loading" class="loading">{{ $t('overview.loading') }}</div>
    <div v-else-if="error" class="error">{{ error }}</div>
    <div v-else-if="data" class="grid">
      <!-- Summary Cards -->
      <div class="summary-row">
        <div class="card stat-card">
          <div class="stat-label">{{ $t('overview.totalRequests') }}</div>
          <div class="stat-value">{{ fmtNum(data.summary.totalRequests) }}</div>
        </div>
        <div class="card stat-card">
          <div class="stat-label">{{ $t('overview.slowRequests') }}</div>
          <div class="stat-value" :class="{warn: data.summary.slowCount > 0}">
            {{ fmtNum(data.summary.slowCount) }}
          </div>
        </div>
        <div class="card stat-card">
          <div class="stat-label">{{ $t('overview.slowRate') }}</div>
          <div class="stat-value" :class="{warn: data.summary.slowRate > 5}">
            {{ data.summary.slowRate.toFixed(2) }}%
          </div>
        </div>
        <div class="card stat-card">
          <div class="stat-label">{{ $t('overview.p95Duration') }}</div>
          <div class="stat-value">{{ data.summary.p95DurationMs }}ms</div>
        </div>
      </div>

      <!-- Charts -->
      <div class="charts-row">
        <div class="card chart-card">
          <div class="card-title">{{ $t('overview.requestTrend') }}</div>
          <div ref="trendChart" class="chart"></div>
        </div>
        <div class="card chart-card">
          <div class="card-title">{{ $t('overview.top10SlowInterfaces') }}</div>
          <div ref="topChart" class="chart"></div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch, onMounted, onUnmounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { getOverview, type OverviewData } from '../api/client'
import { fmtNum } from '../utils/fmtNum'
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

const projectId = ref(import.meta.env.VITE_DEFAULT_PROJECT_ID || 'test-project')
const range = ref('24h')
const data = ref<OverviewData | null>(null)
const loading = ref(false)
const error = ref('')
const trendChart = ref<HTMLDivElement | null>(null)
const topChart = ref<HTMLDivElement | null>(null)

let trendInst: echarts.ECharts | null = null
let topInst: echarts.ECharts | null = null



async function load() {
  loading.value = true
  error.value = ''
  try {
    const res = await getOverview(projectId.value, range.value)
    data.value = res.data
    nextTick(() => renderCharts())
  } catch (e: unknown) {
    error.value = e instanceof Error ? e.message : String(e)
  } finally {
    loading.value = false
  }
}

function renderCharts() {
  if (!data.value) return

  // Trend chart
  if (trendChart.value) {
    if (trendInst) trendInst.dispose()
    trendInst = echarts.init(trendChart.value)
    const x = data.value.trend5Min.map(t => t.timestamp.slice(11, 16))
    trendInst.setOption({
      tooltip: { trigger: 'axis' },
      grid: { left: 50, right: 20, top: 20, bottom: 30 },
      xAxis: { type: 'category', data: x, axisLabel: { fontSize: 11 } },
      yAxis: { type: 'value', axisLabel: { fontSize: 11 } },
      series: [
        { name: t('overview.total'), type: 'line', data: data.value.trend5Min.map(t => t.totalCount), smooth: true, lineStyle: { color: '#4f6ef7' }, itemStyle: { color: '#4f6ef7' }, showSymbol: false },
        { name: t('overview.slow'), type: 'line', data: data.value.trend5Min.map(t => t.slowCount), smooth: true, lineStyle: { color: '#d9363e' }, itemStyle: { color: '#d9363e' }, showSymbol: false },
      ],
      legend: { top: 0, right: 10, textStyle: { fontSize: 11 } },
    })
  }

  // Top slow interfaces
  if (topChart.value) {
    if (topInst) topInst.dispose()
    topInst = echarts.init(topChart.value)
    const top = data.value.topSlowInterfaces.slice(0, 10).reverse()
    topInst.setOption({
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      grid: { left: 120, right: 20, top: 10, bottom: 20 },
      xAxis: { type: 'value', axisLabel: { fontSize: 11 } },
      yAxis: { type: 'category', data: top.map(t => t.interfacePath), axisLabel: { fontSize: 10, width: 110, overflow: 'truncate' } },
      series: [{ type: 'bar', data: top.map(t => t.slowCount), itemStyle: { color: '#d9363e', borderRadius: [0, 4, 4, 0] } }],
    })
  }
}

watch([projectId, range], load, { immediate: true })

function onResize() {
  trendInst?.resize()
  topInst?.resize()
}

onMounted(() => {
  window.addEventListener('resize', onResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', onResize)
  trendInst?.dispose()
  topInst?.dispose()
})
</script>

<style scoped>
.toolbar {
  display: flex;
  gap: 0.75rem;
  margin-bottom: 1.25rem;
}
.loading, .error {
  padding: 2rem;
  text-align: center;
  color: #888;
}
.error {
  color: #d9363e;
}
.summary-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 1rem;
  margin-bottom: 1.25rem;
}
.stat-card {
  text-align: center;
}
.stat-label {
  font-size: 0.8rem;
  color: #888;
  margin-bottom: 0.4rem;
}
.stat-value {
  font-size: 1.6rem;
  font-weight: 700;
  color: #1a1a2e;
}
.stat-value.warn {
  color: #d9363e;
}
.charts-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1rem;
}
.chart-card {
  min-height: 320px;
}
.chart {
  width: 100%;
  height: 260px;
}
</style>
