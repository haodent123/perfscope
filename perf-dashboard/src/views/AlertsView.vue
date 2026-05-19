<template>
  <div>
    <div class="toolbar">
      <h2>{{ $t('alerts.title') }}</h2>
    </div>

    <div class="card">
      <h3>{{ $t('alerts.alertRules') }}</h3>
      <table v-if="rules.length > 0">
        <thead>
          <tr><th>{{ $t('alerts.name') }}</th><th>{{ $t('alerts.type') }}</th><th>{{ $t('alerts.severity') }}</th><th>{{ $t('alerts.enabled') }}</th></tr>
        </thead>
        <tbody>
          <tr v-for="r in rules" :key="r.id">
            <td>{{ r.name }}</td>
            <td>{{ r.ruleType }}</td>
            <td><span class="tag" :class="r.severity">{{ r.severity }}</span></td>
            <td>{{ r.enabled ? $t('alerts.yes') : $t('alerts.no') }}</td>
          </tr>
        </tbody>
      </table>
      <div v-else class="empty">{{ $t('alerts.noAlertRules') }}</div>
    </div>

    <div class="card">
      <h3>{{ $t('alerts.recentAlertEvents') }}</h3>
      <table v-if="events.length > 0">
        <thead>
          <tr>
            <th>{{ $t('alerts.rule') }}</th>
            <th>{{ $t('alerts.severity') }}</th>
            <th>{{ $t('alerts.interface') }}</th>
            <th>{{ $t('alerts.status') }}</th>
            <th>{{ $t('alerts.created') }}</th>
            <th>{{ $t('alerts.action') }}</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="e in events" :key="e.id">
            <td>{{ e.ruleName }}</td>
            <td><span class="tag" :class="e.severity">{{ e.severity }}</span></td>
            <td>{{ e.interfacePath }}</td>
            <td><span class="status" :class="e.status">{{ e.status }}</span></td>
            <td>{{ e.createdAt }}</td>
            <td>
              <button v-if="e.status === 'FIRING'" class="btn btn-sm" @click="ack(e.id)">{{ $t('alerts.ack') }}</button>
              <button v-if="e.status === 'FIRING' || e.status === 'ACKNOWLEDGED'" class="btn btn-sm btn-secondary" @click="resolve(e.id)">{{ $t('alerts.resolve') }}</button>
            </td>
          </tr>
        </tbody>
      </table>
      <div v-else class="empty">{{ $t('alerts.noAlertEvents') }}</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import axios from 'axios'
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8093/api',
  timeout: 10000,
})
api.interceptors.request.use(config => {
  const token = localStorage.getItem('accessToken')
  if (token) config.headers.Authorization = 'Bearer ' + token
  return config
})

const rules = ref<any[]>([])
const events = ref<any[]>([])

onMounted(() => {
  loadRules()
  loadEvents()
})

async function loadRules() {
  try {
    const res = await api.get('/alerts/rules')
    rules.value = res.data.data || []
  } catch (e) { console.error(e) }
}

async function loadEvents() {
  try {
    const res = await api.get('/alerts/events', { params: { limit: 20 } })
    events.value = res.data.data || []
  } catch (e) { console.error(e) }
}

async function ack(id: number) {
  try { await api.post(`/alerts/events/${id}/acknowledge`); loadEvents() } catch (e) { alert(t('alerts.failed')) }
}
async function resolve(id: number) {
  try { await api.post(`/alerts/events/${id}/resolve`); loadEvents() } catch (e) { alert(t('alerts.failed')) }
}
</script>

<style scoped>
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 1.25rem; }
.toolbar h2 { margin: 0; font-size: 1.25rem; }
.card { background: #fff; border-radius: 8px; padding: 1.5rem; margin-bottom: 1rem; box-shadow: 0 1px 3px rgba(0,0,0,0.08); }
.empty { color: #888; padding: 1rem 0; }
table { width: 100%; border-collapse: collapse; }
th, td { padding: 0.6rem; text-align: left; border-bottom: 1px solid #eee; font-size: 0.9rem; }
th { font-weight: 600; color: #555; }
.btn { padding: 0.4rem 0.8rem; border: none; border-radius: 4px; cursor: pointer; font-size: 0.85rem; }
.btn-sm { padding: 0.25rem 0.5rem; font-size: 0.8rem; margin-right: 0.25rem; }
.btn-secondary { background: #e0e2f7; color: #4f6ef7; }
.tag { display: inline-block; padding: 0.15rem 0.5rem; border-radius: 4px; font-size: 0.75rem; font-weight: 600; }
.tag.WARNING { background: #fff7e6; color: #d48806; }
.tag.CRITICAL { background: #fff1f0; color: #cf1322; }
.status { font-size: 0.8rem; font-weight: 600; }
.status.FIRING { color: #cf1322; }
.status.ACKNOWLEDGED { color: #d48806; }
.status.RESOLVED { color: #389e0d; }
</style>
