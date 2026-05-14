<template>
  <div class="solutions-page">
    <PageHero
      title="解决方案"
      subtitle="针对不同出海场景，提供定制化的端到端物流解决方案"
      breadcrumb="解决方案"
    />
    <SubNavBar v-model="activeTab" :tabs="tabs" />
    <AiRobotSolution v-if="activeTab === 'ai'" />
    <TradeSolution v-if="activeTab === 'trade'" />
    <FurnitureSolution v-if="activeTab === 'furniture'" />
    <EcomSolution v-if="activeTab === 'ecom'" />
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PageHero from '@/components/PageHero.vue'
import SubNavBar from '@/components/SubNavBar.vue'
import AiRobotSolution from '@/components/AiRobotSolution.vue'
import TradeSolution from '@/components/TradeSolution.vue'
import FurnitureSolution from '@/components/FurnitureSolution.vue'
import EcomSolution from '@/components/EcomSolution.vue'

const route = useRoute()
const router = useRouter()

const tabs = [
  { key: 'ai', label: 'AI机器人出海' },
  { key: 'trade', label: '传统外贸出海' },
  { key: 'furniture', label: '家具运输' },
  { key: 'ecom', label: '跨境电商' },
]

const activeTab = ref((route.query.tab as string) || 'ai')

watch(activeTab, (val) => {
  router.replace({ query: { ...route.query, tab: val } })
})

watch(
  () => route.query.tab,
  (val) => {
    if (val && typeof val === 'string') {
      activeTab.value = val
    }
  }
)
</script>

<style scoped>
.solutions-page {
  color: var(--text-primary, #0F172A);
  background-color: var(--bg-primary, #FFFFFF);
  min-height: 100vh;
}
</style>
