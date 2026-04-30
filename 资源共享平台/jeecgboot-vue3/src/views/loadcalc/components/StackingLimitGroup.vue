<script setup lang="ts">
interface Props {
  noOverstack: boolean
  noUnderstack: boolean
}

defineProps<Props>()

defineEmits<{
  (e: 'update:noOverstack', value: boolean): void
  (e: 'update:noUnderstack', value: boolean): void
}>()
</script>

<template>
  <div class="stacking-limit-group">
    <div class="limit-item">
      <div class="diagram-box">
        <div class="box" :class="{ disabled: !noOverstack }"></div>
        <div class="forbidden forbidden-top">🚫</div>
      </div>
      <label>
        <input type="checkbox" :checked="noOverstack" @change="$emit('update:noOverstack', ($event.target as HTMLInputElement).checked)" />
        不允许在此货物上方堆叠
      </label>
    </div>
    <div class="limit-item">
      <div class="diagram-box">
        <div class="box" :class="{ disabled: !noUnderstack }"></div>
        <div class="forbidden forbidden-bottom">🚫</div>
      </div>
      <label>
        <input type="checkbox" :checked="noUnderstack" @change="$emit('update:noUnderstack', ($event.target as HTMLInputElement).checked)" />
        不允许在此货物下方堆叠
      </label>
    </div>
  </div>
</template>

<style scoped lang="scss">
.stacking-limit-group {
  display: flex;
  flex-direction: column;
  gap: 20px;
  padding: 8px;

  .limit-item {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 10px;
  }

  .diagram-box {
    position: relative;
    width: 52px;
    height: 52px;
    display: flex;
    align-items: center;
    justify-content: center;
    background: #f5f5f5;
    border: 1px solid #ddd;
    border-radius: 4px;

    .box {
      width: 26px;
      height: 26px;
      background: rgba(0, 123, 255, 0.7);
      border: 1px solid #0056b3;

      &.disabled {
        background: #ccc;
        border-color: #999;
      }
    }

    .forbidden {
      position: absolute;
      font-size: 16px;
      color: #dc3545;
    }

    .forbidden-top { top: 2px; }
    .forbidden-bottom { bottom: 2px; }
  }

  label {
    font-size: 12px;
    text-align: center;
    display: flex;
    align-items: center;
    gap: 6px;
    color: var(--color-text-secondary);
  }
}
</style>
