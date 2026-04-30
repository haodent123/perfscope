<template>
  <div class="start-view">
    <div class="hero-section">
      <h1>{{ $t('start.title') }}</h1>
      <p>{{ $t('start.description') }}</p>
      <div class="hero-image">🚢</div>
    </div>
    <div class="action-panel">
      <input
        v-model="reference"
        class="reference-input"
        :placeholder="$t('start.referencePlaceholder')"
      />
      <button class="btn-primary btn-large" @click="onStart">
        {{ $t('start.startCalculation') }}
      </button>
      <button class="btn-secondary btn-large" @click="onNew">
        {{ $t('start.createNew') }}
      </button>
      <button class="btn-secondary btn-large" @click="router.push('/history')">
        {{ $t('start.history') || '历史记录' }}
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useCalculationStore } from '@/stores/calculation'
import { useCargoStore } from '@/stores/cargo'
import { useEquipmentStore } from '@/stores/equipment'
import { usePalletStore } from '@/stores/pallet'
import { usePackingStore } from '@/stores/packing'
import { usePriceStore } from '@/stores/price'

const router = useRouter()
const calcStore = useCalculationStore()
const cargoStore = useCargoStore()
const equipmentStore = useEquipmentStore()
const palletStore = usePalletStore()
const packingStore = usePackingStore()
const priceStore = usePriceStore()

const reference = ref('')

async function onStart() {
  cargoStore.clear()
  equipmentStore.clear()
  palletStore.clear()
  packingStore.clear()
  priceStore.clear()
  await calcStore.createTask(reference.value || undefined)
  router.push('/cargo')
}

function onNew() {
  calcStore.reset()
  cargoStore.clear()
  equipmentStore.clear()
  palletStore.clear()
  packingStore.clear()
  priceStore.clear()
  reference.value = ''
}
</script>

<style scoped lang="scss">
.start-view {
  display: flex;
  gap: var(--space-xl);
  align-items: center;
  min-height: 60vh;
}
.hero-section {
  flex: 1;
  h1 {
    font-size: var(--font-size-xxl);
    margin-bottom: var(--space-md);
  }
  p {
    color: var(--color-text-secondary);
    margin-bottom: var(--space-lg);
  }
  .hero-image {
    font-size: 120px;
    text-align: center;
  }
}
.action-panel {
  flex: 0 0 360px;
  display: flex;
  flex-direction: column;
  gap: var(--space-md);
  .reference-input {
    padding: 12px;
    border: 1px solid var(--color-border);
    border-radius: var(--border-radius);
    font-size: var(--font-size-base);
  }
  .btn-large {
    padding: 14px;
    font-size: var(--font-size-lg);
  }
}
</style>
