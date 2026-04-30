<template>
  <div ref="containerRef" class="three-container" />
</template>

<script setup lang="ts">
import { ref, watch, onMounted, nextTick } from 'vue'
import { useThreeScene } from '@/composables/useThreeScene'

const props = defineProps<{
  placements: any[]
  equipment: { dimensions: { length: number; width: number; height: number } }
  cargos: any[]
  animationStep: number
}>()

const containerRef = ref<HTMLDivElement>()
const { initScene, addCargoMesh, clearCargoMeshes } = useThreeScene(containerRef)

onMounted(async () => {
  await nextTick()
  if (props.equipment && containerRef.value) {
    initScene(props.equipment)
    // Initial render based on current step
    updateMeshes(props.animationStep)
  }
})

function updateMeshes(step: number) {
  clearCargoMeshes()
  for (let i = 0; i < step && i < props.placements.length; i++) {
    const p = props.placements[i]
    const cargo = props.cargos.find((c: any) => c.id === p.cargoId)
    addCargoMesh(p, cargo?.color || '#4A90D9')
  }
}

watch(() => props.animationStep, (step) => {
  updateMeshes(step)
})
</script>

<style scoped lang="scss">
.three-container {
  width: 100%;
  height: calc(100vh - 200px);
  min-height: 400px;
  background: var(--color-bg-alt);
  border-radius: var(--border-radius-lg);
  overflow: hidden;
}
</style>
