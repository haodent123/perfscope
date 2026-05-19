<template>
  <div class="app">
    <nav class="nav">
      <div class="nav-brand">{{ $t('nav.brand') }}</div>
      <div class="nav-links">
        <router-link to="/">{{ $t('nav.overview') }}</router-link>
        <router-link to="/interfaces">{{ $t('nav.interfaces') }}</router-link>
        <router-link to="/analysis">{{ $t('nav.aiAnalysis') }}</router-link>
        <router-link to="/alerts">{{ $t('nav.alerts') }}</router-link>
        <router-link to="/config">{{ $t('nav.config') }}</router-link>
      </div>
      <div class="nav-actions">
        <div class="lang-switch">
          <button
            class="lang-btn"
            :class="{ active: locale === 'zh-CN' }"
            @click="switchLang('zh-CN')"
          >
            {{ $t('nav.langZh') }}
          </button>
          <span class="lang-sep">|</span>
          <button
            class="lang-btn"
            :class="{ active: locale === 'en-US' }"
            @click="switchLang('en-US')"
          >
            {{ $t('nav.langEn') }}
          </button>
        </div>
        <span v-if="username" class="user">{{ username }}</span>
        <button v-if="username" class="btn-logout" @click="logout">{{ $t('nav.logout') }}</button>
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
import { getLocale, setLocale } from './locales'

const route = useRoute()
const router = useRouter()
const username = ref(localStorage.getItem('role') || '')
const locale = ref<string>(getLocale())

watch(() => route.path, () => {
  username.value = localStorage.getItem('role') || ''
})

function switchLang(lang: string) {
  setLocale(lang)
  locale.value = lang
}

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
.lang-switch {
  display: flex;
  align-items: center;
  gap: 0.3rem;
  font-size: 0.75rem;
}
.lang-btn {
  background: transparent;
  border: none;
  color: #a0a3bd;
  cursor: pointer;
  font-size: 0.75rem;
  padding: 0.15rem 0.3rem;
  border-radius: 3px;
}
.lang-btn:hover {
  color: #fff;
}
.lang-btn.active {
  color: #fff;
  background: rgba(255,255,255,0.15);
}
.lang-sep {
  color: #555;
}
.main {
  padding: 1.5rem 2rem;
  max-width: 1400px;
  margin: 0 auto;
}
</style>
