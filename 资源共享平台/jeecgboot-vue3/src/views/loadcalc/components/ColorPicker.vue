<template>
  <div class="color-picker">
    <input type="color" :value="modelValue" @input="$emit('update:modelValue', ($event.target as HTMLInputElement).value)" />
    <span class="hex">{{ modelValue }}</span>
  </div>
</template>

<script setup lang="ts">
defineProps<{ modelValue: string }>()
defineEmits(['update:modelValue'])
</script>

<style scoped lang="scss">
.color-picker {
  display: inline-flex;
  align-items: center;
  gap: var(--space-xs);
  input {
    width: 36px;
    height: 36px;
    border: none;
    padding: 0;
    cursor: pointer;
  }
  .hex {
    font-size: var(--font-size-xs);
    color: var(--color-text-secondary);
    font-family: var(--font-family-mono);
  }
}
</style>
