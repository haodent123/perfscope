<template>
  <div class="cargo-toolbar">
    <div class="unit-switcher">
      <button
        v-for="u in ['CM', 'MM', 'INCH']"
        :key="u"
        :class="{ active: modelValue === u }"
        @click="$emit('update:modelValue', u)"
      >{{ u }}</button>
    </div>
    <button class="btn-secondary" @click="$emit('sort')">{{ $t('cargo.sortByName') }}</button>
    <button class="btn-secondary" @click="$emit('bulkDelete')">{{ $t('cargo.bulkActions') }}</button>
  </div>
</template>

<script setup lang="ts">
defineProps<{ modelValue: string }>()
defineEmits(['update:modelValue', 'sort', 'bulkDelete'])
</script>

<style scoped lang="scss">
.cargo-toolbar {
  display: flex;
  gap: var(--space-sm);
  margin-top: var(--space-md);
}
.unit-switcher {
  display: flex;
  border: 1px solid var(--color-border);
  border-radius: var(--border-radius);
  overflow: hidden;
  button {
    padding: 6px 12px;
    background: var(--color-bg);
    border: none;
    cursor: pointer;
    &.active {
      background: var(--color-primary);
      color: #fff;
    }
  }
}
</style>
