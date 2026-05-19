<template>
  <div class="login-page">
    <div class="login-card">
      <h1>{{ $t('login.title') }}</h1>
      <p>{{ $t('login.subtitle') }}</p>
      <div class="form-group">
        <input v-model="form.username" :placeholder="$t('login.usernamePlaceholder')" @keyup.enter="login" />
      </div>
      <div class="form-group">
        <input v-model="form.password" type="password" :placeholder="$t('login.passwordPlaceholder')" @keyup.enter="login" />
      </div>
      <button class="btn btn-primary btn-block" @click="login" :disabled="loading">
        {{ loading ? $t('login.signingIn') : $t('login.signIn') }}
      </button>
      <div v-if="error" class="error">{{ error }}</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import axios from 'axios'

const router = useRouter()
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

const form = reactive({ username: '', password: '' })
const loading = ref(false)
const error = ref('')

async function login() {
  loading.value = true
  error.value = ''
  try {
    const res = await api.post('/auth/login', form)
    const data = res.data.data
    localStorage.setItem('accessToken', data.accessToken)
    localStorage.setItem('refreshToken', data.refreshToken)
    localStorage.setItem('role', data.role)
    router.push('/')
  } catch (e: any) {
    error.value = e.response?.data?.message || 'Login failed'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
}
.login-card {
  background: #fff;
  padding: 2.5rem;
  border-radius: 12px;
  box-shadow: 0 4px 20px rgba(0,0,0,0.08);
  width: 360px;
  text-align: center;
}
.login-card h1 { margin: 0 0 0.25rem; font-size: 1.5rem; color: #1a1a2e; }
.login-card p { color: #888; margin-bottom: 1.5rem; font-size: 0.9rem; }
.form-group { margin-bottom: 1rem; }
.form-group input {
  width: 100%;
  padding: 0.6rem;
  border: 1px solid #ddd;
  border-radius: 6px;
  font-size: 0.95rem;
}
.btn {
  padding: 0.6rem 1rem;
  border: none;
  border-radius: 6px;
  cursor: pointer;
  font-size: 0.95rem;
}
.btn-primary { background: #4f6ef7; color: #fff; }
.btn-block { width: 100%; }
.btn:disabled { opacity: 0.6; }
.error { color: #cf1322; margin-top: 0.75rem; font-size: 0.85rem; }
</style>
