<template>
  <slot />
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { useThemeStore } from '@/stores/theme'
import { useMenuStore } from '@/stores/menu'

const themeStore = useThemeStore()
const menuStore = useMenuStore()

onMounted(() => {
  themeStore.loadConfig()
  menuStore.loadMenu()
})
</script>
