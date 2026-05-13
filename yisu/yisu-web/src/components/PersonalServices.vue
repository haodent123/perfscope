<template>
  <section class="section">
    <div class="container">
      <div class="section-header">
        <h2 class="section-title">个人寄件服务</h2>
        <p class="section-desc">个人出国寄件简单便捷，实惠可靠</p>
      </div>
      <div class="personal-services-wrap">
        <div v-for="(card, index) in cards" :key="index" class="personal-card">
          <div class="personal-icon">{{ card.icon }}</div>
          <h3>{{ card.title }}</h3>
          <p>{{ card.desc }}</p>
          <ul>
            <li v-for="(li, liIndex) in card.list" :key="liIndex">{{ li }}</li>
          </ul>
          <a
            v-if="card.link?.startsWith('http')"
            :href="card.link"
            target="_blank"
            class="btn-link"
          >
            <YButton preset="primary">{{ card.btn }}</YButton>
          </a>
          <RouterLink v-else :to="card.link || '/about?tab=contact'" class="btn-link">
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
    icon: '📮',
    title: '寄快递',
    desc: '个人小包、文件、礼品，支持多国目的地，价格实惠，支持上门取件',
    list: ['重量：0.1kg ~ 30kg', '时效：5-12工作日', '支持多国目的地', '实名认证简单快捷'],
    btn: '立即下单',
    link: 'http://www.yisujiyun.com/user.php',
  },
  {
    icon: '🏋️',
    title: '寄重物',
    desc: '搬家行李、大件货物、设备仪器，专业打包，安全护送到海外',
    list: ['重量：30kg以上', '时效：7-20工作日', '专业木箱/泡沫打包', '保险服务可选'],
    btn: '获取报价',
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
  margin: 0 0 12px;
}

.section-desc {
  color: var(--text-secondary, #a0a0a0);
  font-size: 16px;
  margin: 0;
}

.personal-services-wrap {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 24px;
  max-width: 800px;
  margin: 0 auto;
}

.personal-card {
  background-color: var(--bg-card, #1a1a1a);
  border: 1px solid var(--border-color, #333);
  border-radius: var(--radius-md, 8px);
  padding: 32px;
  text-align: center;
  transition: all 0.3s ease;
}

.personal-card:hover {
  transform: translateY(-4px);
  border-color: var(--primary, #ff6b00);
}

.personal-icon {
  font-size: 40px;
  margin-bottom: 16px;
}

.personal-card h3 {
  color: var(--text-primary, #fff);
  font-size: 20px;
  font-weight: 700;
  margin: 0 0 12px;
}

.personal-card > p {
  color: var(--text-secondary, #a0a0a0);
  font-size: 14px;
  line-height: 1.6;
  margin: 0 0 20px;
}

.personal-card ul {
  list-style: none;
  padding: 0;
  margin: 0 0 24px;
  text-align: left;
}

.personal-card li {
  color: var(--text-secondary, #a0a0a0);
  font-size: 14px;
  padding: 8px 0;
  border-bottom: 1px solid var(--border-color, #333);
}

.personal-card li:last-child {
  border-bottom: none;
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

  .section-desc {
    font-size: 14px;
  }

  .personal-services-wrap {
    grid-template-columns: 1fr;
  }

  .personal-card {
    padding: 24px;
  }
}
</style>
