<template>
  <tr class="cargo-item-row">
    <td><input v-model="data.name" @change="emitUpdate" /></td>
    <td><UnitInput :modelValue="data.length ?? 0" :unit="unit" @update:modelValue="data.length = $event; emitUpdate()" /></td>
    <td><UnitInput :modelValue="data.width ?? 0" :unit="unit" @update:modelValue="data.width = $event; emitUpdate()" /></td>
    <td><UnitInput :modelValue="data.height ?? 0" :unit="unit" @update:modelValue="data.height = $event; emitUpdate()" /></td>
    <td><UnitInput v-model="data.quantity" unit="pcs" @update:modelValue="emitUpdate" /></td>
    <td><UnitInput v-model="data.weightPerPiece" unit="kg" @update:modelValue="emitUpdate" /></td>
    <td>{{ formatNumber(computedWeightTotal) }}</td>
    <td>{{ formatNumber(computedVolume, 4) }}</td>
    <td><ColorPicker v-model="data.color" @update:modelValue="emitUpdate" /></td>
    <td><input type="checkbox" v-model="data.rotationAllowed" @change="emitUpdate" /></td>
    <td><input type="checkbox" v-model="data.stackOnTop" @change="emitUpdate" /></td>
    <td><input type="checkbox" v-model="data.stackUnder" @change="emitUpdate" /></td>
    <td><input type="checkbox" v-model="data.includeInLoading" @change="emitUpdate" /></td>
    <td><button class="btn-danger" @click="$emit('remove')">&times;</button></td>
  </tr>
</template>

<script setup lang="ts">
import { reactive, watch, computed } from 'vue'
import UnitInput from './UnitInput.vue'
import ColorPicker from './ColorPicker.vue'
import { formatNumber } from '@/utils/helpers'
import type { CargoResponse } from '@/api/cargo'

const props = defineProps<{
  modelValue: CargoResponse
  unit: string
}>()

const emit = defineEmits(['update:modelValue', 'remove'])

const data = reactive({ ...props.modelValue })

watch(() => props.modelValue, (val) => {
  Object.assign(data, val)
}, { deep: true })

const computedWeightTotal = computed(() => {
  return (data.quantity || 0) * (data.weightPerPiece || 0)
})

const computedVolume = computed(() => {
  const l = data.length || 0
  const w = data.width || 0
  const h = data.height || 0
  return (l * w * h) / 1000000
})

function emitUpdate() {
  emit('update:modelValue', {
    ...data,
    id: data.id,
    weightTotal: computedWeightTotal.value,
    volume: computedVolume.value,
  })
}
</script>

<style scoped lang="scss">
.cargo-item-row {
  td {
    padding: 8px;
    input[type="text"], input[type="number"] {
      width: 80px;
      padding: 4px;
      border: 1px solid var(--color-border);
      border-radius: var(--border-radius);
    }
    input[type="checkbox"] {
      width: 18px;
      height: 18px;
      cursor: pointer;
    }
  }
}
</style>
