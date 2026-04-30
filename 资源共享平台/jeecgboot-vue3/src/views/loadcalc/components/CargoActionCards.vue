<template>
  <div class="action-cards">
    <div class="card" @click="$emit('addBox')">
      <div class="icon">📦</div>
      <div class="label">{{ $t('cargo.addBox') }}</div>
    </div>
    <div class="card" @click="$emit('import')">
      <div class="icon">📁</div>
      <div class="label">{{ $t('cargo.importData') }}</div>
    </div>
  </div>
</template>

<script setup lang="ts">
defineEmits(['addBox', 'import'])
</script>

<style scoped lang="scss">
.action-cards {
  display: flex;
  gap: var(--space-md);
  margin-bottom: var(--space-md);
}
.card {
  flex: 1;
  padding: var(--space-lg);
  background: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--border-radius-lg);
  text-align: center;
  cursor: pointer;
  transition: all 0.2s;
  @include card-shadow;
  &:hover {
    border-color: var(--color-primary);
    transform: translateY(-2px);
  }
  .icon {
    font-size: 32px;
    margin-bottom: var(--space-sm);
  }
  .label {
    font-weight: 500;
  }
}
</style>
