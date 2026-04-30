<script setup lang="ts">
import CssDiagram from '@/components/CssDiagram.vue'

interface RotationState {
  deg0: boolean
  deg90: boolean
}

interface Props {
  standard: RotationState
  turnUp: RotationState
  turnSide: RotationState
}

const props = defineProps<Props>()

const emit = defineEmits<{
  (e: 'update:standard', value: RotationState): void
  (e: 'update:turnUp', value: RotationState): void
  (e: 'update:turnSide', value: RotationState): void
}>()

function updateStandard(field: keyof RotationState, value: boolean) {
  emit('update:standard', { ...props.standard, [field]: value })
}

function updateTurnUp(field: keyof RotationState, value: boolean) {
  emit('update:turnUp', { ...props.turnUp, [field]: value })
}

function updateTurnSide(field: keyof RotationState, value: boolean) {
  emit('update:turnSide', { ...props.turnSide, [field]: value })
}
</script>

<template>
  <div class="rotation-group">
    <div class="group">
      <div class="group-label">标准</div>
      <div class="diagrams">
        <div class="diagram-item">
          <CssDiagram :rotation-x="15" :rotation-y="30" :rotation-z="0" :disabled="!standard.deg0" />
          <label>
            <input type="checkbox" :checked="standard.deg0" @change="updateStandard('deg0', ($event.target as HTMLInputElement).checked)" />
            0°
          </label>
        </div>
        <div class="diagram-item">
          <CssDiagram :rotation-x="15" :rotation-y="120" :rotation-z="0" :disabled="!standard.deg90" />
          <label>
            <input type="checkbox" :checked="standard.deg90" @change="updateStandard('deg90', ($event.target as HTMLInputElement).checked)" />
            90°
          </label>
        </div>
      </div>
    </div>

    <div class="group">
      <div class="group-label">旋转/向上旋转</div>
      <div class="diagrams">
        <div class="diagram-item">
          <CssDiagram :rotation-x="75" :rotation-y="30" :rotation-z="0" :disabled="!turnUp.deg0" />
          <label>
            <input type="checkbox" :checked="turnUp.deg0" @change="updateTurnUp('deg0', ($event.target as HTMLInputElement).checked)" />
            0°
          </label>
        </div>
        <div class="diagram-item">
          <CssDiagram :rotation-x="75" :rotation-y="120" :rotation-z="0" :disabled="!turnUp.deg90" />
          <label>
            <input type="checkbox" :checked="turnUp.deg90" @change="updateTurnUp('deg90', ($event.target as HTMLInputElement).checked)" />
            90°
          </label>
        </div>
      </div>
    </div>

    <div class="group">
      <div class="group-label">旋转/侧向旋转</div>
      <div class="diagrams">
        <div class="diagram-item">
          <CssDiagram :rotation-x="15" :rotation-y="30" :rotation-z="75" :disabled="!turnSide.deg0" />
          <label>
            <input type="checkbox" :checked="turnSide.deg0" @change="updateTurnSide('deg0', ($event.target as HTMLInputElement).checked)" />
            0°
          </label>
        </div>
        <div class="diagram-item">
          <CssDiagram :rotation-x="15" :rotation-y="120" :rotation-z="75" :disabled="!turnSide.deg90" />
          <label>
            <input type="checkbox" :checked="turnSide.deg90" @change="updateTurnSide('deg90', ($event.target as HTMLInputElement).checked)" />
            90°
          </label>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped lang="scss">
.rotation-group {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  padding: 8px;
  background: #f5f5f5;
  border-radius: var(--border-radius);

  .group {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 8px;

    .group-label {
      font-size: 12px;
      color: var(--color-text-secondary);
      text-align: center;
      font-weight: 500;
    }

    .diagrams {
      display: flex;
      gap: 16px;

      .diagram-item {
        display: flex;
        flex-direction: column;
        align-items: center;
        gap: 6px;

        label {
          font-size: 12px;
          color: var(--color-text-secondary);
        }
      }
    }
  }
}
</style>
