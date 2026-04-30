<template>
  <div class="loading-view">
    <h2>{{ $t('loading.title') }}</h2>
    <div class="mode-cards">
      <ModeCard
        :title="$t('loading.bulkCargo')"
        :desc="$t('loading.bulkDesc')"
        :selected="mode === 'BULK_CARGO'"
        @click="selectMode('BULK_CARGO')"
      />
      <ModeCard
        :title="$t('loading.onPallets')"
        :desc="$t('loading.palletDesc')"
        :selected="mode === 'ON_PALLETS'"
        @click="selectMode('ON_PALLETS')"
      />
    </div>
    <StepNavigator
      prev="/cargo"
      :next="nextRoute"
      :can-next="!!mode"
    />
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useCalculationStore } from '@/stores/calculation'
import ModeCard from '@/components/ModeCard.vue'
import StepNavigator from '@/components/StepNavigator.vue'

const calcStore = useCalculationStore()

const mode = computed({
  get: () => calcStore.loadingMode,
  set: (v) => {},
})

const nextRoute = computed(() => mode.value === 'ON_PALLETS' ? '/pallets' : '/equipment')

async function selectMode(m: 'BULK_CARGO' | 'ON_PALLETS') {
  await calcStore.setLoadingMode(m)
}
</script>

<style scoped lang="scss">
.loading-view {
  padding: var(--space-md) 0;
}
.mode-cards {
  display: flex;
  gap: var(--space-xl);
  margin-top: var(--space-xl);
}
</style>
