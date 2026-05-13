<template>
  <section class="section">
    <div class="container">
      <div class="section-header">
        <h2 class="section-title">运单查询</h2>
        <p class="section-desc">输入运单号实时查询您的货物位置和状态</p>
      </div>
      <div class="track-panel">
        <div class="track-form">
          <textarea
            v-model="trackInput"
            class="track-textarea"
            placeholder="请输入运单号，支持批量查询&#10;每行一个或用逗号分隔，最多50单&#10;例如：YS202604010001"
          />
          <div class="track-form-actions">
            <YButton preset="primary" @click="doSearch">🔍 查询</YButton>
            <YButton preset="ghost" @click="trackInput = ''">清空</YButton>
          </div>
        </div>
        <div class="track-result">
          <div v-if="!hasSearched" class="track-placeholder">
            <div class="track-placeholder-icon">📦</div>
            <p>输入运单号后点击查询，即可查看物流状态</p>
          </div>
          <div v-else class="track-searched">
            <p>正在查询运单号：{{ trackInput.trim() }}</p>
            <p class="track-note">（演示模式：未连接真实查询接口）</p>
          </div>
        </div>
      </div>
      <div class="track-links">
        <a
          href="https://www.geswl.com:8088/ld_express//businessExpressController.do?gotrack"
          target="_blank"
          class="external-link"
        >
          <YButton preset="outline" tag="span">前往系统查询运单 →</YButton>
        </a>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import YButton from './YButton.vue'

const trackInput = ref('')
const hasSearched = ref(false)

function doSearch() {
  if (!trackInput.value.trim()) return
  hasSearched.value = true
}
</script>

<style scoped>
.section {
  padding: 64px 0;
}

.container {
  max-width: 1280px;
  margin: 0 auto;
  padding: 0 24px;
}

.section-header {
  text-align: center;
  margin-bottom: 48px;
}

.section-title {
  font-size: 28px;
  font-weight: 700;
  color: var(--text-primary, #fff);
  margin: 0 0 12px;
}

.section-desc {
  color: var(--text-secondary, #a0a0a0);
  font-size: 16px;
  margin: 0;
}

.track-panel {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 24px;
  margin-bottom: 24px;
}

.track-form {
  background-color: var(--bg-card, #1a1a1a);
  border: 1px solid var(--border-color, #333);
  border-radius: var(--radius-md, 8px);
  padding: 24px;
}

.track-textarea {
  width: 100%;
  min-height: 140px;
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid var(--border-color, #333);
  border-radius: var(--radius-sm, 4px);
  color: var(--text-primary, #fff);
  padding: 12px;
  font-size: 14px;
  line-height: 1.5;
  resize: vertical;
  box-sizing: border-box;
}

.track-textarea::placeholder {
  color: var(--text-secondary, #a0a0a0);
}

.track-form-actions {
  display: flex;
  gap: 12px;
  margin-top: 16px;
}

.track-result {
  background-color: var(--bg-card, #1a1a1a);
  border: 1px solid var(--border-color, #333);
  border-radius: var(--radius-md, 8px);
  padding: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.track-placeholder {
  text-align: center;
}

.track-placeholder-icon {
  font-size: 48px;
  margin-bottom: 12px;
}

.track-placeholder p {
  color: var(--text-secondary, #a0a0a0);
  font-size: 14px;
  margin: 0;
}

.track-searched {
  text-align: center;
  color: var(--text-primary, #fff);
}

.track-note {
  color: var(--text-secondary, #a0a0a0);
  font-size: 12px;
  margin-top: 8px;
}

.track-links {
  text-align: center;
}

.external-link {
  text-decoration: none;
  display: inline-flex;
}

@media (max-width: 900px) {
  .track-panel {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 480px) {
  .container {
    padding: 0 16px;
  }

  .section-title {
    font-size: 24px;
  }

  .section-desc {
    font-size: 14px;
  }
}
</style>
