import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { priceApi } from '@/api/price'
import type { PriceRowResponse, PriceCalculationResponse, PriceCalculationRequest } from '@/api/price'
import { generateId } from '@/utils/helpers'

export const usePriceStore = defineStore('price', () => {
  const rows = ref<PriceRowResponse[]>([])
  const quotedCurrency = ref('EUR')
  const incoterm = ref<string>('')
  const incotermLocation = ref('')
  const freeTextNotes = ref('')
  const totalEUR = ref(0)
  const teuCount = ref(0)
  const equipmentCount = ref(0)
  const totalWeightKg = ref(0)
  const totalVolumeCbm = ref(0)
  const loading = ref(false)

  const totalInEUR = computed(() => {
    return rows.value.reduce((sum, r) => sum + (r.totalPriceInEur || 0), 0)
  })

  async function loadPrice(calcId: string) {
    loading.value = true
    try {
      const res = await priceApi.get(calcId)
      const data = res.data.data
      rows.value = data.priceRows || []
      quotedCurrency.value = data.quotedCurrency || 'EUR'
      incoterm.value = data.incoterm || ''
      incotermLocation.value = data.incotermLocation || ''
      freeTextNotes.value = data.freeTextNotes || ''
      totalEUR.value = data.totalInEur || 0
      teuCount.value = data.teuCount || 0
      equipmentCount.value = data.equipmentCount || 0
      totalWeightKg.value = data.totalWeightKg || 0
      totalVolumeCbm.value = data.totalVolumeCbm || 0
    } catch {
      // Not found is ok
    } finally {
      loading.value = false
    }
  }

  async function savePrice(calcId: string) {
    const payload: PriceCalculationRequest = {
      quotedCurrency: quotedCurrency.value,
      freeTextNotes: freeTextNotes.value,
      incoterm: incoterm.value || null as any,
      incotermLocation: incotermLocation.value,
      priceRows: rows.value.map((r, i) => ({
        id: r.id,
        priceGroup: r.priceGroup as any,
        description: r.description,
        calculationType: r.calculationType as any,
        units: r.units,
        pricePerUnit: r.pricePerUnit,
        currency: r.currency,
        roe: r.roe,
        sortOrder: i,
      })),
    }
    const res = await priceApi.calculate(calcId, payload)
    const data = res.data.data
    rows.value = data.priceRows
    totalEUR.value = data.totalInEur
    teuCount.value = data.teuCount || 0
    equipmentCount.value = data.equipmentCount || 0
    totalWeightKg.value = data.totalWeightKg || 0
    totalVolumeCbm.value = data.totalVolumeCbm || 0
  }

  function addRow() {
    rows.value.push({
      id: generateId(),
      priceGroup: 'FREIGHT',
      description: '',
      calculationType: 'MANUAL',
      units: 1,
      pricePerUnit: 0,
      currency: quotedCurrency.value,
      roe: 1,
      totalLocalCurrency: 0,
      totalPriceInEur: 0,
      sortOrder: rows.value.length,
    })
  }

  function removeRow(id: string) {
    rows.value = rows.value.filter(r => r.id !== id)
  }

  function updateRow(id: string, patch: Partial<PriceRowResponse>) {
    const idx = rows.value.findIndex(r => r.id === id)
    if (idx >= 0) {
      rows.value[idx] = { ...rows.value[idx], ...patch }
      // Auto-calculate
      const row = rows.value[idx]
      row.totalLocalCurrency = row.units * row.pricePerUnit
      row.totalPriceInEur = row.roe > 0 ? row.totalLocalCurrency / row.roe : 0
    }
  }

  function clear() {
    rows.value = []
    quotedCurrency.value = 'EUR'
    incoterm.value = ''
    incotermLocation.value = ''
    freeTextNotes.value = ''
    totalEUR.value = 0
  }

  return {
    rows, quotedCurrency, incoterm, incotermLocation,
    freeTextNotes, totalEUR, teuCount, equipmentCount,
    totalWeightKg, totalVolumeCbm, loading, totalInEUR,
    loadPrice, savePrice, addRow, removeRow, updateRow, clear,
  }
})
