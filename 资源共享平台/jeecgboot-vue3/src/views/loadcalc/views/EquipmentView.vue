<template>
  <div class="equipment-view">
    <EquipmentToolbar
      @add-standard="addStandard"
      @add-custom="addCustom"
    />

    <div class="table-wrapper">
      <EquipmentTable
        :equipments="equipmentStore.list"
        :scale="equipmentStore.scale"
        :show-tara="showTara"
        @update="onUpdate"
        @remove="removeEquipment"
      />
    </div>

    <ActionBar
      @add-custom="addCustom"
      @toggle-tara="showTara = !showTara"
    />

    <ScaleSliderPanel v-model="equipmentStore.scale" />

    <StepNavigator
      prev="/pallets"
      next="/packing"
      :can-next="equipmentStore.hasEquipment"
      manual-next
      @next="onNext"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useCalculationStore } from '@/stores/calculation'
import { useEquipmentStore } from '@/stores/equipment'
import StepNavigator from '@/components/StepNavigator.vue'
import EquipmentToolbar from '@/components/EquipmentToolbar.vue'
import EquipmentTable from '@/components/EquipmentTable.vue'
import ActionBar from '@/components/ActionBar.vue'
import ScaleSliderPanel from '@/components/ScaleSliderPanel.vue'

const router = useRouter()
const calcStore = useCalculationStore()
const equipmentStore = useEquipmentStore()
const showTara = ref(false)
const calcId = calcStore.currentCalculationId!

onMounted(() => {
  equipmentStore.loadEquipments(calcId)
})

async function addStandard(type: '20GP' | '40GP' | '40HQ') {
  await equipmentStore.addStandard(calcId, type)
  calcStore.equipmentCount = equipmentStore.list.length
}

async function addCustom() {
  await equipmentStore.addCustom(calcId)
  calcStore.equipmentCount = equipmentStore.list.length
}

async function onUpdate(eqId: string, data: any) {
  await equipmentStore.updateEquipment(calcId, eqId, data)
}

async function removeEquipment(eqId: string) {
  await equipmentStore.removeEquipment(calcId, eqId)
  calcStore.equipmentCount = equipmentStore.list.length
}

async function onNext() {
  // Save scale values to all equipments before navigating
  await equipmentStore.applyScaleToAll(calcId)
  router.push('/packing')
}
</script>

<style scoped lang="scss">
.equipment-view {
  padding: var(--space-md);
  max-width: var(--content-max-width);
  margin: 0 auto;
  padding-bottom: calc(var(--navigator-height) + var(--space-lg));
}
.table-wrapper {
  overflow-x: auto;
}
</style>
