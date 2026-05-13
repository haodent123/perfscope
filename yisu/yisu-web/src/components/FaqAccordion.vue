<template>
  <section class="section">
    <div class="container">
      <div class="section-header">
        <h2 class="section-title">常见问题解答</h2>
      </div>
      <div class="faq-list">
        <div
          v-for="(item, index) in faqs"
          :key="index"
          class="faq-item"
          :class="{ active: activeIndex === index }"
        >
          <div class="faq-q" @click="toggle(index)">
            <span>{{ item.q }}</span>
            <span class="faq-icon">{{ activeIndex === index ? '−' : '+' }}</span>
          </div>
          <div v-show="activeIndex === index" class="faq-a">
            {{ item.a }}
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ref } from 'vue'

const activeIndex = ref<number | null>(null)

const faqs = [
  {
    q: '翼速支持哪些目的国？',
    a: '目前翼速直接服务覆盖40+国家，包括日本、美国、加拿大、英国、德国、法国、澳大利亚、东南亚全境等。更多目的地可联系客服咨询。',
  },
  {
    q: 'AI机器人/无人机可以通过翼速出口吗？',
    a: '可以。翼速专为AI硬件设计出海物流方案，涵盖危品申报、超大件运输、精密设备打包等，但需提前告知货物详细规格（含锂电/马达等）以便安排合规方案。',
  },
  {
    q: '含锂电池的产品如何寄送？',
    a: '含锂电池产品需按照IATA规定进行危险品申报（PI965/PI966/PI967等），翼速有专业报关团队协助处理。不同渠道对锂电容量有不同限制，请提前咨询。',
  },
  {
    q: '运费如何计算？',
    a: '运费根据实际重量和体积重量（体积/5000或6000）取大计费。不同目的地、不同渠道费率不同。建议通过在线询价工具获取准确报价。',
  },
  {
    q: '清关被扣货怎么办？',
    a: '翼速在主要目的国均有当地清关代理合作，一旦出现清关问题，会第一时间通知客户并协助提供补充文件、缴纳关税等处理，尽量减少扣关时间。',
  },
  {
    q: '如何申请企业账户优惠？',
    a: '月寄件量达到一定门槛即可申请企业协议价格，享受专属折扣和优先服务。请联系翼速客服或填写合作申请表，我们的BD团队会在1个工作日内联系您。',
  },
]

function toggle(index: number) {
  activeIndex.value = activeIndex.value === index ? null : index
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

.faq-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  max-width: 800px;
  margin: 0 auto;
}

.faq-item {
  background-color: var(--bg-card, #1a1a1a);
  border: 1px solid var(--border-color, #333);
  border-radius: var(--radius-md, 8px);
  overflow: hidden;
  transition: all 0.3s ease;
}

.faq-item.active {
  border-color: var(--primary, #ff6b00);
}

.faq-q {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20px 24px;
  color: var(--text-primary, #fff);
  font-size: 15px;
  font-weight: 500;
  cursor: pointer;
  user-select: none;
}

.faq-icon {
  font-size: 20px;
  color: var(--primary, #ff6b00);
  font-weight: 700;
  min-width: 24px;
  text-align: center;
}

.faq-a {
  padding: 0 24px 20px;
  color: var(--text-secondary, #a0a0a0);
  font-size: 14px;
  line-height: 1.7;
}

@media (max-width: 480px) {
  .container {
    padding: 0 16px;
  }

  .section-title {
    font-size: 24px;
  }

  .faq-q {
    padding: 16px;
    font-size: 14px;
  }

  .faq-a {
    padding: 0 16px 16px;
    font-size: 13px;
  }
}
</style>
