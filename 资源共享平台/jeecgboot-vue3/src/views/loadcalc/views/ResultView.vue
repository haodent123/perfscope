<template>
  <div class="result-view">
    <div class="stats-bar">
      <StatCard :label="$t('result.total')" :value="result?.totalPieces || 0" />
      <StatCard :label="$t('result.weight')" :value="formatNumber(result?.totalWeightKg || 0) + ' kg'" />
      <StatCard :label="$t('result.volume')" :value="formatNumber(result?.totalVolumeCbm || 0, 4) + ' CBM'" />
      <StatCard :label="$t('result.utilization')" :value="formatNumber(result?.spaceUtilizationPct || 0, 3) + '%'" />
    </div>

    <div class="main-panel">
      <div class="three-wrapper">
        <template v-if="result?.placedCargos?.length">
          <img :src="isometricImageUrl" class="isometric-image" alt="2D Isometric View" />
        </template>
        <div v-else class="no-result">
          <p>No 3D data available. Please run calculation first.</p>
          <button class="btn-primary" @click="runCalc">Run Calculation</button>
        </div>
      </div>

      <aside class="sidebar">
        <AnimationControls
          v-model="animationStep"
          :max-step="(result?.placedCargos?.length || 0)"
          @play="play"
          @pause="pause"
          @reset="reset"
        />
        <div class="actions">
          <button class="btn-secondary" @click="exportPDF" :disabled="isExporting">
            {{ isExporting ? `Exporting ${progress}%...` : $t('result.pdfExport') }}
          </button>
          <button class="btn-secondary" @click="copyShareLink">{{ $t('result.shareLink') }}</button>
        </div>
        <PlacementTable :placements="result?.placedCargos || []" />
      </aside>
    </div>

    <StepNavigator prev="/packing" next="/price" :can-next="true" />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { useCalculationStore } from '@/stores/calculation'
import { useCargoStore } from '@/stores/cargo'
import { useEquipmentStore } from '@/stores/equipment'
import { calculationApi } from '@/api/calculation'
import { cargoApi } from '@/api/cargo'
import StatCard from '@/components/StatCard.vue'

import AnimationControls from '@/components/AnimationControls.vue'
import PlacementTable from '@/components/PlacementTable.vue'
import StepNavigator from '@/components/StepNavigator.vue'
import { usePdfExport } from '@/composables/usePdfExport'
import { formatNumber } from '@/utils/helpers'
import { renderIsometric } from '@/utils/IsometricRenderer'

const calcStore = useCalculationStore()
const cargoStore = useCargoStore()
const equipmentStore = useEquipmentStore()
const result = ref<any>(null)
const animationStep = ref(0)

const { exportToPdf, isExporting, progress } = usePdfExport()

const equipmentFor3D = computed(() => {
  const eq = equipmentStore.list[0]
  if (!eq) return { dimensions: { length: 1200, width: 240, height: 260 } }
  return {
    dimensions: {
      length: eq.effectiveLength || eq.length,
      width: eq.effectiveWidth || eq.width,
      height: eq.effectiveHeight || eq.height,
    },
  }
})

const calcId = calcStore.currentCalculationId!

onMounted(async () => {
  if (!equipmentStore.list.length) {
    await equipmentStore.loadEquipments(calcId)
  }
  await loadResult()
  // Auto-play animation when result is loaded
  if (result.value?.placedCargos?.length) {
    play()
  }
})

async function loadResult() {
  try {
    const res = await calculationApi.getLoadingResult(calcId)
    result.value = res.data.data
    calcStore.hasResult = true
  } catch {
    // Not calculated yet
  }
}

async function runCalc() {
  await calcStore.runCalculation()
  await loadResult()
}

const isometricOptions = computed(() => {
  if (!result.value?.placedCargos?.length) return null
  const eq = equipmentStore.list[0]
  const equipment = eq
    ? {
        length: eq.effectiveLength || eq.length || 1200,
        width: eq.effectiveWidth || eq.width || 240,
        height: eq.effectiveHeight || eq.height || 260,
        name: eq.name,
      }
    : { length: 1200, width: 240, height: 260, name: 'Container' }

  const step = animationStep.value
  const cargos = result.value.placedCargos.slice(0, step).map((p: any) => ({
    cargoId: p.cargoId,
    cargoName: p.cargoName,
    posX: p.posX,
    posY: p.posY,
    posZ: p.posZ,
    length: p.length,
    width: p.width,
    height: p.height,
    color: p.color || '#4A90D9',
  }))

  return {
    width: 1400,
    height: 950,
    equipment,
    cargos,
    showDimensions: true,
  }
})

