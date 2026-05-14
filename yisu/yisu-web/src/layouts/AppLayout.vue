<template>
  <div class="app-layout">
    <TopBar />
    <AppHeader />
    <main class="main-content">
      <RouterView />
    </main>
    <AppFooter />
    <FloatContact />
    <BackToTop />
  </div>
</template>

<script setup lang="ts">
import TopBar from '@/components/TopBar.vue'
import AppHeader from '@/components/AppHeader.vue'
import AppFooter from '@/components/AppFooter.vue'
import FloatContact from '@/components/FloatContact.vue'
import BackToTop from '@/components/BackToTop.vue'
</script>

<style scoped>
.app-layout {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}
.main-content {
  flex: 1;
}
</style>
