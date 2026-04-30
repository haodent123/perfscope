import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { calculationApi } from '@/api/calculation'
import type { CalculationResponse } from '@/api/calculation'

const STORAGE_KEY = 'p2p_calculation_id'

function getStoredId(): string | null {
  try {
    return localStorage.getItem(STORAGE_KEY)
  } catch {
    return null
  }
}

function setStoredId(id: string | null) {
  try {
    if (id) localStorage.setItem(STORAGE_KEY, id)
    else localStorage.removeItem(STORAGE_KEY)
  } catch { /* ignore */ }
}

export const useCalculationStore = defineStore('calculation', () => {
  const currentCalculationId = ref<string | null>(getStoredId())
  const currentCalculation = ref<CalculationResponse | null>(null)
  const loading = ref(false)
  const error = ref<string | null>(null)
  const hasResult = ref(false)
  const cargoCount = ref(0)
  const equipmentCount = ref(0)
  const loadingMode = ref<'BULK_CARGO' | 'ON_PALLETS' | null>(null)

  const isDraft = computed(() => !currentCalculationId.value)

  async function createTask(reference?: string) {
    loading.value = true
    error.value = null
    try {
      const res = await calculationApi.create({ referenceNo: reference })
      currentCalculation.value = res.data.data
      currentCalculationId.value = res.data.data.id
      setStoredId(res.data.data.id)
      cargoCount.value = 0
      equipmentCount.value = 0
      hasResult.value = false
      loadingMode.value = null
      return res.data.data
    } catch (e: any) {
      error.value = e.response?.data?.message || 'Failed to create calculation'
      throw e
    } finally {
      loading.value = false
    }
  }

  async function loadTask(id: string) {
    loading.value = true
    try {
      const res = await calculationApi.getById(id)
      currentCalculation.value = res.data.data
      currentCalculationId.value = res.data.data.id
      setStoredId(res.data.data.id)
      cargoCount.value = res.data.data.cargoCount
      equipmentCount.value = res.data.data.equipmentCount
      hasResult.value = res.data.data.hasResult
      loadingMode.value = res.data.data.loadingMode as any
    } finally {
      loading.value = false
    }
  }

  async function setLoadingMode(mode: 'BULK_CARGO' | 'ON_PALLETS') {
    if (!currentCalculationId.value) return
    await calculationApi.setLoadingMode(currentCalculationId.value, mode)
    loadingMode.value = mode
    currentCalculation.value && (currentCalculation.value.loadingMode = mode)
  }

  async function runCalculation() {
    if (!currentCalculationId.value) return
    loading.value = true
    try {
      await calculationApi.calculateLoading(currentCalculationId.value)
      hasResult.value = true
    } finally {
      loading.value = false
    }
  }

  async function loadList() {
    loading.value = true
    try {
      const res = await calculationApi.getList()
      return res.data.data
    } catch (e: any) {
      error.value = e.response?.data?.message || 'Failed to load calculations'
      throw e
    } finally {
      loading.value = false
    }
  }

  async function deleteCalculation(id: string) {
    loading.value = true
    try {
      await calculationApi.delete(id)
      if (currentCalculationId.value === id) {
        reset()
      }
    } catch (e: any) {
      error.value = e.response?.data?.message || 'Failed to delete calculation'
      throw e
    } finally {
      loading.value = false
    }
  }

  function reset() {
    currentCalculationId.value = null
    currentCalculation.value = null
    hasResult.value = false
    cargoCount.value = 0
    equipmentCount.value = 0
    loadingMode.value = null
    setStoredId(null)
  }

  return {
    currentCalculationId,
    currentCalculation,
    loading,
    error,
    hasResult,
    cargoCount,
    equipmentCount,
    loadingMode,
    isDraft,
    createTask,
    loadTask,
    setLoadingMode,
    runCalculation,
    loadList,
    deleteCalculation,
    reset,
  }
})