const isometricImageUrl = computed(() => {
  if (!isometricOptions.value) return ''
  const canvas = renderIsometric(isometricOptions.value)
  return canvas.toDataURL('image/jpeg', 0.85)
})

let playTimer: ReturnType<typeof setInterval> | null = null

function play() {
  if (playTimer) return
  animationStep.value = 0
  playTimer = setInterval(() => {
    if (animationStep.value < (result.value?.placedCargos?.length || 0)) {
      animationStep.value++
    } else {
      stopPlay()
    }
  }, 600)
}

function stopPlay() {
  if (playTimer) {
    clearInterval(playTimer)
    playTimer = null
  }
}

function pause() {
  stopPlay()
}

function reset() {
  stopPlay()
  animationStep.value = 0
}

async function exportPDF() {
  // Load all data needed for PDF
  const [calcRes, resultsRes, cargosRes] = await Promise.all([
    calculationApi.getById(calcId),
    calculationApi.getAllLoadingResults(calcId),
    cargoApi.getAll(calcId),
  ])

  const calc = calcRes.data.data
  const results = resultsRes.data.data || []
  const cargos = cargosRes.data.data || []

  // Map to PDF format
  const pdfData = {
    referenceNo: calc.referenceNo || '',
    createdAt: calc.createdAt || '',
    cargos: cargos.map((c: any) => ({
      id: c.id,
      name: c.name,
      length: c.length,
      width: c.width,
      height: c.height,
      weightPerPiece: c.weightPerPiece,
      quantity: c.quantity,
      color: c.color,
    })),
    results: results.map((r: any) => {
      // Calculate floor length used
      const floorLength = r.placedCargos?.length
        ? Math.max(...r.placedCargos.map((p: any) => (p.posX || 0) + (p.length || 0)))
        : 0
      return {
        containerIndex: r.containerIndex || 0,
        equipmentName: r.equipmentName || 'Container',
        equipmentDimensions: (() => {
          const eq = equipmentStore.list.find((e: any) => e.id === r.equipmentId) || equipmentStore.list[0]
          return eq
            ? {
                length: eq.effectiveLength || eq.length || 1200,
                width: eq.effectiveWidth || eq.width || 240,
                height: eq.effectiveHeight || eq.height || 260,
              }
            : { length: 1200, width: 240, height: 260 }
        })(),
        totalPieces: r.totalPieces || 0,
        totalWeightKg: r.totalWeightKg || 0,
        totalVolumeCbm: r.totalVolumeCbm || 0,
        floorLengthUsed: floorLength,
        placedCargos: (r.placedCargos || []).map((p: any) => ({
          cargoId: p.cargoId,
          cargoName: p.cargoName,
          pieceNo: p.pieceNo,
          posX: p.posX,
          posY: p.posY,
          posZ: p.posZ,
          length: p.length,
          width: p.width,
          height: p.height,
          weight: p.weight,
          color: p.color,
        })),
      }
    }),
  }

  await exportToPdf(pdfData)
}

async function copyShareLink() {
  const res = await calculationApi.getShareUrl(calcId)
  const token = res.data.data.shareToken
  const url = window.location.origin + '/loadcalc/share/' + token
  await navigator.clipboard.writeText(url)
  alert('分享链接已复制到剪贴板！')
}
</script>

<style scoped lang="scss">
.result-view {
  padding: var(--space-md) 0;
}
.stats-bar {
  display: flex;
  gap: var(--space-md);
  margin-bottom: var(--space-md);
}
.main-panel {
  display: flex;
  gap: var(--space-md);
}
.three-wrapper {
  flex: 1;
  min-width: 0;
}
.no-result {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 400px;
  background: var(--color-bg-alt);
  border-radius: var(--border-radius-lg);
}
.sidebar {
  flex: 0 0 360px;
  display: flex;
  flex-direction: column;
  gap: var(--space-md);
}
.actions {
  display: flex;
  gap: var(--space-sm);
}
.isometric-image {
  width: 100%;
  height: auto;
  display: block;
  border-radius: var(--border-radius-lg, 8px);
}
</style>
