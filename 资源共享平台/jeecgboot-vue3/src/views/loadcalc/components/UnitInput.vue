<template>
  <div class="unit-input">
    <input
      type="number"
      :value="modelValue"
      @input="$emit('update:modelValue', Number(($event.target as HTMLInputElement).value))"
      :min="min"
      :max="max"
      :step="step"
    />
    <span class="unit">{{ unit }}</span>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  modelValue: number
  unit: string
  min?: number
  max?: number
  step?: number
}>()

defineEmits(['update:modelValue'])
</script>

<style scoped lang="scss">
.unit-input {
  display: inline-flex;
  align-items: center;
  border: 1px solid var(--color-border);
  border-radius: var(--border-radius);
  overflow: hidden;
  input {
    border: none;
    padding: 6px 8px;
    width: 80px;
    outline: none;
  }
  .unit {
    padding: 6px 8px;
    background: var(--color-bg-alt);
    font-size: var(--font-size-sm);
    color: var(--color-text-secondary);
  }
}
</style>
