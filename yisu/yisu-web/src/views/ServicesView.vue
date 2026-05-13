<template>
  <div class="services-page">
    <PageHero
      title="产品服务"
      subtitle="全面的国际物流服务，满足不同规模、不同品类的出海需求"
      breadcrumb="产品服务"
    />
    <SubNavBar v-model="activeTab" :tabs="tabs" />
    <EnterpriseServices v-if="activeTab === 'enterprise'" />
    <PersonalServices v-if="activeTab === 'personal'" />
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PageHero from '@/components/PageHero.vue'
import SubNavBar from '@/components/SubNavBar.vue'
import EnterpriseServices from '@/components/EnterpriseServices.vue'
import PersonalServices from '@/components/PersonalServices.vue'

const route = useRoute()
const router = useRouter()

const tabs = [
  { key: 'enterprise', label: '企业服务' },
  { key: 'personal', label: '个人服务' },
]

const activeTab = ref((route.query.tab as string) || 'enterprise')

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
.services-page {
  color: var(--text-primary, #ffffff);
  background-color: var(--bg-dark, #0a0a0a);
  min-height: 100vh;
}
</style>
