<template>
  <div>
    <div class="toolbar">
      <h2>{{ $t('analysis.title') }}</h2>
    </div>

    <div class="card" v-if="!task">
      <div class="form-group">
        <label>{{ $t('analysis.projectId') }}</label>
        <input v-model="form.projectId" :placeholder="$t('analysis.projectIdPlaceholder')" />
      </div>
      <div class="form-group">
        <label>{{ $t('analysis.interfacePath') }}</label>
        <input v-model="form.interfacePath" :placeholder="$t('analysis.interfacePathPlaceholder')" />
      </div>
      <div class="form-group">
        <label>{{ $t('analysis.httpMethod') }}</label>
        <select v-model="form.httpMethod">
          <option>GET</option>
          <option>POST</option>
          <option>PUT</option>
          <option>DELETE</option>
        </select>
      </div>
      <div class="form-group">
        <label>{{ $t('analysis.sourceCode') }}</label>
        <textarea v-model="form.sourceCode" rows="6" :placeholder="$t('analysis.sourceCodePlaceholder')"></textarea>
      </div>
      <button class="btn btn-primary" @click="submit" :disabled="submitting">
        {{ submitting ? $t('analysis.analyzing') : $t('analysis.startAnalysis') }}
      </button>
    </div>

    <div v-else class="result-card">
      <div class="status-badge" :class="task.status">{{ task.status }}</div>
      <div v-if="task.status === 'PENDING' || task.status === 'RUNNING'" class="polling">
        {{ $t('analysis.polling') }}
      </div>

      <!-- Code Structure Section -->
      <div v-if="parsedMetadata" class="code-structure">
        <div class="code-structure-header" @click="codeStructureExpanded = !codeStructureExpanded">
          <span class="parser-status">
            <span class="status-dot green"></span>
            {{ $t('analysis.structuredAnalysis') }}
          </span>
          <span class="toggle-icon">{{ codeStructureExpanded ? '▼' : '▶' }}</span>
        </div>
        <div v-show="codeStructureExpanded" class="code-structure-body">
          <div class="cs-section">
            <strong>{{ $t('analysis.classLabel') }}</strong> {{ parsedMetadata.packageName ? parsedMetadata.packageName + '.' : '' }}{{ parsedMetadata.className }}
            ({{ parsedMetadata.layer }}, {{ parsedMetadata.totalLines }} {{ $t('analysis.lines') }})
          </div>
          <div v-if="parsedMetadata.methods && parsedMetadata.methods.length" class="cs-section">
            <strong>{{ $t('analysis.methods') }} ({{ parsedMetadata.methods.length }}):</strong>
            <div v-for="(m, idx) in parsedMetadata.methods" :key="idx" class="cs-method">
              <span :class="['complexity-badge', complexityClass(m.complexity)]">
                {{ m.complexity }}
              </span>
              <span class="method-sig">{{ m.name }}({{ paramTypes(m.parameters) }})</span>
              <span class="method-meta">{{ m.lineCount }} {{ $t('analysis.lines') }}</span>
              <span v-if="m.lineCount > 100 || m.complexity > 20" class="method-flag">⚠️</span>
            </div>
          </div>
          <div v-if="parsedMetadata.fields && parsedMetadata.fields.length" class="cs-section">
            <strong>{{ $t('analysis.fields') }}</strong> {{ formatFields(parsedMetadata.fields) }}
          </div>
          <div v-if="parsedMetadata.sqlStatements && parsedMetadata.sqlStatements.length" class="cs-section">
            <strong>{{ $t('analysis.sql') }}</strong>
            <span v-for="(s, idx) in parsedMetadata.sqlStatements" :key="idx" class="sql-tag">{{ s.sqlType }}</span>
          </div>
          <div v-if="parsedMetadata.staticCheckWarnings && parsedMetadata.staticCheckWarnings.length" class="cs-section">
            <strong>{{ $t('analysis.warnings') }}</strong>
            <div v-for="(w, idx) in parsedMetadata.staticCheckWarnings" :key="idx" class="cs-warning">{{ w }}</div>
          </div>
        </div>
      </div>
      <div v-else-if="task.status === 'SUCCESS' || task.status === 'FAILED'" class="parser-status raw">
        <span class="status-dot gray"></span>
        {{ $t('analysis.rawAnalysis') }}
      </div>

      <div v-if="task.status === 'SUCCESS'" class="analysis-result">
        <h3>{{ task.bottleneck }}</h3>
        <div class="confidence">{{ $t('analysis.confidence') }} {{ task.confidence }}%</div>

        <div class="suggestions">
          <h4>{{ $t('analysis.optimizationSuggestions') }}</h4>
          <div v-for="(s, idx) in parsedSuggestions" :key="idx" class="suggestion-item">
            <div class="suggestion-header">
              <span class="tag" :class="s.priority">{{ s.priority }}</span>
              <span class="type">{{ s.type }}</span>
            </div>
            <p>{{ s.description }}</p>
            <pre v-if="s.code"><code>{{ s.code }}</code></pre>
          </div>
        </div>

        <div class="feedback">
          <p>{{ $t('analysis.feedbackQuestion') }}</p>
          <button class="btn" @click="feedback(true)">{{ $t('analysis.yes') }}</button>
          <button class="btn" @click="feedback(false)">{{ $t('analysis.no') }}</button>
        </div>
      </div>

      <div v-if="task.status === 'FAILED'" class="error">
        {{ task.bottleneck }}
      </div>

      <button class="btn btn-secondary" @click="reset">{{ $t('analysis.newAnalysis') }}</button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onUnmounted } from 'vue'
