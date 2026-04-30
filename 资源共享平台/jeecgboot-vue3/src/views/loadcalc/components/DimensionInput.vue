<template>
  <div class="dimension-input">
    <label>{{ label }}</label>
    <UnitInput v-model="val" :unit="unit || 'cm'" />
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import UnitInput from './UnitInput.vue'

const props = defineProps<{
  modelValue: number
  label: string
  unit?: string
}>()

const emit = defineEmits(['update:modelValue'])

const val = computed({
  get: () => props.modelValue,
  set: (v) => emit('update:modelValue', v),
})
</script>

<style scoped lang="scss">
.dimension-input {
  margin-bottom: var(--space-sm);
  label {
    display: block;
    font-size: var(--font-size-sm);
    color: var(--color-text-secondary);
    margin-bottom: var(--space-xs);
  }
}
</style>
