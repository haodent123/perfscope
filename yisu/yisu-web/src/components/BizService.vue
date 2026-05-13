<template>
  <section class="section">
    <div class="container">
      <div class="section-header">
        <h2 class="section-title">商家服务</h2>
      </div>
      <div class="biz-cards">
        <div v-for="(card, index) in cards" :key="index" class="biz-card">
          <div class="biz-icon">{{ card.icon }}</div>
          <h3>{{ card.title }}</h3>
          <p>{{ card.desc }}</p>
          <RouterLink :to="card.link" class="btn-link">
            <YButton preset="primary">{{ card.btn }}</YButton>
          </RouterLink>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { RouterLink } from 'vue-router'
import YButton from './YButton.vue'

const cards = [
  {
    icon: '📝',
    title: '电子合同签约',
    desc: '在线签约物流服务协议，法律效力等同纸质合同，简单快捷',
    btn: '联系开通',
    link: '/about?tab=contact',
  },
  {
    icon: '🤝',
    title: '物流合作',
    desc: '欢迎货代、电商平台、工厂等商家与翼速建立长期合作关系',
    btn: '申请合作',
    link: '/about?tab=contact',
  },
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
  margin: 0;
}

.biz-cards {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 24px;
  max-width: 800px;
  margin: 0 auto;
}

.biz-card {
  background-color: var(--bg-card, #1a1a1a);
  border: 1px solid var(--border-color, #333);
  border-radius: var(--radius-md, 8px);
  padding: 32px;
  text-align: center;
  transition: all 0.3s ease;
}

.biz-card:hover {
  transform: translateY(-4px);
  border-color: var(--primary, #ff6b00);
}

.biz-icon {
  font-size: 40px;
  margin-bottom: 16px;
}

.biz-card h3 {
  color: var(--text-primary, #fff);
  font-size: 20px;
  font-weight: 700;
  margin: 0 0 12px;
}

.biz-card p {
  color: var(--text-secondary, #a0a0a0);
  font-size: 14px;
  line-height: 1.6;
  margin: 0 0 24px;
}

.btn-link {
  text-decoration: none;
  display: inline-flex;
}

@media (max-width: 480px) {
  .container {
    padding: 0 16px;
  }

  .section-title {
    font-size: 24px;
  }

  .biz-cards {
    grid-template-columns: 1fr;
  }
}
</style>