import axios from 'axios'
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8093/api',
  timeout: 10000,
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('accessToken')
  if (token) {
    config.headers.Authorization = 'Bearer ' + token
  }
  return config
})

const form = reactive({
  projectId: 'test-project',
  interfacePath: '',
  httpMethod: 'GET',
  sourceCode: '',
})

const task = ref<any>(null)
const submitting = ref(false)
const parsedSuggestions = ref<any[]>([])
const parsedMetadata = ref<any>(null)
const codeStructureExpanded = ref(true)
let pollTimer: any = null

async function submit() {
  submitting.value = true
  try {
    const res = await api.post('/analysis/async', {
      project_id: form.projectId,
      interface_path: form.interfacePath,
      http_method: form.httpMethod,
      source_code: form.sourceCode,
    })
    task.value = res.data.data
    startPolling()
  } finally {
    submitting.value = false
  }
}

function startPolling() {
  pollTimer = setInterval(async () => {
    if (!task.value || task.value.status === 'SUCCESS' || task.value.status === 'FAILED') {
      clearInterval(pollTimer)
      return
    }
    const res = await api.get(`/analysis/result/${task.value.id}`)
    task.value = res.data.data
    if (task.value.status === 'SUCCESS' && task.value.suggestions) {
      try {
        parsedSuggestions.value = JSON.parse(task.value.suggestions)
      } catch (e) {
        parsedSuggestions.value = []
      }
      clearInterval(pollTimer)
    }
    // Parse metadata whenever task updates
    if (task.value && task.value.parsedMetadata) {
      try {
        parsedMetadata.value = JSON.parse(task.value.parsedMetadata)
      } catch (e) {
        parsedMetadata.value = null
      }
    } else {
      parsedMetadata.value = null
    }
    if (task.value.status === 'FAILED') {
      clearInterval(pollTimer)
    }
  }, 3000)
}

async function feedback(helpful: boolean) {
  await api.post('/analysis/feedback', {
    task_id: task.value.id,
    helpful,
    comment: '',
  })
  alert(t('analysis.thanksFeedback'))
}

function reset() {
  task.value = null
  parsedSuggestions.value = []
  parsedMetadata.value = null
  codeStructureExpanded.value = true
  if (pollTimer) clearInterval(pollTimer)
}

function complexityClass(complexity: number): string {
  if (complexity <= 10) return 'low'
  if (complexity <= 20) return 'medium'
  return 'high'
}

function paramTypes(params: any[] | undefined): string {
  if (!params || !params.length) return ''
  return params.map((p: any) => p.type).join(', ')
}

function formatFields(fields: any[] | undefined): string {
  if (!fields || !fields.length) return ''
  return fields.map((f: any) => f.name).join(', ')
}

onUnmounted(() => {
  if (pollTimer) clearInterval(pollTimer)
})
</script>

<style scoped>
.toolbar { margin-bottom: 1.25rem; }
.toolbar h2 { margin: 0; font-size: 1.25rem; }

.card {
  background: #fff;
  border-radius: 8px;
  padding: 1.5rem;
  box-shadow: 0 1px 3px rgba(0,0,0,0.08);
}

