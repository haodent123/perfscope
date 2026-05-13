<template>
  <section class="section">
    <div class="container">
      <div class="section-header">
        <h2 class="section-title">发展历程</h2>
      </div>
      <div class="timeline">
        <div v-for="(item, index) in items" :key="index" class="timeline-item">
          <div class="tl-year">{{ item.year }}</div>
          <div class="tl-content">
            <h4>{{ item.title }}</h4>
            <p>{{ item.desc }}</p>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
const items = [
  { year: '2016', title: '公司成立', desc: '翼速国际物流在上海正式成立，专注于中日跨境小包业务' },
  { year: '2018', title: '业务扩张', desc: '服务拓展至欧美主要市场，引入国际快递渠道合作，年票件量突破10万单' },
  { year: '2020', title: '仓储布局', desc: '在日本大阪开设首个海外仓，推出仓配一体服务，南通运营中心建成投入使用' },
  { year: '2022', title: 'AI出海布局', desc: '率先布局AI机器人出海赛道，与多家AI硬件头部企业建立长期合作，广州分公司成立' },
  { year: '2024', title: '全链路升级', desc: '推出全域一站式解决方案，上线SaaS物流管理系统，美国、德国海外仓相继启用' },
  { year: '2026', title: '持续领跑', desc: '服务企业客户突破500家，年处理票件量超百万单，荣获多项行业权威奖项' },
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

.timeline {
  display: flex;
  flex-direction: column;
  gap: 24px;
  max-width: 700px;
  margin: 0 auto;
  position: relative;
  padding-left: 24px;
}

.timeline::before {
  content: '';
  position: absolute;
  left: 6px;
  top: 8px;
  bottom: 8px;
  width: 2px;
  background: var(--border-color, #333);
}

.timeline-item {
  display: flex;
  gap: 24px;
  position: relative;
}

.timeline-item::before {
  content: '';
  position: absolute;
  left: -22px;
  top: 8px;
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: var(--primary, #ff6b00);
  border: 2px solid var(--bg-dark, #0a0a0a);
}

.tl-year {
  font-size: 20px;
  font-weight: 800;
  color: var(--primary, #ff6b00);
  min-width: 56px;
}

.tl-content {
  background-color: var(--bg-card, #1a1a1a);
  border: 1px solid var(--border-color, #333);
  border-radius: var(--radius-md, 8px);
  padding: 20px 24px;
  flex: 1;
}

.tl-content h4 {
  color: var(--text-primary, #fff);
  font-size: 16px;
  font-weight: 600;
  margin: 0 0 6px;
}

.tl-content p {
  color: var(--text-secondary, #a0a0a0);
  font-size: 14px;
  line-height: 1.6;
  margin: 0;
}

@media (max-width: 480px) {
  .container {
    padding: 0 16px;
  }

  .section-title {
    font-size: 24px;
  }

  .timeline-item {
    flex-direction: column;
    gap: 8px;
  }
}
</style>
