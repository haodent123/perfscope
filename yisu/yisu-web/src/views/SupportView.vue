<template>
  <div class="support-page">
    <PageHero
      title="服务与支持"
      subtitle="便捷的在线服务，随时满足您的物流需求"
      breadcrumb="服务与支持"
    />
    <SubNavBar v-model="activeTab" :tabs="tabs" />
    <SendService v-if="activeTab === 'send'" />
    <TrackService v-if="activeTab === 'track'" />
    <BizService v-if="activeTab === 'biz'" />
    <PersonalGuide v-if="activeTab === 'personal'" />
    <FaqAccordion v-if="activeTab === 'faq'" />
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PageHero from '@/components/PageHero.vue'
import SubNavBar from '@/components/SubNavBar.vue'
import SendService from '@/components/SendService.vue'
import TrackService from '@/components/TrackService.vue'
import BizService from '@/components/BizService.vue'
import PersonalGuide from '@/components/PersonalGuide.vue'
import FaqAccordion from '@/components/FaqAccordion.vue'

const route = useRoute()
const router = useRouter()

const tabs = [
  { key: 'send', label: '寄件服务' },
  { key: 'track', label: '运单查询' },
  { key: 'biz', label: '商家服务' },
  { key: 'personal', label: '个人服务' },
  { key: 'faq', label: '常见问题' },
]

const activeTab = ref((route.query.tab as string) || 'send')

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
.support-page {
  color: var(--text-primary, #ffffff);
  background-color: var(--bg-dark, #0a0a0a);
  min-height: 100vh;
}
</style>
