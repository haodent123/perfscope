import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { cargoApi } from '@/api/cargo'
import type { CargoResponse, CargoRequest } from '@/api/cargo'
import { generateId } from '@/utils/helpers'

const COLOR_POOL = [
  '#4A90D9', // 蓝
  '#E74C3C', // 红
  '#2ECC71', // 绿
  '#F39C12', // 橙
  '#9B59B6', // 紫
  '#1ABC9C', // 青
  '#E91E63', // 粉
  '#FF9800', // 深橙
  '#795548', // 棕
  '#607D8B', // 灰蓝
]

function pickUnusedColor(existingItems: CargoResponse[]): string {
  const usedColors = new Set(existingItems.map(i => i.color).filter(Boolean))
  for (const color of COLOR_POOL) {
    if (!usedColors.has(color)) {
      return color
    }
  }
  // 如果所有颜色都被使用了，循环使用
  return COLOR_POOL[existingItems.length % COLOR_POOL.length]
}

export const useCargoStore = defineStore('cargo', () => {
  const items = ref<CargoResponse[]>([])
  const unit = ref<'CM' | 'MM' | 'INCH'>('CM')
  const loading = ref(false)

  const totalCount = computed(() => items.value.reduce((sum, i) => sum + (i.quantity || 0), 0))
  const totalWeight = computed(() => items.value.reduce((sum, i) => sum + (i.weightTotal || 0), 0))
  const totalVolume = computed(() => items.value.reduce((sum, i) => sum + (i.volume || 0), 0))

  async function loadCargos(calcId: string) {
    loading.value = true
    try {
      const res = await cargoApi.getAll(calcId)
      items.value = res.data.data
    } finally {
      loading.value = false
    }
  }

  async function addBox(calcId: string) {
    const res = await cargoApi.add(calcId, {
      name: `Box ${items.value.length + 1}`,
      cargoType: 'BOX',
      length: 10,
      width: 10,
      height: 10,
      quantity: 1,
      weightPerPiece: 1,
      color: pickUnusedColor(items.value),
      rotationAllowed: true,
      stackOnTop: true,
      stackUnder: true,
      includeInLoading: true,
      lengthUnit: unit.value,
    })
    const newItem = res.data.data
    if (newItem.id) {
      items.value.push(newItem)
    } else {
      await loadCargos(calcId)
    }
  }

  async function addCylinder(calcId: string) {
    const res = await cargoApi.add(calcId, {
      name: `Cylinder ${items.value.length + 1}`,
      cargoType: 'CYLINDRIC',
      length: 10,
      width: 10,
      height: 10,
      diameter: 10,
      quantity: 1,
      weightPerPiece: 1,
      color: '#E74C3C',
      includeInLoading: true,
      lengthUnit: unit.value,
    })
    const newItem = res.data.data
    if (newItem.id) {
      items.value.push(newItem)
    } else {
      await loadCargos(calcId)
    }
  }

  async function updateCargo(calcId: string, cargoId: string, data: Partial<CargoRequest>) {
    if (!cargoId) {
      console.warn('[cargoStore] updateCargo skipped: missing cargoId', data)
      return
    }
    const existing = items.value.find(c => c.id === cargoId)
    if (!existing) return
    const payload: CargoRequest = {
      name: data.name ?? existing.name,
      cargoType: data.cargoType ?? existing.cargoType,
      length: data.length ?? existing.length ?? undefined,
      width: data.width ?? existing.width ?? undefined,
      height: data.height ?? existing.height ?? undefined,
      diameter: data.diameter ?? existing.diameter ?? undefined,
      quantity: data.quantity ?? existing.quantity,
      weightPerPiece: data.weightPerPiece ?? existing.weightPerPiece,
      color: data.color ?? existing.color ?? undefined,
      rotationAllowed: data.rotationAllowed ?? existing.rotationAllowed,
      stackingAllowed: data.stackingAllowed ?? existing.stackingAllowed,
      stackOnTop: data.stackOnTop ?? existing.stackOnTop,
      stackUnder: data.stackUnder ?? existing.stackUnder,
      includeInLoading: data.includeInLoading ?? existing.includeInLoading,
      lengthUnit: (data.lengthUnit ?? existing.lengthUnit) as any,
      sortOrder: data.sortOrder ?? existing.sortOrder,
    }
    const res = await cargoApi.update(calcId, cargoId, payload)
    const idx = items.value.findIndex(c => c.id === cargoId)
    if (idx >= 0) {
      items.value[idx] = { ...items.value[idx], ...res.data.data, id: res.data.data.id || cargoId }
    }
  }

  async function removeCargo(calcId: string, cargoId: string) {
    await cargoApi.remove(calcId, cargoId)
    items.value = items.value.filter(c => c.id !== cargoId)
  }

  async function bulkDelete(calcId: string, ids: string[]) {
    await cargoApi.bulkDelete(calcId, ids)
    items.value = items.value.filter(c => !ids.includes(c.id))
  }

  async function importFile(calcId: string, file: File) {
    const res = await cargoApi.importFile(calcId, file)
    items.value.push(...res.data.data)
  }

  async function convertUnits(calcId: string, targetUnit: 'CM' | 'MM' | 'INCH') {
    const res = await cargoApi.convertUnits(calcId, targetUnit)
    items.value = res.data.data
    unit.value = targetUnit as any
  }

  async function sortByName(calcId: string) {
    const res = await cargoApi.sortByName(calcId)
    items.value = res.data.data
  }

  function clear() {
    items.value = []
    unit.value = 'CM'
  }

  return {
    items, unit, loading,
    totalCount, totalWeight, totalVolume,
    loadCargos, addBox, addCylinder, updateCargo,
    removeCargo, bulkDelete, importFile,
    convertUnits, sortByName, clear,
  }
})
