<script setup lang="ts">
interface Props {
  cargoName: string
  qty: number
  weight: number
  loadingOrder: string
  includeInLoading: boolean
}

defineProps<Props>()

defineEmits<{
  (e: 'update:loadingOrder', value: string): void
  (e: 'update:includeInLoading', value: boolean): void
}>()
</script>

<template>
  <div class="cargo-info-panel">
    <div class="cargo-name">{{ cargoName }}</div>
    <div class="cargo-detail">Qty: {{ qty }}</div>
    <div class="cargo-detail">Wgt: {{ weight }} kg</div>
    <div class="cargo-field">
      <label>装载顺序</label>
      <select :value="loadingOrder" @change="$emit('update:loadingOrder', ($event.target as HTMLSelectElement).value)">
        <option value="OPTIMIZED">优化</option>
        <option value="RANDOM">随机</option>
        <option value="CLOSEST_TO_REAR_END">靠近尾部</option>
        <option value="CLOSEST_TO_DOOR">靠近门口</option>
      </select>
    </div>
    <div class="cargo-field">
      <label>
        <input type="checkbox" :checked="includeInLoading" @change="$emit('update:includeInLoading', ($event.target as HTMLInputElement).checked)" />
        包含在装载中
      </label>
    </div>
  </div>
</template>

<style scoped lang="scss">
.cargo-info-panel {
  display: flex;
  flex-direction: column;
  gap: 8px;
  font-size: 14px;
  padding: 8px;
  background: #f8f9fa;
  border-radius: var(--border-radius);

  .cargo-name {
    font-weight: bold;
    font-size: 16px;
    color: var(--color-text);
  }

  .cargo-detail {
    color: var(--color-text-secondary);
    font-size: 13px;
  }

  .cargo-field {
    display: flex;
    flex-direction: column;
    gap: 4px;
    margin-top: 4px;

    label {
      font-size: 12px;
      color: var(--color-text-secondary);
    }

    select {
      padding: 6px;
      border: 1px solid #ccc;
      border-radius: var(--border-radius);
      font-size: 13px;
    }
  }
}
</style>
