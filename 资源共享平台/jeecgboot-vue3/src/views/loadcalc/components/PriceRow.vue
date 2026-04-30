<template>
  <tr class="price-row">
    <td>
      <select v-model="data.priceGroup" @change="emitUpdate">
        <option value="ORIGIN">Origin</option>
        <option value="FREIGHT">Freight</option>
        <option value="DESTINATION">Destination</option>
      </select>
    </td>
    <td><input v-model="data.description" @change="emitUpdate" /></td>
    <td>
      <select v-model="data.calculationType" @change="emitUpdate">
        <option value="MANUAL">Manual</option>
        <option value="PER_SHIPMENT">Per shipment</option>
        <option value="PER_EQUIPMENT">Per equipment</option>
        <option value="PER_TEU">Per TEU</option>
        <option value="PER_TON">Per ton</option>
        <option value="PER_CBM">Per CBM</option>
      </select>
    </td>
    <td><input type="number" v-model.number="data.units" @change="emitUpdate" /></td>
    <td><input type="number" v-model.number="data.pricePerUnit" @change="emitUpdate" /></td>
    <td><input v-model="data.currency" @change="emitUpdate" /></td>
    <td><input type="number" v-model.number="data.roe" @change="emitUpdate" /></td>
    <td>{{ formatNumber(data.totalLocalCurrency) }}</td>
    <td>{{ formatNumber(data.totalPriceInEur) }}</td>
    <td><button class="btn-danger" @click="$emit('remove')">&times;</button></td>
  </tr>
</template>

<script setup lang="ts">
import { reactive, watch } from 'vue'
import { formatNumber } from '@/utils/helpers'
import { usePriceStore } from '@/stores/price'
import { useEquipmentStore } from '@/stores/equipment'
import { useCargoStore } from '@/stores/cargo'
import type { PriceRowResponse } from '@/api/price'

const props = defineProps<{
  modelValue: PriceRowResponse
}>()

const emit = defineEmits(['update:modelValue', 'remove'])

const priceStore = usePriceStore()
const equipmentStore = useEquipmentStore()
const cargoStore = useCargoStore()

const data = reactive({ ...props.modelValue })

watch(() => props.modelValue, (val) => {
  Object.assign(data, val)
}, { deep: true })

watch(() => data.calculationType, (type) => {
  const eqCount = equipmentStore.list.length
  const teu = priceStore.teuCount || equipmentStore.list.reduce((sum, eq) => {
    const l = eq.effectiveLength || eq.length || 0
    const w = eq.effectiveWidth || eq.width || 0
    const h = eq.effectiveHeight || eq.height || 0
    return sum + (l * w * h / 1_000_000) / 33.0
  }, 0)
  const weightTon = (priceStore.totalWeightKg || cargoStore.totalWeight || 0) / 1000
  const volume = priceStore.totalVolumeCbm || cargoStore.totalVolume || 0

  switch (type) {
    case 'PER_SHIPMENT':
      data.units = 1
      break
    case 'PER_EQUIPMENT':
      data.units = eqCount
      break
    case 'PER_TEU':
      data.units = Number(teu.toFixed(2))
      break
    case 'PER_TON':
      data.units = Number(weightTon.toFixed(3))
      break
    case 'PER_CBM':
      data.units = Number(volume.toFixed(3))
      break
    default:
      // MANUAL: keep current value
      return
  }
  emitUpdate()
})

function emitUpdate() {
  emit('update:modelValue', { ...data })
}
</script>

<style scoped lang="scss">
.price-row {
  td {
    padding: 8px;
    input, select {
      width: 100%;
      padding: 4px;
      border: 1px solid var(--color-border);
      border-radius: var(--border-radius);
    }
  }
}
</style>
