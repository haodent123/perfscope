<script setup lang="ts">
import { ref } from 'vue'

const emit = defineEmits<{
  'add-standard': [type: '20GP' | '40GP' | '40HQ']
  'add-default': []
  'add-custom': []
}>()

const standardOptions = [
  { label: "20' DC", value: '20GP' as const },
  { label: "40' DC", value: '40GP' as const },
  { label: "40' HC", value: '40HQ' as const },
]

const showStandardDropdown = ref(false)
const showDefaultDropdown = ref(false)

function selectStandard(type: '20GP' | '40GP' | '40HQ') {
  emit('add-standard', type)
  showStandardDropdown.value = false
}
</script>

<template>
  <div class="equipment-toolbar">
    <div class="button-row">
      <div class="dropdown">
        <button class="btn-blue" @click="showStandardDropdown = !showStandardDropdown">
          选择标准货柜
        </button>
        <div v-show="showStandardDropdown" class="dropdown-menu">
          <div
            v-for="opt in standardOptions"
            :key="opt.value"
            class="dropdown-item"
            @click="selectStandard(opt.value)"
          >
            {{ opt.label }}
          </div>
        </div>
      </div>

      <div class="dropdown">
        <button class="btn-blue" @click="showDefaultDropdown = !showDefaultDropdown">
          选择默认货柜
        </button>
        <div v-show="showDefaultDropdown" class="dropdown-menu">
          <div class="dropdown-item disabled">暂无预设</div>
        </div>
      </div>

      <button class="btn-blue" @click="emit('add-custom')">创建或选择定制货柜</button>
    </div>

    <div class="toolbar-title">标准货柜 - 100%尺寸</div>
  </div>
</template>

<style scoped lang="scss">
.equipment-toolbar {
  .button-row {
    display: flex;
    gap: var(--space-md);
    justify-content: center;
    position: relative;
  }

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

  .dropdown {
    position: relative;
  }

  .dropdown-menu {
    position: absolute;
    top: calc(100% + 4px);
    left: 0;
    background: white;
    border: 1px solid #ddd;
    border-radius: var(--border-radius);
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
    z-index: 10;
    min-width: 120px;
  }

  .dropdown-item {
    padding: 8px 16px;
    cursor: pointer;
    white-space: nowrap;

    &:hover {
      background: #f5f5f5;
    }

    &.disabled {
      color: #999;
      cursor: default;

      &:hover {
        background: transparent;
      }
    }
  }

  .toolbar-title {
    margin-top: var(--space-md);
    font-size: 18px;
    font-weight: bold;
    text-align: center;
  }
}
</style>
