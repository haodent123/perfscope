<template>
  <div class="shipment-panel">
    <h4>{{ $t('price.shipmentData') }}</h4>
    <div class="grid">
      <div><span>TEU:</span> {{ formatNumber(data.teuCount, 2) }}</div>
      <div><span>Equipment:</span> {{ data.equipmentCount }}</div>
      <div><span>Weight:</span> {{ formatNumber(data.totalWeightKg) }} kg</div>
      <div><span>Volume:</span> {{ formatNumber(data.totalVolumeCbm) }} CBM</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { formatNumber } from '@/utils/helpers'

defineProps<{
  data: {
    teuCount: number
    equipmentCount: number
    totalWeightKg: number
    totalVolumeCbm: number
  }
}>()
</script>

<style scoped lang="scss">
.shipment-panel {
  background: var(--color-bg-alt);
  padding: var(--space-md);
  border-radius: var(--border-radius);
  margin-bottom: var(--space-md);
  h4 {
    margin-bottom: var(--space-sm);
  }
  .grid {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    gap: var(--space-md);
    span {
      color: var(--color-text-secondary);
    }
  }
}
</style>
