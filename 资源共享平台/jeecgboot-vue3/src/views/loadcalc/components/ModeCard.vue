<template>
  <div class="mode-card" :class="{ selected }" @click="$emit('click')">
    <div class="image-placeholder">
      <img v-if="image" :src="image" />
      <span v-else class="emoji">🖼️</span>
    </div>
    <h3>{{ title }}</h3>
    <p>{{ desc }}</p>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  title: string
  desc: string
  image?: string
  selected: boolean
}>()

defineEmits(['click'])
</script>

<style scoped lang="scss">
.mode-card {
  flex: 1;
  padding: var(--space-xl);
  background: var(--color-bg);
  border: 2px solid var(--color-border);
  border-radius: var(--border-radius-lg);
  text-align: center;
  cursor: pointer;
  transition: all 0.2s;
  &.selected {
    border-color: var(--color-primary);
    box-shadow: 0 0 0 4px rgba(0, 123, 255, 0.15);
  }
  &:hover {
    border-color: var(--color-primary-hover);
  }
  .image-placeholder {
    height: 120px;
    display: flex;
    align-items: center;
    justify-content: center;
    background: var(--color-bg-alt);
    border-radius: var(--border-radius);
    margin-bottom: var(--space-md);
    .emoji {
      font-size: 48px;
    }
  }
  h3 {
    margin-bottom: var(--space-sm);
  }
  p {
    color: var(--color-text-secondary);
    font-size: var(--font-size-sm);
  }
}
</style>
