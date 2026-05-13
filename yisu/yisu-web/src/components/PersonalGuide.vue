<template>
  <section class="section">
    <div class="container">
      <div class="section-header">
        <h2 class="section-title">个人服务指南</h2>
      </div>
      <div class="guide-list">
        <div v-for="(item, index) in guides" :key="index" class="guide-item">
          <div class="guide-num">{{ item.num }}</div>
          <div class="guide-content">
            <h4>{{ item.title }}</h4>
            <p>{{ item.desc }}</p>
            <a
              v-if="item.link?.startsWith('http')"
              :href="item.link"
              target="_blank"
              class="btn-link"
            >
              <YButton :preset="item.btnStyle || 'primary'">{{ item.btn }}</YButton>
            </a>
            <RouterLink v-else-if="item.link" :to="item.link" class="btn-link">
              <YButton :preset="item.btnStyle || 'primary'">{{ item.btn }}</YButton>
            </RouterLink>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { RouterLink } from 'vue-router'
import YButton from './YButton.vue'

const guides = [
  {
    num: '01',
    title: '运输单据准备',
    desc: '寄件前需准备：身份证/护照、商品发票或清关单、收件人信息（含税号）、危险品声明（如含锂电）',
  },
  {
    num: '02',
    title: '账号申请（我要发货）',
    desc: '注册翼速账号，完成实名认证，即可享受优惠渠道价格和在线下单功能',
    btn: '注册账号',
    link: 'http://www.yisujiyun.com/user.php',
    btnStyle: 'primary',
  },
  {
    num: '03',
    title: '海关单据打印指南',
    desc: '不同目的国对海关申报单的要求各不相同，请参考各国指引正确填写商品描述、申报价值和HS编码',
  },
  {
    num: '04',
    title: '运费时效查询',
    desc: '查询不同渠道、目的地的运费报价和预计到达时效',
    btn: '在线询价',
    link: '/about?tab=contact',
    btnStyle: 'ghost',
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

.guide-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
  max-width: 800px;
  margin: 0 auto;
}

.guide-item {
  display: flex;
  gap: 20px;
  background-color: var(--bg-card, #1a1a1a);
  border: 1px solid var(--border-color, #333);
  border-radius: var(--radius-md, 8px);
  padding: 24px;
  transition: all 0.3s ease;
}

.guide-item:hover {
  border-color: var(--primary, #ff6b00);
}

.guide-num {
  font-size: 24px;
  font-weight: 800;
  color: var(--primary, #ff6b00);
  min-width: 48px;
  text-align: center;
  line-height: 1;
  padding-top: 2px;
}

.guide-content h4 {
  color: var(--text-primary, #fff);
  font-size: 17px;
  font-weight: 600;
  margin: 0 0 8px;
}

.guide-content p {
  color: var(--text-secondary, #a0a0a0);
  font-size: 14px;
  line-height: 1.6;
  margin: 0 0 12px;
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

  .guide-item {
    flex-direction: column;
    gap: 12px;
    padding: 16px;
  }

  .guide-num {
    text-align: left;
  }

  .guide-content h4 {
    font-size: 15px;
  }

  .guide-content p {
    font-size: 13px;
  }
}
</style>
