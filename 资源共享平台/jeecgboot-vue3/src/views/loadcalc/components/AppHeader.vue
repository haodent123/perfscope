<template>
  <nav class="app-header">
    <div class="logo" @click="goHome">LIDA</div>
    <ul class="nav-tabs">
      <li
        v-for="tab in tabs"
        :key="tab.path"
        :class="{ active: isActive(tab.path), visited: isVisited(tab.path), disabled: isDisabled(tab.path) }"
      >
        <router-link v-if="!isDisabled(tab.path)" :to="tab.path">{{ $t(tab.label) }}</router-link>
        <span v-else class="disabled-text">{{ $t(tab.label) }}</span>
      </li>
    </ul>
    <select v-model="locale" class="lang-select">
      <option value="en">English</option>
      <option value="zh">中文</option>
    </select>
  </nav>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { useCalculationStore } from '@/stores/calculation'

const route = useRoute()
const router = useRouter()
const { locale } = useI18n()
const calcStore = useCalculationStore()

const tabs = [
  { path: '/', label: 'nav.start' },
  { path: '/cargo', label: 'nav.cargo' },
  { path: '/loading', label: 'nav.loading' },
  { path: '/pallets', label: 'nav.pallets' },
  { path: '/equipment', label: 'nav.equipment' },
  { path: '/packing', label: 'nav.packing' },
  { path: '/result', label: 'nav.result' },
  { path: '/price', label: 'nav.price' },
]

function isActive(path: string) {
  return route.path === path
}

function isVisited(path: string) {
  return !isDisabled(path)
}

function isDisabled(path: string) {
  if (path === '/') return false
  if (path === '/cargo') return !calcStore.currentCalculationId
  if (path === '/loading') return calcStore.cargoCount === 0
  if (path === '/pallets') return calcStore.loadingMode !== 'ON_PALLETS'
  if (path === '/equipment') return false
  if (path === '/packing') return calcStore.equipmentCount === 0
  if (path === '/result') return !calcStore.hasResult
  if (path === '/price') return !calcStore.hasResult
  return true
}

function goHome() {
  router.push('/')
}
</script>

<style scoped lang="scss">
.app-header {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  height: var(--header-height);
  background: var(--color-bg);
  border-bottom: 1px solid var(--color-border);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--space-lg);
  z-index: 1000;
}
.logo {
  font-weight: 700;
  color: var(--color-primary);
  cursor: pointer;
}
.nav-tabs {
  display: flex;
  list-style: none;
  gap: var(--space-sm);
  li {
    a, .disabled-text {
      padding: var(--space-xs) var(--space-sm);
      font-size: var(--font-size-sm);
      color: var(--color-text-secondary);
    }
    &.active a {
      color: var(--color-primary);
      border-bottom: 2px solid var(--color-primary);
    }
    &.disabled .disabled-text {
      color: var(--color-text-muted);
      cursor: not-allowed;
    }
  }
}
.lang-select {
  padding: 4px 8px;
  border: 1px solid var(--color-border);
  border-radius: var(--border-radius);
}
</style>
