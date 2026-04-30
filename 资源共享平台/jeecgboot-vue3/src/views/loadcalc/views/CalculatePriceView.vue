<template>
  <div class="price-view">
    <h2>{{ $t('price.title') }}</h2>

    <ShipmentDataPanel
      :data="{
        teuCount: priceStore.teuCount || 0,
        equipmentCount: priceStore.equipmentCount || equipmentStore.list.length,
        totalWeightKg: priceStore.totalWeightKg || cargoStore.totalWeight,
        totalVolumeCbm: priceStore.totalVolumeCbm || cargoStore.totalVolume,
      }"
    />

    <div class="price-toolbar">
      <CurrencySelector v-model="priceStore.quotedCurrency" />
      <button class="btn-secondary" @click="priceStore.addRow">{{ $t('price.addPriceRow') }}</button>
    </div>

    <table class="table-base price-table">
      <thead>
        <tr>
          <th>{{ $t('price.group') }}</th>
          <th>{{ $t('price.text') }}</th>
          <th>{{ $t('price.calculationType') }}</th>
          <th>{{ $t('price.units') }}</th>
          <th>{{ $t('price.pricePerUnit') }}</th>
          <th>{{ $t('price.currency') }}</th>
          <th>{{ $t('price.roe') }}</th>
          <th>{{ $t('price.totalLocal') }}</th>
          <th>{{ $t('price.totalEUR') }}</th>
          <th></th>
        </tr>
      </thead>
      <tbody>
        <PriceRow
          v-for="(row, idx) in priceStore.rows"
          :key="row.id"
          v-model="priceStore.rows[idx]"
          @update:modelValue="priceStore.updateRow(row.id, $event)"
          @remove="priceStore.removeRow(row.id)"
        />
      </tbody>
      <tfoot>
        <tr>
          <td colspan="8" class="text-right">{{ $t('price.totalInEUR') }}:</td>
          <td colspan="2" class="total">{{ formatNumber(priceStore.totalInEUR, 2) }}</td>
        </tr>
      </tfoot>
    </table>

    <div class="bottom-form">
      <textarea v-model="priceStore.freeTextNotes" :placeholder="$t('price.freeTextNotes')" rows="3" />
      <div class="inco-row">
        <select v-model="priceStore.incoterm">
          <option v-for="t in INCOTERMS" :key="t" :value="t">{{ t }}</option>
        </select>
        <input v-model="priceStore.incotermLocation" :placeholder="$t('price.incotermLocation')" />
      </div>
    </div>

    <div class="save-bar">
      <button class="btn-primary btn-large" @click="savePrice">{{ $t('price.save') }}</button>
    </div>

    <StepNavigator prev="/result" :next-disabled="true" />
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { useCalculationStore } from '@/stores/calculation'
import { useCargoStore } from '@/stores/cargo'
import { useEquipmentStore } from '@/stores/equipment'
import { usePriceStore } from '@/stores/price'
import ShipmentDataPanel from '@/components/ShipmentDataPanel.vue'
import CurrencySelector from '@/components/CurrencySelector.vue'
import PriceRow from '@/components/PriceRow.vue'
import StepNavigator from '@/components/StepNavigator.vue'
import { INCOTERMS } from '@/utils/constants'
import { formatNumber, generateId } from '@/utils/helpers'

const calcStore = useCalculationStore()
const cargoStore = useCargoStore()
const equipmentStore = useEquipmentStore()
const priceStore = usePriceStore()

const calcId = calcStore.currentCalculationId!

onMounted(async () => {
  await priceStore.loadPrice(calcId)
  // Auto-calculate base shipping data if no price rows exist
  if (priceStore.rows.length === 0) {
    await autoCalculateBase()
  }
})

async function autoCalculateBase() {
  // Add a default freight row based on TEU count for auto-calculation
  priceStore.rows.push({
    id: generateId(),
    priceGroup: 'FREIGHT',
    description: 'Ocean Freight',
    calculationType: 'PER_TEU',
    units: priceStore.teuCount || equipmentStore.list.length,
    pricePerUnit: 0,
    currency: priceStore.quotedCurrency,
    roe: 1,
    totalLocalCurrency: 0,
    totalPriceInEur: 0,
    sortOrder: 0,
  })
  await priceStore.savePrice(calcId)
}

async function savePrice() {
  await priceStore.savePrice(calcId)
  alert('Price saved successfully!')
}
</script>

<style scoped lang="scss">
.price-view {
  padding: var(--space-md) 0;
}
.price-toolbar {
  display: flex;
  gap: var(--space-sm);
  margin-bottom: var(--space-md);
}
.price-table {
  margin-bottom: var(--space-md);
  .text-right {
    text-align: right;
    font-weight: 600;
  }
  .total {
    font-weight: 700;
    color: var(--color-primary);
    font-size: var(--font-size-lg);
  }
}
.bottom-form {
  margin-bottom: var(--space-md);
  textarea {
    width: 100%;
    padding: var(--space-sm);
    border: 1px solid var(--color-border);
    border-radius: var(--border-radius);
    margin-bottom: var(--space-sm);
  }
  .inco-row {
    display: flex;
    gap: var(--space-sm);
    select, input {
      padding: 8px;
      border: 1px solid var(--color-border);
      border-radius: var(--border-radius);
    }
  }
}
.save-bar {
  display: flex;
  justify-content: flex-end;
  margin-bottom: var(--space-xl);
}
</style>
