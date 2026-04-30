<template>
  <div class="packing-view">
    <PackingHeader />
    <BulkSettingsBar :rules="packingStore.rules" @update="onBulkUpdate" />
    <div class="rules-list">
      <PackingRuleCard
        v-for="rule in packingStore.rules"
        :key="rule.cargoId"
        :rule="rule"
        :qty="getCargoQty(rule.cargoId)"
        :weight="getCargoWeight(rule.cargoId)"
        @update="onRuleUpdate(rule, $event)"
      />
    </div>
    <StepNavigator
      prev="/equipment"
      next="/result"
      :can-next="canSubmit"
      manual-next
      @next="onNext"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useCalculationStore } from '@/stores/calculation'
import { useCargoStore } from '@/stores/cargo'
import { usePackingStore } from '@/stores/packing'
import { useEquipmentStore } from '@/stores/equipment'
import StepNavigator from '@/components/StepNavigator.vue'
import type { PackingRuleResponse } from '@/api/packing'
import PackingHeader from '@/components/PackingHeader.vue'
import BulkSettingsBar from '@/components/BulkSettingsBar.vue'
import PackingRuleCard from '@/components/PackingRuleCard.vue'

const router = useRouter()
const calcStore = useCalculationStore()
const cargoStore = useCargoStore()
const packingStore = usePackingStore()
const equipmentStore = useEquipmentStore()

const calcId = calcStore.currentCalculationId!

onMounted(async () => {
  console.log('[PackingView] onMounted calcId:', calcId)
  if (!calcId) {
    console.error('[PackingView] calcId is missing!')
    return
  }
  try {
    if (!cargoStore.items.length) {
      await cargoStore.loadCargos(calcId)
    }
    console.log('[PackingView] cargos loaded:', cargoStore.items.length, cargoStore.items.map(c => ({ id: c.id, name: c.name })))
    await packingStore.loadRules(calcId)
    console.log('[PackingView] rules loaded:', packingStore.rules.length)
    packingStore.initRulesFromCargo(
      cargoStore.items.map(c => c.id).filter(Boolean) as string[],
      cargoStore.items.map(c => c.name),
    )
    console.log('[PackingView] rules after init:', packingStore.rules.length)
    // Auto-save any new rules
    for (const rule of packingStore.rules) {
      if (!rule.id && rule.cargoId) await saveRule(rule)
    }
  } catch (err) {
    console.error('[PackingView] init error:', err)
  }
})

const canSubmit = computed(() => equipmentStore.hasEquipment && packingStore.allIncluded)

function getCargoQty(cargoId: string) {
  return cargoStore.items.find(c => c.id === cargoId)?.quantity || 0
}

function getCargoWeight(cargoId: string) {
  return cargoStore.items.find(c => c.id === cargoId)?.weightPerPiece || 0
}

async function saveRule(rule: PackingRuleResponse) {
  if (!rule.cargoId) {
    console.warn('[PackingView] skip saveRule: missing cargoId', rule)
    return
  }
  await packingStore.saveRule(calcId, {
    cargoId: rule.cargoId,
    standard0Allowed: rule.rotationStandard?.deg0 ?? true,
    standard90Allowed: rule.rotationStandard?.deg90 ?? true,
    turnUp0Allowed: rule.rotationTurnUp?.deg0 ?? false,
    turnUp90Allowed: rule.rotationTurnUp?.deg90 ?? false,
    turnSide0Allowed: rule.rotationTurnSide?.deg0 ?? false,
    turnSide90Allowed: rule.rotationTurnSide?.deg90 ?? false,
    noOverstack: rule.noOverstack,
    noUnderstack: rule.noUnderstack,
    loadingOrder: rule.loadingOrder as any,
    includeInLoading: rule.includeInLoading,
  })
}

async function onRuleUpdate(rule: PackingRuleResponse, event: { field: string; value: any }) {
  // Update the rule locally first
  const updated = { ...rule, [event.field]: event.value }
  // Then save to backend
  await saveRule(updated)
}

async function onNext() {
  try {
    // Run calculation before navigating to result
    await calcStore.runCalculation()
    router.push('/result')
  } catch (err) {
    console.error('[PackingView] calculation failed:', err)
    alert('计算失败，请检查网络或数据')
  }
}

async function onBulkUpdate(field: string, value: boolean) {
  // Build bulk request from all rules
  const reqs = packingStore.rules
    .filter(r => r.cargoId)
    .map(r => {
      const updated = { ...r }
      // Handle nested fields like rotationStandard.deg0
      if (field.includes('.')) {
        const [parent, child] = field.split('.')
        ;(updated as any)[parent] = {
          ...(updated[parent as keyof PackingRuleResponse] as any),
          [child]: value,
        }
      } else {
        ;(updated as any)[field] = value
      }
      return transformToRequest(updated)
    })

  await packingStore.bulkSaveRules(calcId, reqs)
}

function transformToRequest(rule: PackingRuleResponse) {
  return {
    cargoId: rule.cargoId,
    standard0Allowed: rule.rotationStandard?.deg0 ?? true,
    standard90Allowed: rule.rotationStandard?.deg90 ?? true,
    turnUp0Allowed: rule.rotationTurnUp?.deg0 ?? false,
    turnUp90Allowed: rule.rotationTurnUp?.deg90 ?? false,
    turnSide0Allowed: rule.rotationTurnSide?.deg0 ?? false,
    turnSide90Allowed: rule.rotationTurnSide?.deg90 ?? false,
    noOverstack: rule.noOverstack,
    noUnderstack: rule.noUnderstack,
    loadingOrder: rule.loadingOrder as any,
    includeInLoading: rule.includeInLoading,
  }
}
</script>

<style scoped lang="scss">
.packing-view {
  padding: var(--space-md);
  max-width: var(--content-max-width);
  margin: 0 auto;
  padding-bottom: calc(var(--navigator-height) + var(--space-lg));

  .rules-list {
    border: 1px solid #ddd;
    border-radius: var(--border-radius);
    min-height: 100px;
    background: #fff;
  }
}
</style>
