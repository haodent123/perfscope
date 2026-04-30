<script setup lang="ts">
// PackingHeader.vue — top header section of the Packing page
</script>

<template>
  <div class="packing-header">
    <div class="packing-header__left">
      <div class="packing-header__title">装载 - 选择货物摆放和条件:</div>
      <div class="packing-header__subtitle">
        将鼠标悬停在图像上以查看旋转的长度宽度高度
      </div>
    </div>
    <div class="packing-header__right">
      <span class="packing-header__view-label">查看</span>
      <button class="packing-header__view-btn" disabled title="列表视图">
        ☰
      </button>
      <button class="packing-header__view-btn" disabled title="详情视图">
        ▦
      </button>
    </div>
  </div>
</template>

<style scoped lang="scss">
.packing-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: #e8f4fd;
  padding: var(--space-md);
  border-radius: var(--border-radius);
  margin-bottom: var(--space-md);

  &__left {
    display: flex;
    flex-direction: column;
    gap: 4px;
  }

  &__title {
    font-size: 18px;
    font-weight: bold;
  }

  &__subtitle {
    font-size: 13px;
    color: var(--color-text-secondary);
  }

  &__right {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  &__view-label {
    font-size: 14px;
    color: var(--color-text-secondary);
  }

  &__view-btn {
    background: transparent;
    border: 1px solid #ccc;
    border-radius: 4px;
    padding: 4px 8px;
    font-size: 16px;
    line-height: 1;
    cursor: not-allowed;
    opacity: 0.5;
  }
}
</style>
