<template>
  <div>
    <div class="breadcrumb">
      <router-link to="/interfaces" class="link">{{ $t('interfaceDetail.backToInterfaces') }}</router-link>
    </div>
    <h2 class="title">{{ decodedPath }}</h2>

    <div v-if="loading" class="loading">{{ $t('interfaceDetail.loading') }}</div>
    <div v-else-if="error" class="error">{{ error }}</div>
    <div v-else class="grid">
      <div class="card">
        <div class="card-title">{{ $t('interfaceDetail.slowTraces') }}</div>
        <table>
          <thead>
            <tr>
              <th>{{ $t('interfaceDetail.traceId') }}</th>
              <th>{{ $t('interfaceDetail.duration') }}</th>
              <th>{{ $t('interfaceDetail.status') }}</th>
              <th>{{ $t('interfaceDetail.time') }}</th>
              <th>{{ $t('interfaceDetail.action') }}</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="t in traces" :key="t.traceId">
              <td class="mono">{{ t.traceId }}</td>
              <td :class="{warn: t.durationMs >= t.thresholdMs}">{{ t.durationMs }}ms</td>
              <td>
                <span class="tag" :class="t.statusCode >= 500 ? 'tag-slow' : 'tag-ok'">
                  {{ t.statusCode }}
                </span>
              </td>
              <td>{{ formatTime(t.createdAt) }}</td>
              <td>
                <router-link class="link" :to="`/traces/${t.traceId}`">{{ $t('interfaceDetail.view') }}</router-link>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { listTracesByInterface, type TraceItem } from '../api/client'

const props = defineProps<{ path: string }>()
const decodedPath = computed(() => decodeURIComponent(props.path))

const traces = ref<TraceItem[]>([])
const loading = ref(false)
const error = ref('')

function formatTime(ts: string) {
  const d = new Date(ts)
  return d.toLocaleString()
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const res = await listTracesByInterface('test-project', decodedPath.value, 1, 50)
    traces.value = res.data
  } catch (e: any) {
    error.value = e
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.breadcrumb { margin-bottom: 0.75rem; }
.title { font-size: 1.25rem; font-weight: 600; margin-bottom: 1.25rem; color: #1a1a2e; }
.loading, .error { padding: 2rem; text-align: center; }
.error { color: #d9363e; }
.mono { font-family: monospace; font-size: 0.8rem; }
.warn { color: #d9363e; font-weight: 600; }
</style>
