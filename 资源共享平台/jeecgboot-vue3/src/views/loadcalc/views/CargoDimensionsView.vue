<template>
  <div class="cargo-view">
    <h2>{{ $t('cargo.title') }}</h2>
    <CargoActionCards
      @add-box="addBox"
      @import="showImport = true"
    />
    <CargoToolbar
      v-model="cargoStore.unit"
      @sort="cargoStore.sortByName(calcId)"
      @bulk-delete="bulkDelete"
    />
    <CargoList
      :items="cargoStore.items"
      :unit="cargoStore.unit"
      @update="onUpdate"
      @remove="onRemove"
    />
    <StepNavigator
      prev="/"
      next="/loading"
      :can-next="cargoStore.totalCount > 0"
    />

    <ModalDialog v-model="showImport" title="Import Data">
      <input type="file" accept=".xlsx,.csv,.pdf" @change="onFileChange" />
      <p class="hint">Supported formats: Excel (.xlsx), CSV, PDF packing list</p>
    </ModalDialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useCalculationStore } from '@/stores/calculation'
import { useCargoStore } from '@/stores/cargo'
import CargoActionCards from '@/components/CargoActionCards.vue'
import CargoToolbar from '@/components/CargoToolbar.vue'
import CargoList from '@/components/CargoList.vue'
import StepNavigator from '@/components/StepNavigator.vue'
import ModalDialog from '@/components/ModalDialog.vue'
import type { CargoRequest } from '@/api/cargo'

const calcStore = useCalculationStore()
const cargoStore = useCargoStore()
const showImport = ref(false)

const calcId = calcStore.currentCalculationId!

onMounted(() => {
  if (calcId) cargoStore.loadCargos(calcId)
})

async function addBox() {
  await cargoStore.addBox(calcId)
  calcStore.cargoCount = cargoStore.totalCount
}

async function onUpdate(id: string, data: any) {
  await cargoStore.updateCargo(calcId, id, data)
}

async function onRemove(id: string) {
  await cargoStore.removeCargo(calcId, id)
  calcStore.cargoCount = cargoStore.totalCount
}

async function bulkDelete() {
  const ids = cargoStore.items.filter(c => !c.includeInLoading).map(c => c.id)
  if (ids.length) {
    await cargoStore.bulkDelete(calcId, ids)
    calcStore.cargoCount = cargoStore.totalCount
  }
}

async function onFileChange(e: Event) {
  const file = (e.target as HTMLInputElement).files?.[0]
  if (!file) return
  await cargoStore.importFile(calcId, file)
  showImport.value = false
  calcStore.cargoCount = cargoStore.totalCount
}
</script>

<style scoped lang="scss">
.cargo-view {
  padding: var(--space-md) 0;
}
.hint {
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
  margin-top: var(--space-sm);
}
</style>
