<template>
  <div>
    <div class="toolbar">
      <h2>Configuration</h2>
    </div>

    <div class="card">
      <h3>Projects</h3>
      <div v-if="projects.length === 0" class="empty">No projects found</div>
      <div v-else class="project-list">
        <div v-for="p in projects" :key="p.projectId" class="project-row">
          <div class="project-info">
            <strong>{{ p.projectName }}</strong>
            <span class="project-id">{{ p.projectId }}</span>
            <span class="threshold">Threshold: {{ p.defaultThresholdMs }}ms</span>
          </div>
        </div>
      </div>
    </div>

    <div class="card">
      <h3>Interface Thresholds</h3>
      <div class="toolbar">
        <input v-model="search" placeholder="Search interface..." @keyup.enter="loadInterfaces" />
        <button class="btn btn-primary" @click="loadInterfaces">Search</button>
      </div>
      <table v-if="interfaces.length > 0">
        <thead>
          <tr>
            <th>Interface</th>
            <th>Threshold (ms)</th>
            <th>Stacktrace (ms)</th>
            <th>Sampling Rate</th>
            <th>Alert</th>
            <th>Action</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in interfaces" :key="item.id">
            <td>
              <span class="tag" :class="item.httpMethod">{{ item.httpMethod }}</span>
              {{ item.interfacePath }}
            </td>
            <td><input type="number" v-model.number="item.thresholdMs" class="inline-input" /></td>
            <td><input type="number" v-model.number="item.stacktraceThresholdMs" class="inline-input" /></td>
            <td><input type="number" v-model.number="item.samplingRate" step="0.1" min="0" max="1" class="inline-input" /></td>
            <td>{{ item.alertEnabled ? 'On' : 'Off' }}</td>
            <td>
              <button class="btn btn-sm" @click="saveInterface(item)">Save</button>
              <button class="btn btn-sm btn-secondary" @click="toggleAlert(item)">
                {{ item.alertEnabled ? 'Disable' : 'Enable' }}
              </button>
            </td>
          </tr>
        </tbody>
      </table>
      <div v-else class="empty">No interfaces found</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import axios from 'axios'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081/api',
  timeout: 10000,
})

api.interceptors.request.use(config => {
  const token = localStorage.getItem('accessToken')
  if (token) config.headers.Authorization = 'Bearer ' + token
  return config
})

const projects = ref<any[]>([])
const interfaces = ref<any[]>([])
const search = ref('')

onMounted(() => {
  loadProjects()
  loadInterfaces()
})

async function loadProjects() {
  try {
    const res = await api.get('/config/projects')
    projects.value = res.data.data || []
  } catch (e) {
    console.error(e)
  }
}

async function loadInterfaces() {
  try {
    const res = await api.get('/config/interfaces', { params: { project_id: 'test-project' } })
    interfaces.value = res.data.data || []
  } catch (e) {
    console.error(e)
  }
}

async function saveInterface(item: any) {
  try {
    await api.put(`/config/interfaces/${item.id}/threshold`, {
      thresholdMs: item.thresholdMs,
      stacktraceThresholdMs: item.stacktraceThresholdMs,
    })
    await api.put(`/config/interfaces/${item.id}/sampling`, {
      samplingRate: item.samplingRate,
    })
    alert('Saved')
  } catch (e) {
    alert('Save failed')
  }
}

async function toggleAlert(item: any) {
  try {
    await api.post(`/config/interfaces/${item.id}/alert-toggle?enabled=${!item.alertEnabled}`)
    item.alertEnabled = !item.alertEnabled
  } catch (e) {
    alert('Toggle failed')
  }
}
</script>

<style scoped>
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 1.25rem; }
.toolbar h2 { margin: 0; font-size: 1.25rem; }
.card { background: #fff; border-radius: 8px; padding: 1.5rem; margin-bottom: 1rem; box-shadow: 0 1px 3px rgba(0,0,0,0.08); }
.project-list { display: flex; flex-direction: column; gap: 0.5rem; }
.project-row { padding: 0.75rem; background: #f5f7fa; border-radius: 6px; }
.project-id { color: #888; font-size: 0.85rem; margin-left: 0.5rem; }
.threshold { color: #4f6ef7; font-size: 0.85rem; margin-left: 0.5rem; }
.empty { color: #888; padding: 1rem 0; }
table { width: 100%; border-collapse: collapse; }
th, td { padding: 0.6rem; text-align: left; border-bottom: 1px solid #eee; font-size: 0.9rem; }
th { font-weight: 600; color: #555; }
.inline-input { width: 80px; padding: 0.25rem; border: 1px solid #ddd; border-radius: 4px; }
.btn { padding: 0.4rem 0.8rem; border: none; border-radius: 4px; cursor: pointer; font-size: 0.85rem; }
.btn-primary { background: #4f6ef7; color: #fff; }
.btn-secondary { background: #e0e2f7; color: #4f6ef7; }
.btn-sm { padding: 0.25rem 0.5rem; font-size: 0.8rem; margin-right: 0.25rem; }
.tag { display: inline-block; padding: 0.1rem 0.4rem; border-radius: 4px; font-size: 0.75rem; font-weight: 600; margin-right: 0.4rem; }
.tag.GET { background: #e6f7ff; color: #096dd9; }
.tag.POST { background: #f6ffed; color: #389e0d; }
.tag.PUT { background: #fff7e6; color: #d48806; }
.tag.DELETE { background: #fff1f0; color: #cf1322; }
</style>
