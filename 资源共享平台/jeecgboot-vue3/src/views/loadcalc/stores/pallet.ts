import { defineStore } from 'pinia'
import { ref } from 'vue'
import { palletApi } from '@/api/pallet'
import type { PalletConfigResponse, PalletConfigRequest } from '@/api/pallet'
import { STANDARD_PALLETS } from '@/models/pallet'

export const usePalletStore = defineStore('pallet', () => {
  const config = ref<PalletConfigResponse | null>(null)
  const selectedType = ref<string>('EPAL1_200')
  const loading = ref(false)

  async function loadConfig(calcId: string) {
    loading.value = true
    try {
      const res = await palletApi.get(calcId)
      config.value = res.data.data
      if (config.value) {
        const matched = STANDARD_PALLETS.find(p => p.name === config.value?.palletType)
        selectedType.value = matched ? matched.id : 'custom'
      }
    } finally {
      loading.value = false
    }
  }

  async function saveConfig(calcId: string, data: PalletConfigRequest) {
    const res = await palletApi.save(calcId, data)
    config.value = res.data.data
  }

  function setFromStandard(typeId: string) {
    const std = STANDARD_PALLETS.find(p => p.id === typeId)
    if (!std) return
    config.value = {
      id: '',
      palletType: std.name,
      length: std.dimensions.length,
      width: std.dimensions.width,
      height: std.dimensions.height,
      maxLoadingHeight: std.maxLoadingHeight,
      payload: std.payload,
      palletWeight: std.selfWeight,
    }
    selectedType.value = typeId
  }

  function clear() {
    config.value = null
    selectedType.value = 'EPAL1_200'
  }

  return {
    config, selectedType, loading,
    loadConfig, saveConfig, setFromStandard, clear,
  }
})
