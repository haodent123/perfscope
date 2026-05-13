<template>
  <section class="section">
    <div class="container">
      <div class="section-header">
        <h2 class="section-title">公司动态</h2>
      </div>
      <div class="news-full-list">
        <div v-for="(item, index) in newsList" :key="index" class="news-full-item">
          <div class="news-meta-row">
            <span class="news-date">{{ item.date }}</span>
            <span class="news-tag">{{ item.tag }}</span>
          </div>
          <h4>{{ item.title }}</h4>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
const newsList = [
  { date: '2026-04-15', tag: '战略合作', title: '翼速与多家AI机器人头部企业达成战略合作，推出出海专属通道' },
  { date: '2026-04-10', tag: '业务动态', title: '翼速日本仓正式投入运营，覆盖东京、大阪核心区域配送' },
  { date: '2026-03-28', tag: '物流知识', title: 'AI硬件出口报关注意事项：锂电池、危品如何合规申报' },
  { date: '2026-03-20', tag: '荣誉资质', title: '翼速荣获"2025年度最佳跨境物流服务商"称号' },
  { date: '2026-02-18', tag: '业务动态', title: '翼速美国洛杉矶仓正式启用，东西海岸配送全覆盖' },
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

.news-full-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
  max-width: 800px;
  margin: 0 auto;
}

.news-full-item {
  background-color: var(--bg-card, #1a1a1a);
  border: 1px solid var(--border-color, #333);
  border-radius: var(--radius-md, 8px);
  padding: 20px 24px;
  transition: all 0.3s ease;
}

.news-full-item:hover {
  border-color: var(--primary, #ff6b00);
}

.news-meta-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 8px;
}

.news-date {
  color: var(--text-secondary, #a0a0a0);
  font-size: 13px;
}

.news-tag {
  font-size: 12px;
  color: var(--primary, #ff6b00);
  background: rgba(255, 107, 0, 0.1);
  padding: 2px 8px;
  border-radius: 4px;
}

.news-full-item h4 {
  color: var(--text-primary, #fff);
  font-size: 16px;
  font-weight: 500;
  margin: 0;
  line-height: 1.4;
}

@media (max-width: 480px) {
  .container {
    padding: 0 16px;
  }

  .section-title {
    font-size: 24px;
  }

  .news-full-item {
    padding: 16px;
  }

  .news-full-item h4 {
    font-size: 14px;
  }
}
</style>
