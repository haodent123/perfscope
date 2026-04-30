import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { equipmentApi } from '@/api/equipment'
import type { EquipmentResponse, EquipmentRequest } from '@/api/equipment'
import { STANDARD_CONTAINERS } from '@/models/equipment'
import { generateId } from '@/utils/helpers'

export const useEquipmentStore = defineStore('equipment', () => {
  const list = ref<EquipmentResponse[]>([])
  const scale = ref({ length: 100, width: 100, height: 100 })
  const loading = ref(false)

  const hasEquipment = computed(() => list.value.length > 0)

  async function loadEquipments(calcId: string) {
    loading.value = true
    try {
      const res = await equipmentApi.getAll(calcId)
      list.value = res.data.data
    } finally {
      loading.value = false
    }
  }

  async function addStandard(calcId: string, type: '20GP' | '40GP' | '40HQ') {
    const std = STANDARD_CONTAINERS.find(s => s.id === type)
    if (!std) return
    const payload: EquipmentRequest = {
      name: std.name,
      isStandard: true,
      standardCode: std.id,
      doorPlacement: 'LEFT',
      length: std.dimensions.length,
      width: std.dimensions.width,
      height: std.dimensions.height,
      doorWidth: std.doorWidth,
      doorHeight: std.doorHeight,
      maxPayload: std.maxPayload,
    }
    const res = await equipmentApi.add(calcId, payload)
    const newItem = res.data.data
    if (newItem.id) {
      list.value.push(newItem)
    } else {
      // 后端未返回 id，重新加载列表以确保数据完整
      await loadEquipments(calcId)
    }
  }

  async function addCustom(calcId: string) {
    const payload: EquipmentRequest = {
      name: 'Custom Equipment',
      doorPlacement: 'LEFT',
      length: 100,
      width: 100,
      height: 100,
      maxPayload: 1000,
    }
    const res = await equipmentApi.add(calcId, payload)
    const newItem = res.data.data
    if (newItem.id) {
      list.value.push(newItem)
    } else {
      await loadEquipments(calcId)
    }
  }

  async function removeEquipment(calcId: string, eqId: string) {
    await equipmentApi.remove(calcId, eqId)
    list.value = list.value.filter(e => e.id !== eqId)
  }

  async function updateEquipment(calcId: string, eqId: string, data: Partial<EquipmentRequest>) {
    const existing = list.value.find(e => e.id === eqId)
    if (!existing) {
      console.warn(`[EquipmentStore] updateEquipment skipped: equipment ${eqId} not found in local list`)
      return
    }
    const payload: EquipmentRequest = {
      name: data.name ?? existing.name,
      doorPlacement: data.doorPlacement ?? existing.doorPlacement as any,
      length: data.length ?? existing.length,
      width: data.width ?? existing.width,
      height: data.height ?? existing.height,
      doorWidth: data.doorWidth ?? existing.doorWidth,
      doorHeight: data.doorHeight ?? existing.doorHeight,
      maxPayload: data.maxPayload ?? existing.maxPayload,
      taraWeight: data.taraWeight ?? existing.taraWeight,
      lengthScalePct: data.lengthScalePct ?? existing.lengthScalePct,
      widthScalePct: data.widthScalePct ?? existing.widthScalePct,
      heightScalePct: data.heightScalePct ?? existing.heightScalePct,
    }
    const res = await equipmentApi.update(calcId, eqId, payload)
    const idx = list.value.findIndex(e => e.id === eqId)
    if (idx >= 0) {
      // 确保 id 不会丢失（后端返回数据可能缺少 id）
      list.value[idx] = { ...list.value[idx], ...res.data.data, id: res.data.data.id || eqId }
    }
  }

  function applyScale() {
    list.value = list.value.map(e => ({
      ...e,
      lengthScalePct: scale.value.length,
      widthScalePct: scale.value.width,
      heightScalePct: scale.value.height,
    }))
  }

  async function applyScaleToAll(calcId: string) {
    const validEquipments = list.value.filter(eq => {
      if (!eq.id) {
        console.warn('[EquipmentStore] applyScaleToAll skipped equipment without id:', eq)
        return false
      }
      return true
    })
    const updates = validEquipments.map(eq =>
      updateEquipment(calcId, eq.id, {
        lengthScalePct: scale.value.length,
        widthScalePct: scale.value.width,
        heightScalePct: scale.value.height,
      })
    )
    return Promise.all(updates)
  }

  function clear() {
    list.value = []
    scale.value = { length: 100, width: 100, height: 100 }
  }

  return {
    list, scale, loading, hasEquipment,
    loadEquipments, addStandard, addCustom,
    removeEquipment, updateEquipment, applyScale, applyScaleToAll, clear,
  }
})
