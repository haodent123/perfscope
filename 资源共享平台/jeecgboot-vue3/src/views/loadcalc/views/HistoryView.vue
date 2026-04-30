<template>
  <div class="history-view">
    <h2>{{ $t('history.title') || '历史计算记录' }}</h2>
    <div v-if="loading" class="loading">{{ $t('common.loading') || '加载中...' }}</div>
    <div v-else-if="list.length === 0" class="empty">
      {{ $t('history.empty') || '暂无历史计算记录' }}
    </div>
    <table v-else class="table-base history-table">
      <thead>
        <tr>
          <th>Reference No</th>
          <th>状态</th>
          <th>货物数</th>
          <th>货柜数</th>
          <th>有结果</th>
          <th>有报价</th>
          <th>创建时间</th>
          <th>操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="item in list" :key="item.id">
          <td>{{ item.referenceNo }}</td>
          <td>{{ item.status }}</td>
          <td>{{ item.cargoCount }}</td>
          <td>{{ item.equipmentCount }}</td>
          <td>{{ item.hasResult ? '是' : '否' }}</td>
          <td>{{ item.hasPrice ? '是' : '否' }}</td>
          <td>{{ formatDate(item.createdAt) }}</td>
          <td class="actions">
            <button class="btn-primary btn-sm" @click="onEdit(item.id)">编辑</button>
            <button class="btn-secondary btn-sm" @click="onViewResult(item.id)" v-if="item.hasResult">查看结果</button>
            <button class="btn-danger btn-sm" @click="onDelete(item.id)">删除</button>
          </td>
        </tr>
      </tbody>
    </table>
    <div class="back-bar">
      <button class="btn-secondary" @click="router.push('/')">{{ $t('common.back') || '返回' }}</button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useCalculationStore } from '@/stores/calculation'
import type { CalculationResponse } from '@/api/calculation'

const router = useRouter()
const calcStore = useCalculationStore()

const list = ref<CalculationResponse[]>([])
const loading = ref(false)

onMounted(async () => {
  loading.value = true
  try {
    list.value = await calcStore.loadList()
  } catch (err) {
    console.error('[HistoryView] failed to load list:', err)
    alert('加载历史记录失败')
  } finally {
    loading.value = false
  }
})

async function onEdit(id: string) {
  try {
    await calcStore.loadTask(id)
    router.push('/cargo')
  } catch (err) {
    console.error('[HistoryView] failed to load task:', err)
    alert('加载计算任务失败')
  }
}

async function onViewResult(id: string) {
  try {
    await calcStore.loadTask(id)
    router.push('/result')
  } catch (err) {
    console.error('[HistoryView] failed to load task:', err)
    alert('加载计算任务失败')
  }
}

async function onDelete(id: string) {
  if (!confirm('确定要删除这条计算记录吗？')) return
  try {
    await calcStore.deleteCalculation(id)
    list.value = list.value.filter(item => item.id !== id)
  } catch (err) {
    console.error('[HistoryView] failed to delete:', err)
    alert('删除失败')
  }
}

function formatDate(iso: string) {
  if (!iso) return '-'
  const d = new Date(iso)
  return d.toLocaleString('zh-CN')
}
</script>

<style scoped lang="scss">
.history-view {
  padding: var(--space-md);
  max-width: var(--content-max-width);
  margin: 0 auto;
}
.history-table {
  width: 100%;
  margin-top: var(--space-lg);
  th, td {
    padding: 10px 12px;
    text-align: left;
  }
  .actions {
    display: flex;
    gap: var(--space-sm);
    flex-wrap: wrap;
  }
}
.loading, .empty {
  margin-top: var(--space-xl);
  color: var(--color-text-secondary);
  text-align: center;
}
.back-bar {
  margin-top: var(--space-xl);
}
.btn-sm {
  padding: 6px 10px;
  font-size: var(--font-size-sm);
}
</style>
