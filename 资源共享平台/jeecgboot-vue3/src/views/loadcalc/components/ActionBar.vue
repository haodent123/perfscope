<script setup lang="ts">
const emit = defineEmits<{
  'add-custom': []
  'toggle-tara': []
}>()
</script>

<template>
  <div class="action-bar">
    <button class="btn-blue" @click="emit('add-custom')">添加货柜</button>
    <button class="btn-blue" @click="emit('toggle-tara')">为每个设备添加皮重</button>
  </div>
</template>

<style scoped lang="scss">
.action-bar {
  display: flex;
  gap: var(--space-sm);

  .btn-blue {
    padding: 8px 16px;
    border-radius: var(--border-radius);
    background: var(--color-primary, #007bff);
    color: white;
    border: none;
    cursor: pointer;
    font-size: 14px;

    &:hover {
      opacity: 0.9;
    }
  }
}
</style>
