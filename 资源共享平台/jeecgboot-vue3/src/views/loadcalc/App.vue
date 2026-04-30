<template>
  <div class="app-wrapper">
    <AppHeader />
    <main class="main-content">
      <router-view />
    </main>
    <!-- StepNavigator is rendered inside each view for flexibility -->
  </div>
</template>

<script setup lang="ts">
import AppHeader from '@/components/AppHeader.vue'
</script>

<style scoped lang="scss">
.app-wrapper {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  background: var(--color-bg);
}
.main-content {
  flex: 1;
  padding-top: var(--header-height);
  padding-bottom: var(--navigator-height);
  max-width: var(--content-max-width);
  margin: 0 auto;
  width: 100%;
  padding-left: var(--space-lg);
  padding-right: var(--space-lg);
}
</style>
