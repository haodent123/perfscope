<template>
  <div class="sub-nav-bar">
    <div class="container">
      <button
        v-for="tab in tabs"
        :key="tab.key"
        class="sub-nav-btn"
        :class="{ active: modelValue === tab.key }"
        @click="$emit('update:modelValue', tab.key)"
      >
        {{ tab.label }}
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
export interface SubNavTab {
  key: string
  label: string
}

defineProps<{
  tabs: SubNavTab[]
  modelValue: string
}>()

defineEmits<{
  'update:modelValue': [key: string]
}>()
</script>

<style scoped>
.sub-nav-bar {
  background: var(--bg-card, #1a1a1a);
  border-bottom: 1px solid var(--border-color, #333);
  position: sticky;
  top: 0;
  z-index: 50;
}

.sub-nav-bar .container {
  max-width: 1280px;
  margin: 0 auto;
  padding: 0 24px;
  display: flex;
  gap: 8px;
  overflow-x: auto;
}

.sub-nav-btn {
  background: transparent;
  border: none;
  color: var(--text-secondary, #a0a0a0);
  padding: 16px 20px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  white-space: nowrap;
  border-bottom: 2px solid transparent;
  transition: all 0.3s ease;
}

.sub-nav-btn:hover {
  color: var(--text-primary, #fff);
}

.sub-nav-btn.active {
  color: var(--primary, #ff6b00);
  border-bottom-color: var(--primary, #ff6b00);
}
</style>
