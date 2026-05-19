<template>
  <div>
    <div class="breadcrumb">
      <span class="link" @click="$router.back()">{{ $t('traceDetail.back') }}</span>
    </div>

    <div v-if="loading" class="loading">{{ $t('traceDetail.loading') }}</div>
    <div v-else-if="error" class="error">{{ error }}</div>
    <div v-else-if="trace" class="grid">
      <div class="card header-card">
        <div class="trace-id">{{ $t('traceDetail.traceLabel') }} {{ trace.traceId }}</div>
        <div class="trace-meta">
          <span class="tag" :class="trace.httpMethod">{{ trace.httpMethod }}</span>
          <span>{{ trace.interfacePath }}</span>
          <span class="sep">|</span>
          <span :class="{warn: trace.durationMs >= trace.thresholdMs}">{{ trace.durationMs }}ms</span>
          <span class="sep">|</span>
          <span class="tag" :class="trace.statusCode >= 500 ? 'tag-slow' : 'tag-ok'">{{ trace.statusCode }}</span>
        </div>
      </div>

      <div class="card">
        <div class="card-title">{{ $t('traceDetail.requestParams') }}</div>
        <pre class="code-block">{{ trace.requestParams || $t('traceDetail.na') }}</pre>
      </div>

      <div class="card" v-if="trace.stackTrace">
        <div class="card-title">{{ $t('traceDetail.stackTrace') }}</div>
        <pre class="code-block">{{ trace.stackTrace }}</pre>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getTrace, type TraceItem } from '../api/client'

const props = defineProps<{ traceId: string }>()

const trace = ref<TraceItem | null>(null)
const loading = ref(false)
const error = ref('')

async function load() {
  loading.value = true
  error.value = ''
  try {
    const res = await getTrace(props.traceId)
    trace.value = res.data
  } catch (e: unknown) {
    error.value = e instanceof Error ? e.message : String(e)
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.breadcrumb { margin-bottom: 0.75rem; }
.header-card {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}
.trace-id {
  font-family: monospace;
  font-size: 0.9rem;
  color: #666;
}
.trace-meta {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  font-size: 1rem;
  font-weight: 500;
}
.sep { color: #ccc; }
.warn { color: #d9363e; font-weight: 700; }
.loading, .error { padding: 2rem; text-align: center; }
.error { color: #d9363e; }
.code-block {
  background: #f8f9fb;
  border-radius: 6px;
  padding: 1rem;
  font-size: 0.8rem;
  line-height: 1.5;
  overflow-x: auto;
  white-space: pre-wrap;
  word-break: break-word;
  max-height: 400px;
  overflow-y: auto;
}
</style>
