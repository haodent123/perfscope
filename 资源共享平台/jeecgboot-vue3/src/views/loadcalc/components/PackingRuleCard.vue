<script setup lang="ts">
import CargoInfoPanel from './CargoInfoPanel.vue'
import RotationGroup from './RotationGroup.vue'
import StackingLimitGroup from './StackingLimitGroup.vue'
import type { PackingRuleResponse } from '@/api/packing'

interface Props {
  rule: PackingRuleResponse
  qty: number
  weight: number
}

defineProps<Props>()

const emit = defineEmits<{
  (e: 'update', payload: { field: string; value: any }): void
}>()
</script>

<template>
  <div class="packing-rule-card">
    <CargoInfoPanel
      :cargo-name="rule.cargoName"
      :qty="qty"
      :weight="weight"
      :loading-order="rule.loadingOrder"
      :include-in-loading="rule.includeInLoading"
      @update:loading-order="emit('update', { field: 'loadingOrder', value: $event })"
      @update:include-in-loading="emit('update', { field: 'includeInLoading', value: $event })"
    />

    <RotationGroup
      :standard="rule.rotationStandard"
      :turn-up="rule.rotationTurnUp"
      :turn-side="rule.rotationTurnSide"
      @update:standard="emit('update', { field: 'rotationStandard', value: $event })"
      @update:turn-up="emit('update', { field: 'rotationTurnUp', value: $event })"
      @update:turn-side="emit('update', { field: 'rotationTurnSide', value: $event })"
    />

    <StackingLimitGroup
      :no-overstack="rule.noOverstack"
      :no-understack="rule.noUnderstack"
      @update:no-overstack="emit('update', { field: 'noOverstack', value: $event })"
      @update:no-understack="emit('update', { field: 'noUnderstack', value: $event })"
    />
  </div>
</template>

<style scoped lang="scss">
.packing-rule-card {
  display: grid;
  grid-template-columns: 200px 1fr 200px;
  gap: 16px;
  padding: 20px;
  border-bottom: 1px solid #e0e0e0;
  align-items: start;
  background: #fff;
  transition: background 0.15s ease;

  &:hover {
    background: #f5f5f5;
  }

  &:last-child {
    border-bottom: none;
  }
}
</style>
