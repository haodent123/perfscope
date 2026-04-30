<template>
  <div class="view-toggle">
    <button
      v-for="opt in options"
      :key="opt"
      :class="{ active: modelValue === opt }"
      @click="$emit('update:modelValue', opt)"
    >{{ opt }}</button>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  modelValue: string
  options: string[]
}>()

defineEmits(['update:modelValue'])
</script>

<style scoped lang="scss">
.view-toggle {
  display: inline-flex;
  border: 1px solid var(--color-border);
  border-radius: var(--border-radius);
  overflow: hidden;
  button {
    padding: 6px 16px;
    background: var(--color-bg);
    border: none;
    cursor: pointer;
    &.active {
      background: var(--color-primary);
      color: #fff;
    }
  }
}
</style>
