<script setup lang="ts">
import { computed } from 'vue'
import type { PackingRuleResponse } from '@/api/packing'

interface Props {
  rules: PackingRuleResponse[]
}

const props = defineProps<Props>()

const emit = defineEmits<{
  (e: 'update', field: string, value: boolean): void
}>()

function onChange(field: string, event: Event) {
  const target = event.target as HTMLInputElement
  emit('update', field, target.checked)
}

// Compute "all checked" state for each field based on all rules
const allStandard0 = computed(() =>
  props.rules.length > 0 && props.rules.every(r => r.rotationStandard?.deg0)
)
const allStandard90 = computed(() =>
  props.rules.length > 0 && props.rules.every(r => r.rotationStandard?.deg90)
)
const allTurnUp0 = computed(() =>
  props.rules.length > 0 && props.rules.every(r => r.rotationTurnUp?.deg0)
)
const allTurnUp90 = computed(() =>
  props.rules.length > 0 && props.rules.every(r => r.rotationTurnUp?.deg90)
)
const allTurnSide0 = computed(() =>
  props.rules.length > 0 && props.rules.every(r => r.rotationTurnSide?.deg0)
)
const allTurnSide90 = computed(() =>
  props.rules.length > 0 && props.rules.every(r => r.rotationTurnSide?.deg90)
)
const allNoOverstack = computed(() =>
  props.rules.length > 0 && props.rules.every(r => r.noOverstack)
)
const allNoUnderstack = computed(() =>
  props.rules.length > 0 && props.rules.every(r => r.noUnderstack)
)
</script>

<template>
  <div class="bulk-settings-bar">
    <!-- Left column -->
    <div class="bulk-settings-bar__left">
      <span class="bulk-settings-bar__label">为所有货物设置相同的设置:</span>
    </div>

    <!-- Middle column — rotation settings -->
    <div class="bulk-settings-bar__middle">
      <div class="bulk-settings-bar__group">
        <span class="bulk-settings-bar__group-label">标准</span>
        <label class="bulk-settings-bar__checkbox">
          <input
            type="checkbox"
            :checked="allStandard0"
            @change="onChange('rotationStandard.deg0', $event)"
          />
          <span>0°</span>
        </label>
        <label class="bulk-settings-bar__checkbox">
          <input
            type="checkbox"
            :checked="allStandard90"
            @change="onChange('rotationStandard.deg90', $event)"
          />
          <span>90°</span>
        </label>
      </div>

      <div class="bulk-settings-bar__group">
        <span class="bulk-settings-bar__group-label">旋转/向上旋转</span>
        <label class="bulk-settings-bar__checkbox">
          <input
            type="checkbox"
            :checked="allTurnUp0"
            @change="onChange('rotationTurnUp.deg0', $event)"
          />
          <span>0°</span>
        </label>
        <label class="bulk-settings-bar__checkbox">
          <input
            type="checkbox"
            :checked="allTurnUp90"
            @change="onChange('rotationTurnUp.deg90', $event)"
          />
          <span>90°</span>
        </label>
      </div>

      <div class="bulk-settings-bar__group">
        <span class="bulk-settings-bar__group-label">旋转/侧向旋转</span>
        <label class="bulk-settings-bar__checkbox">
          <input
            type="checkbox"
            :checked="allTurnSide0"
            @change="onChange('rotationTurnSide.deg0', $event)"
          />
          <span>0°</span>
        </label>
        <label class="bulk-settings-bar__checkbox">
          <input
            type="checkbox"
            :checked="allTurnSide90"
            @change="onChange('rotationTurnSide.deg90', $event)"
          />
          <span>90°</span>
        </label>
      </div>
    </div>

    <!-- Right column — stacking limits -->
    <div class="bulk-settings-bar__right">
      <label class="bulk-settings-bar__checkbox bulk-settings-bar__checkbox--stack">
        <input
          type="checkbox"
          :checked="allNoOverstack"
          @change="onChange('noOverstack', $event)"
        />
        <span>禁止堆叠</span>
      </label>
      <label class="bulk-settings-bar__checkbox bulk-settings-bar__checkbox--stack">
        <input
          type="checkbox"
          :checked="allNoUnderstack"
          @change="onChange('noUnderstack', $event)"
        />
        <span>禁止被堆叠</span>
      </label>
    </div>
  </div>
</template>

<style scoped lang="scss">
.bulk-settings-bar {
  display: grid;
  grid-template-columns: 200px 1fr 200px;
  gap: 16px;
  padding: 12px 16px;
  border-bottom: 2px solid #ddd;
  background: #f8f9fa;
  align-items: center;

  &__left {
    display: flex;
    align-items: center;
  }

  &__label {
    font-size: 14px;
    font-weight: 500;
    color: var(--color-text-primary);
  }

  &__middle {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 16px;
  }

  &__group {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 6px;
  }

  &__group-label {
    font-size: 12px;
    color: var(--color-text-secondary);
    text-align: center;
    margin-bottom: 2px;
  }

  &__right {
    display: flex;
    flex-direction: column;
    gap: 8px;
    justify-content: center;
    align-items: flex-start;
    padding-left: 16px;
  }

  &__checkbox {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 13px;
    cursor: pointer;

    input[type='checkbox'] {
      cursor: pointer;
    }

    &--stack {
      justify-content: flex-start;
    }
  }
}
</style>
