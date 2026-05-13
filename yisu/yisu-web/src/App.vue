<template>
  <ConfigProvider>
    <AppLayout />
  </ConfigProvider>
</template>

<script setup lang="ts">
import ConfigProvider from '@/components/ConfigProvider.vue'
import AppLayout from '@/layouts/AppLayout.vue'
</script>

<style>
html, body {
  margin: 0;
  padding: 0;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
  background-color: var(--bg-dark, #0a0a0a);
  color: var(--text-primary, #ffffff);
}

* {
  box-sizing: border-box;
}
</style>
