<template>
  <section class="stats-section">
    <div class="container">
      <div class="stats-grid">
        <div v-for="item in stats" :key="item.label" class="stats-card">
          <div class="stats-num">
            <CountUp :target="item.value" />{{ item.suffix }}
          </div>
          <div class="stats-label">{{ item.label }}</div>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import CountUp from '@/components/CountUp.vue'

const stats = [
  { value: 40, suffix: '+', label: '覆盖国家和地区' },
  { value: 500, suffix: '+', label: '合作企业客户' },
  { value: 100, suffix: '万+', label: '年处理票件量' },
  { value: 8, suffix: '年', label: '专业出海服务经验' },
  { value: 99.2, suffix: '%', label: '客户货物准时达成率' },
  { value: 24, suffix: 'h', label: '专属客服响应时效' },
]
</script>

<style scoped>
.stats-section {
  padding: 80px 0;
  background-color: var(--bg-dark, #0F172A);
}

.container {
  max-width: 1280px;
  margin: 0 auto;
  padding: 0 24px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 24px;
}

.stats-card {
  text-align: center;
  padding: 24px;
}

.stats-num {
  font-size: 36px;
  font-weight: 700;
  color: var(--primary, #1D4ED8);
  line-height: 1.2;
  margin-bottom: 8px;
}

.stats-label {
  font-size: 14px;
  color: var(--text-secondary, #94A3B8);
}

@media (max-width: 900px) {
  .stats-grid {
    grid-template-columns: repeat(3, 1fr);
  }
}

@media (max-width: 480px) {
  .container {
    padding: 0 16px;
  }

  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
    gap: 16px;
  }

  .stats-num {
    font-size: 28px;
  }

  .stats-label {
    font-size: 12px;
  }
}
</style>
