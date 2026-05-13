<template>
  <div class="about-page">
    <PageHero
      title="关于翼速"
      subtitle="深耕国际物流8年，专注AI出海与跨境供应链服务"
      breadcrumb="关于我们"
    />
    <SubNavBar v-model="activeTab" :tabs="tabs" />
    <AboutIntro v-if="activeTab === 'intro'" />
    <AboutHistory v-if="activeTab === 'history'" />
    <AboutNews v-if="activeTab === 'news'" />
    <AboutContact v-if="activeTab === 'contact'" />
    <AboutJobs v-if="activeTab === 'jobs'" />
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PageHero from '@/components/PageHero.vue'
import SubNavBar from '@/components/SubNavBar.vue'
import AboutIntro from '@/components/AboutIntro.vue'
import AboutHistory from '@/components/AboutHistory.vue'
import AboutNews from '@/components/AboutNews.vue'
import AboutContact from '@/components/AboutContact.vue'
import AboutJobs from '@/components/AboutJobs.vue'

const route = useRoute()
const router = useRouter()

const tabs = [
  { key: 'intro', label: '公司简介' },
  { key: 'history', label: '发展历程' },
  { key: 'news', label: '公司动态' },
  { key: 'contact', label: '联系我们' },
  { key: 'jobs', label: '招贤纳士' },
]

const activeTab = ref((route.query.tab as string) || 'intro')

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
.about-page {
  color: var(--text-primary, #ffffff);
  background-color: var(--bg-dark, #0a0a0a);
  min-height: 100vh;
}
</style>
