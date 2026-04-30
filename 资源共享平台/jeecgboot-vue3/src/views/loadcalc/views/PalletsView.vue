<template>
  <div class="pallets-view">
    <h2>{{ $t('pallets.title') }}</h2>
    <div class="pallet-selector">
      <label>{{ $t('pallets.selectType') }}</label>
      <select v-model="palletStore.selectedType" @change="onSelectType">
        <option v-for="p in STANDARD_PALLETS" :key="p.id" :value="p.id">{{ p.name }}</option>
        <option value="custom">用户定义的</option>
      </select>
    </div>
    <div v-if="palletStore.config" class="pallet-form">
      <DimensionInput v-model="palletStore.config.length" :label="$t('pallets.length')" />
      <DimensionInput v-model="palletStore.config.width" :label="$t('pallets.width')" />
      <DimensionInput v-model="palletStore.config.height" :label="$t('pallets.height')" />
      <DimensionInput v-model="palletStore.config.maxLoadingHeight" :label="$t('pallets.maxLoadingHeight')" />
      <DimensionInput v-model="palletStore.config.payload" :label="$t('pallets.payload')" />
      <DimensionInput v-model="palletStore.config.palletWeight" :label="$t('pallets.palletWeight')" />
    </div>
    <StepNavigator prev="/loading" next="/equipment" :can-next="true" @next="onNext" />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useCalculationStore } from '@/stores/calculation'
import { usePalletStore } from '@/stores/pallet'
import { STANDARD_PALLETS } from '@/models/pallet'
import DimensionInput from '@/components/DimensionInput.vue'
import StepNavigator from '@/components/StepNavigator.vue'

const calcStore = useCalculationStore()
const palletStore = usePalletStore()

const calcId = calcStore.currentCalculationId!

onMounted(async () => {
  await palletStore.loadConfig(calcId)
  if (!palletStore.config) {
    onSelectType()
  }
})

async function onNext() {
  if (palletStore.config) {
    await palletStore.saveConfig(calcId, palletStore.config)
  }
}

function onSelectType() {
  if (palletStore.selectedType === 'custom') {
    palletStore.config = {
      id: '',
      palletType: '用户定义的',
      length: 100,
      width: 100,
      height: 10,
      maxLoadingHeight: 150,
      payload: 1000,
      palletWeight: 20,
    }
  } else {
    palletStore.setFromStandard(palletStore.selectedType)
  }
}
</script>

<style scoped lang="scss">
.pallets-view {
  padding: var(--space-md) 0;
}
.pallet-selector {
  margin: var(--space-md) 0;
  select {
    padding: 8px;
    border: 1px solid var(--color-border);
    border-radius: var(--border-radius);
    margin-left: var(--space-sm);
    min-width: 220px;
  }
}
.pallet-form {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: var(--space-md);
}
</style>
