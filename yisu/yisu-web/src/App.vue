<template>
  <ConfigProvider>
    <RouterView />
  </ConfigProvider>
</template>

<script setup lang="ts">
import ConfigProvider from '@/components/ConfigProvider.vue'
</script>

<style>
html, body {
  margin: 0;
  padding: 0;
  font-family: 'Noto Sans SC', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
  background-color: var(--bg-primary, #FFFFFF);
  color: var(--text-primary, #0F172A);
}

* {
  box-sizing: border-box;
}
</style>
