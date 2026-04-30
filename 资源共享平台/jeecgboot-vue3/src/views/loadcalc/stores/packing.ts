import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { packingApi } from '@/api/packing'
import type { PackingRuleResponse, PackingRuleRequest } from '@/api/packing'

export const usePackingStore = defineStore('packing', () => {
  const rules = ref<PackingRuleResponse[]>([])
  const viewMode = ref<'default' | 'simple'>('default')
  const loading = ref(false)

  const allIncluded = computed(() => rules.value.every(r => r.includeInLoading))

  async function loadRules(calcId: string) {
    loading.value = true
    try {
      const res = await packingApi.getAll(calcId)
      rules.value = res.data.data.map((r: any) => ({
        id: r.id,
        cargoId: r.cargoId,
        cargoName: r.cargoName,
        rotationStandard: { deg0: r.standard0Allowed, deg90: r.standard90Allowed },
        rotationTurnUp: { deg0: r.turnUp0Allowed, deg90: r.turnUp90Allowed },
        rotationTurnSide: { deg0: r.turnSide0Allowed, deg90: r.turnSide90Allowed },
        noOverstack: r.noOverstack,
        noUnderstack: r.noUnderstack,
        loadingOrder: r.loadingOrder,
        includeInLoading: r.includeInLoading,
      }))
    } finally {
      loading.value = false
    }
  }

  async function saveRule(calcId: string, rule: PackingRuleRequest) {
    const res = await packingApi.save(calcId, rule)
    const d: any = res.data.data
    const transformed = {
      id: d.id,
      cargoId: d.cargoId,
      cargoName: d.cargoName,
      rotationStandard: { deg0: d.standard0Allowed, deg90: d.standard90Allowed },
      rotationTurnUp: { deg0: d.turnUp0Allowed, deg90: d.turnUp90Allowed },
      rotationTurnSide: { deg0: d.turnSide0Allowed, deg90: d.turnSide90Allowed },
      noOverstack: d.noOverstack,
      noUnderstack: d.noUnderstack,
      loadingOrder: d.loadingOrder,
      includeInLoading: d.includeInLoading,
    }
    const idx = rules.value.findIndex(r => r.cargoId === rule.cargoId)
    if (idx >= 0) {
      rules.value[idx] = transformed as any
    } else {
      rules.value.push(transformed as any)
    }
  }

  async function bulkSaveRules(calcId: string, reqs: PackingRuleRequest[]) {
    const res = await packingApi.bulkSave(calcId, reqs)
    for (const d of res.data.data as any[]) {
      const transformed = {
        id: d.id,
        cargoId: d.cargoId,
        cargoName: d.cargoName,
        rotationStandard: { deg0: d.standard0Allowed, deg90: d.standard90Allowed },
        rotationTurnUp: { deg0: d.turnUp0Allowed, deg90: d.turnUp90Allowed },
        rotationTurnSide: { deg0: d.turnSide0Allowed, deg90: d.turnSide90Allowed },
        noOverstack: d.noOverstack,
        noUnderstack: d.noUnderstack,
        loadingOrder: d.loadingOrder,
        includeInLoading: d.includeInLoading,
      }
      const idx = rules.value.findIndex(r => r.cargoId === d.cargoId)
      if (idx >= 0) rules.value[idx] = transformed as any
      else rules.value.push(transformed as any)
    }
  }

  function initRulesFromCargo(cargoIds: string[], cargoNames: string[]) {
    for (const [i, cid] of cargoIds.entries()) {
      if (!rules.value.find(r => r.cargoId === cid)) {
        rules.value.push({
          id: '',
          cargoId: cid,
          cargoName: cargoNames[i] || cid,
          rotationStandard: { deg0: true, deg90: true },
          rotationTurnUp: { deg0: false, deg90: false },
          rotationTurnSide: { deg0: false, deg90: false },
          noOverstack: false,
          noUnderstack: false,
          loadingOrder: 'OPTIMIZED',
          includeInLoading: true,
        } as any)
      }
    }
  }

  function clear() {
    rules.value = []
    viewMode.value = 'default'
  }

  return {
    rules, viewMode, loading, allIncluded,
    loadRules, saveRule, bulkSaveRules,
    initRulesFromCargo, clear,
  }
})
