<template>
  <div class="app">
    <nav class="nav">
      <div class="nav-brand">Perfscope</div>
      <div class="nav-links">
        <router-link to="/">Overview</router-link>
        <router-link to="/interfaces">Interfaces</router-link>
        <router-link to="/analysis">AI Analysis</router-link>
        <router-link to="/alerts">Alerts</router-link>
        <router-link to="/config">Config</router-link>
      </div>
      <div class="nav-actions">
        <span v-if="username" class="user">{{ username }}</span>
        <button v-if="username" class="btn-logout" @click="logout">Logout</button>
      </div>
    </nav>
    <main class="main">
      <router-view />
    </main>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()
const username = ref(localStorage.getItem('role') || '')

watch(() => route.path, () => {
  username.value = localStorage.getItem('role') || ''
})

function logout() {
  localStorage.removeItem('accessToken')
  localStorage.removeItem('refreshToken')
  localStorage.removeItem('role')
  router.push('/login')
}
</script>

<style scoped>
.app {
  min-height: 100vh;
  background: #f5f7fa;
}
.nav {
  display: flex;
  align-items: center;
  gap: 2rem;
  padding: 0 2rem;
  height: 56px;
  background: #1a1a2e;
  color: #fff;
}
.nav-brand {
  font-size: 1.25rem;
  font-weight: 700;
  letter-spacing: 0.5px;
}
.nav-links {
  display: flex;
  gap: 1.5rem;
  flex: 1;
}
.nav-links a {
  color: #a0a3bd;
  text-decoration: none;
  font-size: 0.9rem;
  transition: color 0.2s;
}
.nav-links a:hover,
.nav-links a.router-link-active {
  color: #fff;
}
.nav-actions {
  display: flex;
  align-items: center;
  gap: 0.75rem;
}
.user {
  font-size: 0.85rem;
  color: #a0a3bd;
}
.btn-logout {
  background: transparent;
  border: 1px solid #a0a3bd;
  color: #a0a3bd;
  padding: 0.25rem 0.75rem;
  border-radius: 4px;
  cursor: pointer;
  font-size: 0.8rem;
}
.btn-logout:hover {
  color: #fff;
  border-color: #fff;
}
.main {
  padding: 1.5rem 2rem;
  max-width: 1400px;
  margin: 0 auto;
}
</style>