.form-group { margin-bottom: 1rem; }
.form-group label { display: block; font-size: 0.85rem; color: #555; margin-bottom: 0.25rem; }
.form-group input, .form-group select, .form-group textarea {
  width: 100%;
  padding: 0.5rem;
  border: 1px solid #ddd;
  border-radius: 4px;
  font-size: 0.9rem;
}

.btn {
  padding: 0.5rem 1rem;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 0.9rem;
  margin-right: 0.5rem;
}
.btn-primary { background: #4f6ef7; color: #fff; }
.btn-secondary { background: #e0e2f7; color: #4f6ef7; }
.btn:disabled { opacity: 0.6; cursor: not-allowed; }

.result-card {
  background: #fff;
  border-radius: 8px;
  padding: 1.5rem;
  box-shadow: 0 1px 3px rgba(0,0,0,0.08);
}

.status-badge {
  display: inline-block;
  padding: 0.25rem 0.75rem;
  border-radius: 12px;
  font-size: 0.75rem;
  font-weight: 600;
  text-transform: uppercase;
}
.status-badge.PENDING { background: #fff7e6; color: #d48806; }
.status-badge.RUNNING { background: #e6f7ff; color: #096dd9; }
.status-badge.SUCCESS { background: #f6ffed; color: #389e0d; }
.status-badge.FAILED { background: #fff1f0; color: #cf1322; }

.polling { color: #888; margin: 1rem 0; }

.analysis-result h3 { margin-top: 1rem; font-size: 1.1rem; color: #1a1a2e; }
.confidence { color: #4f6ef7; font-weight: 600; margin-bottom: 1rem; }

.suggestions { margin-top: 1rem; }
.suggestion-item {
  border: 1px solid #eee;
  border-radius: 6px;
  padding: 1rem;
  margin-bottom: 0.75rem;
}
.suggestion-header { display: flex; gap: 0.5rem; margin-bottom: 0.5rem; }
.type { font-size: 0.8rem; color: #666; }

.tag {
  display: inline-block;
  padding: 0.15rem 0.5rem;
  border-radius: 4px;
  font-size: 0.75rem;
  font-weight: 600;
}
.tag.high { background: #fff1f0; color: #cf1322; }
.tag.medium { background: #fff7e6; color: #d48806; }
.tag.low { background: #f6ffed; color: #389e0d; }

pre {
  background: #f5f7fa;
  padding: 0.75rem;
  border-radius: 4px;
  overflow-x: auto;
  font-size: 0.85rem;
}

.feedback { margin-top: 1.5rem; padding-top: 1rem; border-top: 1px solid #eee; }
.error { color: #cf1322; margin: 1rem 0; }

.code-structure { margin: 1rem 0; border: 1px solid #e8e8e8; border-radius: 6px; overflow: hidden; }
.code-structure-header {
  display: flex; justify-content: space-between; align-items: center;
  padding: 0.6rem 0.9rem; background: #f8f9fa; cursor: pointer; user-select: none;
}
.parser-status { display: flex; align-items: center; gap: 0.4rem; font-size: 0.85rem; font-weight: 600; }
.parser-status.raw { color: #888; padding: 0.6rem 0; font-size: 0.8rem; }
.status-dot { width: 8px; height: 8px; border-radius: 50%; display: inline-block; }
.status-dot.green { background: #52c41a; }
.status-dot.gray { background: #bfbfbf; }
.toggle-icon { font-size: 0.75rem; color: #888; }

.code-structure-body { padding: 0.75rem 0.9rem; background: #fff; }
.cs-section { margin-bottom: 0.6rem; font-size: 0.85rem; color: #333; }
.cs-section:last-child { margin-bottom: 0; }

.cs-method {
  display: flex; align-items: center; gap: 0.5rem;
  padding: 0.3rem 0; border-bottom: 1px solid #f0f0f0;
}
.cs-method:last-child { border-bottom: none; }

.complexity-badge {
  display: inline-block; min-width: 22px; text-align: center;
  padding: 0.1rem 0.3rem; border-radius: 4px; font-size: 0.7rem; font-weight: 700;
}
.complexity-badge.low { background: #f6ffed; color: #389e0d; }
.complexity-badge.medium { background: #fff7e6; color: #d48806; }
.complexity-badge.high { background: #fff1f0; color: #cf1322; }

.method-sig { font-family: monospace; font-size: 0.8rem; color: #1a1a2e; }
.method-meta { font-size: 0.75rem; color: #888; }
.method-flag { font-size: 0.8rem; }

.sql-tag {
  display: inline-block; margin-right: 0.4rem;
  padding: 0.1rem 0.35rem; border-radius: 4px;
  background: #e6f7ff; color: #096dd9; font-size: 0.75rem;
}

.cs-warning {
  font-size: 0.8rem; color: #d48806; padding: 0.15rem 0;
}
</style>
