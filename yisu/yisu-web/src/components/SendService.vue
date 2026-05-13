<template>
  <section class="section">
    <div class="container">
      <div class="section-header">
        <h2 class="section-title">寄件服务入口</h2>
      </div>
      <div class="send-cards">
        <a
          v-for="(card, index) in cards"
          :key="index"
          :href="card.link"
          :target="card.link?.startsWith('http') ? '_blank' : undefined"
          class="send-card"
          :class="{ disabled: card.disabled }"
          @click.prevent="card.disabled ? undefined : navigate(card.link)"
        >
          <div class="send-card-icon">{{ card.icon }}</div>
          <h3>{{ card.title }}</h3>
          <p>{{ card.desc }}</p>
          <span class="card-action" :class="card.btnStyle">{{ card.btn }}</span>
        </a>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()

const cards = [
  {
    icon: '📦',
    title: '集运下单',
    desc: '适合个人集运、多包合并寄送，价格优惠',
    btn: '前往下单 →',
    btnStyle: 'btn-primary',
    link: 'http://www.yisujiyun.com/user.php',
  },
  {
    icon: '📋',
    title: '直邮批量下单',
    desc: '企业批量订单，支持Excel导入，API对接',
    btn: '前往下单 →',
    btnStyle: 'btn-primary',
    link: 'http://www.geswl.com:8086/user/login',
  },
  {
    icon: '🚢',
    title: '干线下单',
    desc: '整柜/拼柜海运，港到港大宗货物运输',
    btn: '联系询价 →',
    btnStyle: 'btn-primary',
    link: '/about?tab=contact',
  },
  {
    icon: '📁',
    title: '资料下载',
    desc: '下载报关单据模板、服务协议等资料',
    btn: '即将上线',
    btnStyle: 'btn-ghost',
    link: '#',
    disabled: true,
  },
]

function navigate(link: string) {
  if (link.startsWith('http')) {
    window.open(link, '_blank')
  } else {
    router.push(link)
  }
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
  margin: 0;
}

.send-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 24px;
}

.send-card {
  background-color: var(--bg-card, #1a1a1a);
  border: 1px solid var(--border-color, #333);
  border-radius: var(--radius-md, 8px);
  padding: 32px;
  text-decoration: none;
  text-align: center;
  transition: all 0.3s ease;
  display: flex;
  flex-direction: column;
  align-items: center;
  cursor: pointer;
}

.send-card:hover:not(.disabled) {
  transform: translateY(-4px);
  border-color: var(--primary, #ff6b00);
}

.send-card.disabled {
  cursor: not-allowed;
  opacity: 0.6;
}

.send-card-icon {
  font-size: 40px;
  margin-bottom: 16px;
}

.send-card h3 {
  color: var(--text-primary, #fff);
  font-size: 18px;
  font-weight: 600;
  margin: 0 0 10px;
}

.send-card p {
  color: var(--text-secondary, #a0a0a0);
  font-size: 14px;
  line-height: 1.5;
  margin: 0 0 20px;
  flex: 1;
}

.card-action {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 10px 24px;
  border-radius: var(--radius-md, 8px);
  font-size: 14px;
  font-weight: 600;
}

.btn-primary {
  background-color: var(--primary, #ff6b00);
  color: #fff;
}

.btn-ghost {
  background-color: transparent;
  color: var(--text-secondary, #a0a0a0);
  border: 1px solid var(--border-color, #333);
}

@media (max-width: 1100px) {
  .send-cards {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 480px) {
  .send-cards {
    grid-template-columns: 1fr;
  }

  .container {
    padding: 0 16px;
  }

  .section-title {
    font-size: 24px;
  }
}
</style>
