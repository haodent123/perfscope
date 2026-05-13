<template>
  <section class="section">
    <div class="container">
      <div class="section-header">
        <h2 class="section-title">招贤纳士</h2>
        <p class="section-desc">加入翼速，共同推动中国出海事业</p>
      </div>
      <div class="jobs-list">
        <div v-for="(job, index) in jobs" :key="index" class="job-card">
          <div class="job-info">
            <h4>{{ job.title }}</h4>
            <div class="job-tags">
              <span v-for="(tag, ti) in job.tags" :key="ti">{{ tag }}</span>
            </div>
          </div>
          <RouterLink to="/about?tab=contact" class="btn-link">
            <YButton preset="primary">投递简历</YButton>
          </RouterLink>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { RouterLink } from 'vue-router'
import YButton from './YButton.vue'

const jobs = [
  { title: '跨境物流销售经理', tags: ['上海', '全职', '3-5年经验'] },
  { title: '报关专员', tags: ['上海/广州', '全职', '报关证优先'] },
  { title: 'AI出海BD经理', tags: ['上海', '全职', '有AI行业背景优先'] },
  { title: '仓库操作员（日本大阪）', tags: ['日本大阪', '全职', '日语N3以上'] },
]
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

.jobs-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
  max-width: 800px;
  margin: 0 auto;
}

.job-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  background-color: var(--bg-card, #1a1a1a);
  border: 1px solid var(--border-color, #333);
  border-radius: var(--radius-md, 8px);
  padding: 20px 24px;
  transition: all 0.3s ease;
}

.job-card:hover {
  border-color: var(--primary, #ff6b00);
}

.job-info h4 {
  color: var(--text-primary, #fff);
  font-size: 16px;
  font-weight: 600;
  margin: 0 0 8px;
}

.job-tags {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.job-tags span {
  font-size: 12px;
  color: var(--text-secondary, #a0a0a0);
  background: rgba(255, 255, 255, 0.05);
  padding: 4px 10px;
  border-radius: 4px;
}

.btn-link {
  text-decoration: none;
  display: inline-flex;
  flex-shrink: 0;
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

  .job-card {
    flex-direction: column;
    align-items: flex-start;
    padding: 16px;
  }
}
</style>
