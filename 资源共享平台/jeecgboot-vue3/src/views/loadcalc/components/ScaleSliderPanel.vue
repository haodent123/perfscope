<script setup lang="ts">
import { computed } from 'vue'

interface Props {
  modelValue: { length: number; width: number; height: number }
}

const props = defineProps<Props>()
const emit = defineEmits<{
  (e: 'update:modelValue', value: { length: number; width: number; height: number }): void
}>()

const length = computed({
  get: () => props.modelValue.length,
  set: (val) => emit('update:modelValue', { ...props.modelValue, length: val })
})

const width = computed({
  get: () => props.modelValue.width,
  set: (val) => emit('update:modelValue', { ...props.modelValue, width: val })
})

const height = computed({
  get: () => props.modelValue.height,
  set: (val) => emit('update:modelValue', { ...props.modelValue, height: val })
})
</script>

<template>
  <div class="scale-slider-panel">
    <div class="section-title">缩小所有货柜</div>
    <div class="slider-row">
      <input v-model.number="length" type="range" min="50" max="150" />
      <span>更改长度，当前设置为 {{ length }}%</span>
    </div>
    <div class="slider-row">
      <input v-model.number="width" type="range" min="50" max="150" />
      <span>更改宽度和门宽，当前设置为 {{ width }}%</span>
    </div>
    <div class="slider-row">
      <input v-model.number="height" type="range" min="50" max="150" />
      <span>更改高度和门高，当前设置为 {{ height }}%</span>
    </div>
  </div>
</template>

<style scoped lang="scss">
.scale-slider-panel {
  margin-top: var(--space-md);
  padding: var(--space-md);
  background: var(--color-bg-alt, #f8f9fa);
  border-radius: var(--border-radius);

  .section-title {
    font-size: 16px;
    font-weight: bold;
    margin-bottom: var(--space-sm);
  }

  .slider-row {
    display: flex;
    align-items: center;
    gap: var(--space-sm);
    margin-bottom: var(--space-sm);

    input[type="range"] {
      flex: 1;
      -webkit-appearance: none;
      height: 6px;
      background: #e9ecef;
      border-radius: 3px;
      outline: none;

      &::-webkit-slider-thumb {
        -webkit-appearance: none;
        width: 18px;
        height: 18px;
        background: var(--color-primary, #007bff);
        border-radius: 50%;
        cursor: pointer;
      }

      &::-webkit-slider-runnable-track {
        height: 6px;
        border-radius: 3px;
      }
    }

    span {
      font-size: 14px;
      white-space: nowrap;
      min-width: 200px;
    }
  }
}
</style>
