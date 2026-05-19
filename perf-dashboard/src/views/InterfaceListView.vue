<template>
  <div>
    <div class="toolbar">
      <input v-model="search" :placeholder="$t('interfaces.searchPlaceholder')" @keyup.enter="load" />
      <select v-model="sort">
        <option value="slow_rate">{{ $t('interfaces.sortBySlowRate') }}</option>
        <option value="duration">{{ $t('interfaces.sortByDuration') }}</option>
        <option value="count">{{ $t('interfaces.sortByCount') }}</option>
      </select>
      <button class="btn btn-primary" @click="load">{{ $t('interfaces.search') }}</button>
    </div>

    <div v-if="loading" class="loading">{{ $t('interfaces.loading') }}</div>
    <div v-else-if="error" class="error">{{ error }}</div>
    <div v-else class="card">
      <table>
        <thead>
          <tr>
            <th>{{ $t('interfaces.interface') }}</th>
            <th>{{ $t('interfaces.total') }}</th>
            <th>{{ $t('interfaces.slow') }}</th>
            <th>{{ $t('interfaces.error') }}</th>
            <th>{{ $t('interfaces.avg') }}</th>
            <th>{{ $t('interfaces.p95') }}</th>
            <th>{{ $t('interfaces.p99') }}</th>
            <th>{{ $t('interfaces.slowRate') }}</th>
            <th>{{ $t('interfaces.action') }}</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in list" :key="item.interfacePath">
            <td>
              <span class="tag" :class="item.httpMethod">{{ item.httpMethod }}</span>
              {{ item.interfacePath }}
            </td>
            <td>{{ fmtNum(item.totalCount) }}</td>
            <td>{{ fmtNum(item.slowCount) }}</td>
            <td>{{ fmtNum(item.errorCount) }}</td>
            <td>{{ Math.round(item.avgMs) }}ms</td>
            <td>{{ item.p95Ms }}ms</td>
            <td>{{ item.p99Ms }}ms</td>
            <td>
              <span class="tag" :class="item.slowRate > 5 ? 'tag-slow' : 'tag-ok'">
                {{ item.slowRate.toFixed(2) }}%
              </span>
            </td>
            <td>
              <router-link class="link" :to="`/interfaces/${encodeURIComponent(item.interfacePath)}/traces`">
                {{ $t('interfaces.traces') }}
              </router-link>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { listInterfaces, type InterfaceStats } from '../api/client'
import { fmtNum } from '../utils/fmtNum'

const search = ref('')
const sort = ref('slow_rate')
const list = ref<InterfaceStats[]>([])
const loading = ref(false)
const error = ref('')



async function load() {
  loading.value = true
  error.value = ''
  try {
    const res = await listInterfaces(import.meta.env.VITE_DEFAULT_PROJECT_ID || 'test-project', search.value || undefined, sort.value, 'desc', 1, 50)
    list.value = res.data
  } catch (e: unknown) {
    error.value = e instanceof Error ? e.message : String(e)
  } finally {
    loading.value = false
  }
}

onMounted(load)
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
}
.error { color: #d9363e; }

.tag.GET { background: #e6f7ff; color: #096dd9; }
.tag.POST { background: #f6ffed; color: #389e0d; }
.tag.PUT { background: #fffbe6; color: #d48806; }
.tag.DELETE { background: #fff2f0; color: #cf1322; }
</style>
