<template>
  <section class="track-bar">
    <div class="container track-bar-inner">
      <div class="track-tabs">
        <button
          v-for="tab in tabs"
          :key="tab.key"
          class="track-tab"
          :class="{ active: activeTab === tab.key }"
          @click="activeTab = tab.key"
        >
          {{ tab.label }}
        </button>
      </div>
      <div class="track-input-wrap">
        <input
          v-model="inputValue"
          type="text"
          class="track-input"
          placeholder="请输入运单号，多个单号用逗号或换行分隔"
        />
        <YButton preset="primary" class="track-btn" @click="handleQuery">
          立即查询
        </YButton>
      </div>
      <div class="track-tip">支持批量查询，最多50单 | 如需帮助请拨打：400-XXX-XXXX</div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import YButton from '@/components/YButton.vue'

const tabs = [
  { key: 'waybill', label: '运单查询' },
  { key: 'price', label: '运费时效' },
  { key: 'range', label: '服务范围' },
]

const activeTab = ref('waybill')
const inputValue = ref('')

function handleQuery() {
  // UI only, no real API call
  console.log('Query:', activeTab.value, inputValue.value)
}
</script>

<style scoped>
.track-bar {
  background-color: var(--bg-card, #1a1a1a);
  border-bottom: 1px solid var(--border-color, #333);
  padding: 24px 0;
}

.container {
  max-width: 1280px;
  margin: 0 auto;
  padding: 0 24px;
}

.track-tabs {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
}

.track-tab {
  padding: 8px 20px;
  border: none;
  background: transparent;
  color: var(--text-secondary, #a0a0a0);
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  border-radius: var(--radius-md, 8px);
  transition: all 0.2s;
}

.track-tab.active {
  background-color: var(--primary, #ff6b00);
  color: #fff;
}

.track-tab:hover:not(.active) {
  color: var(--text-primary, #fff);
  background-color: var(--bg-hover, #2a2a2a);
}

.track-input-wrap {
  display: flex;
  gap: 12px;
}

.track-input {
  flex: 1;
  padding: 12px 16px;
  border: 1px solid var(--border-color, #333);
  border-radius: var(--radius-md, 8px);
  background-color: var(--bg-dark, #0a0a0a);
  color: var(--text-primary, #fff);
  font-size: 14px;
  outline: none;
  transition: border-color 0.2s;
}

.track-input:focus {
  border-color: var(--primary, #ff6b00);
}

.track-input::placeholder {
  color: var(--text-secondary, #a0a0a0);
}

.track-btn {
  padding: 12px 28px;
  white-space: nowrap;
}

.track-tip {
  margin-top: 10px;
  font-size: 12px;
  color: var(--text-secondary, #a0a0a0);
}

@media (max-width: 640px) {
  .track-input-wrap {
    flex-direction: column;
  }
}

@media (max-width: 480px) {
  .container {
    padding: 0 16px;
  }

  .track-tab {
    padding: 6px 14px;
    font-size: 13px;
  }

  .track-input {
    padding: 10px 12px;
    font-size: 13px;
  }

  .track-btn {
    padding: 10px 20px;
    font-size: 13px;
  }

  .track-tip {
    font-size: 11px;
  }
}
</style>
