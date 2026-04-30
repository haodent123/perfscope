<template>
  <div class="animation-controls">
    <button class="btn-secondary" @click="$emit('play')">▶️</button>
    <button class="btn-secondary" @click="$emit('pause')">⏸️</button>
    <button class="btn-secondary" @click="$emit('reset')">⏹️</button>
    <input
      type="range"
      :value="modelValue"
      :max="maxStep"
      @input="$emit('update:modelValue', Number(($event.target as HTMLInputElement).value))"
    />
    <span>{{ modelValue }} / {{ maxStep }}</span>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  modelValue: number
  maxStep: number
}>()

defineEmits(['update:modelValue', 'play', 'pause', 'reset'])
</script>

<style scoped lang="scss">
.animation-controls {
  display: flex;
  align-items: center;
  gap: var(--space-sm);
  padding: var(--space-sm);
  background: var(--color-bg-alt);
  border-radius: var(--border-radius);
  input[type="range"] {
    flex: 1;
  }
}
</style>
