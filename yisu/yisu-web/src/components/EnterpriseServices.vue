<template>
  <section class="section">
    <div class="container">
      <div class="section-header">
        <h2 class="section-title">企业出海物流服务</h2>
        <p class="section-desc">专为B2B/B2C出口企业设计，覆盖从仓储到末公里配送的全链路服务</p>
      </div>
      <div class="detail-services">
        <div v-for="(item, index) in services" :key="index" class="detail-service-card">
          <div class="ds-header" :style="{ '--accent': item.accent }">
            <div class="ds-icon">{{ item.icon }}</div>
            <div>
              <h3>{{ item.title }}</h3>
              <p>{{ item.subtitle }}</p>
            </div>
          </div>
          <div class="ds-body">
            <div class="ds-desc">{{ item.desc }}</div>
            <div class="ds-features">
              <div v-for="(feat, fi) in item.features" :key="fi" class="ds-feat">{{ feat }}</div>
            </div>
          </div>
          <div class="ds-footer">
            <component
              :is="item.primaryLink?.startsWith('http') ? 'a' : 'RouterLink'"
              v-if="item.primaryLabel"
              :href="item.primaryLink"
              :to="item.primaryLink || '#contact'"
              :target="item.primaryLink?.startsWith('http') ? '_blank' : undefined"
              class="btn-primary-link"
            >
              <YButton preset="primary" tag="span">{{ item.primaryLabel }}</YButton>
            </component>
            <component
              :is="item.secondaryLink?.startsWith('http') ? 'a' : 'RouterLink'"
              v-if="item.secondaryLabel"
              :href="item.secondaryLink"
              :to="item.secondaryLink || '#contact'"
              :target="item.secondaryLink?.startsWith('http') ? '_blank' : undefined"
              class="btn-ghost-link"
            >
              <YButton preset="ghost" tag="span">{{ item.secondaryLabel }}</YButton>
            </component>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import YButton from './YButton.vue'

const services = [
  {
    accent: '#2563EB',
    icon: '📦',
    title: '跨境直邮',
    subtitle: '中国出发，直达全球消费者',
    desc: '针对B2C跨境电商卖家，从中国仓库直接发货至目的地消费者手中，全程门到门服务，含清关及关税代缴（DDP/DDU可选）。',
    features: ['✓ 覆盖40+国家', '✓ DDP关税包含可选', '✓ 时效3-15工作日', '✓ 全程物流追踪', '✓ 多渠道选择', '✓ 批量订单折扣'],
    primaryLabel: '立即下单',
    primaryLink: 'http://www.geswl.com:8086/user/login',
    secondaryLabel: '询价咨询',
    secondaryLink: '/about?tab=contact',
  },
  {
    accent: '#0EA5E9',
    icon: '✈️',
    title: '国际快递',
    subtitle: '与知名快递深度合作，时效优先',
    desc: '与DHL、UPS、FedEx、TNT等国际快递公司深度合作，提供优于市场的渠道价格，适合高价值、时效要求高的货物。',
    features: ['✓ 主要市场72h达', '✓ 渠道折扣价格', '✓ 一票多件', '✓ 货物保险', '✓ 精密仪器可揽收', '✓ 签收照片回传'],
    primaryLabel: '立即下单',
    primaryLink: '/support?tab=send',
    secondaryLabel: '询价咨询',
    secondaryLink: '/about?tab=contact',
  },
  {
    accent: '#7C3AED',
    icon: '🏭',
    title: '仓配一体',
    subtitle: '海外仓+末公里，本地化运营',
    desc: '在日本、美国、德国等核心市场设立海外仓，货物预先备货入仓，订单产生后1-3天内完成本地配送，极大提升客户体验。',
    features: ['✓ 日/美/德多仓', '✓ FBA头程对接', '✓ 实时库存管理', '✓ 退货退款处理', '✓ 贴标换标服务', '✓ 系统API对接'],
    primaryLabel: '申请开仓',
    primaryLink: '/about?tab=contact',
    secondaryLabel: '了解详情',
    secondaryLink: '/about?tab=contact',
  },
  {
    accent: '#059669',
    icon: '☁️',
    title: '前置云仓',
    subtitle: '靠近市场备货，快速响应客户',
    desc: '在目标销售市场周边建立小型云仓，提前将热销品预存，接到订单后即刻出库，交货周期从3周缩短至1-3天，显著提升竞争力。',
    features: ['✓ 快速出库1-3天', '✓ 按需备货模型', '✓ 智能库存预警', '✓ 多SKU管理'],
    primaryLabel: '立即咨询',
    primaryLink: '/about?tab=contact',
  },
  {
    accent: '#DC2626',
    icon: '🚢',
    title: '港到港干线运输',
    subtitle: '大宗货物、整柜/拼柜专线',
    desc: '上海、广州、宁波出发，直达日本横滨/大阪、美国洛杉矶/纽约、德国汉堡等主要港口，整柜(FCL)和拼柜(LCL)均可，支持超大件、超重件特殊货物。',
    features: ['✓ FCL/LCL均可', '✓ 超大件专运', '✓ 港口直提', '✓ 透明船期公示', '✓ 保险服务', '✓ 港口费用明细'],
    primaryLabel: '询价下单',
    primaryLink: '/about?tab=contact',
    secondaryLabel: '船期查询',
    secondaryLink: '/about?tab=contact',
  },
  {
    accent: '#D97706',
    icon: '🌐',
    title: '全域一站式解决方案',
    subtitle: '报关+运输+仓储+配送全链路',
    desc: '将报关、头程运输、目的地仓储、本地配送、退货处理、海关税务全部整合到一个平台，企业只需对接翼速一家，降低管理成本和沟通摩擦。',
    features: ['✓ 统一账单结算', '✓ 专属客户经理', '✓ SaaS系统对接', '✓ 数据报表分析', '✓ 全程可视化', '✓ SLA保障协议'],
    primaryLabel: '申请合作',
    primaryLink: '/about?tab=contact',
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
  color: var(--text-primary, #0F172A);
  margin: 0 0 12px;
}

.section-desc {
  color: var(--text-secondary, #475569);
  font-size: 16px;
  margin: 0 auto;
  max-width: 640px;
  line-height: 1.6;
}

.detail-services {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 24px;
}

.detail-service-card {
  background-color: var(--bg-card, #FFFFFF);
  border: 1px solid var(--border-color, #E2E8F0);
  border-radius: var(--radius-md, 8px);
  overflow: hidden;
  transition: all 0.3s ease;
  display: flex;
  flex-direction: column;
}

.detail-service-card:hover {
  transform: translateY(-4px);
  border-color: var(--accent);
  box-shadow: var(--shadow-lg, 0 10px 40px rgba(0, 0, 0, 0.12));
}

.ds-header {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 24px;
  background: linear-gradient(135deg, rgba(255,255,255,0.03), rgba(255,255,255,0.01));
  border-bottom: 2px solid var(--accent);
}

.ds-icon {
  font-size: 32px;
  flex-shrink: 0;
}

.ds-header h3 {
  color: var(--text-primary, #0F172A);
  font-size: 18px;
  font-weight: 700;
  margin: 0 0 4px;
}

.ds-header p {
  color: var(--text-secondary, #475569);
  font-size: 13px;
  margin: 0;
}

.ds-body {
  padding: 20px 24px;
  flex: 1;
}

.ds-desc {
  color: var(--text-secondary, #475569);
  font-size: 14px;
  line-height: 1.7;
  margin-bottom: 16px;
}

.ds-features {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.ds-feat {
  font-size: 13px;
  color: var(--text-primary, #0F172A);
  background: rgba(29, 78, 216, 0.05);
  padding: 6px 10px;
  border-radius: var(--radius-sm, 4px);
}

.ds-footer {
  display: flex;
  gap: 12px;
  padding: 16px 24px 24px;
  border-top: 1px solid var(--border-color, #E2E8F0);
}

.btn-primary-link,
.btn-ghost-link {
  text-decoration: none;
}

@media (max-width: 1100px) {
  .detail-services {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 480px) {
  .detail-services {
    grid-template-columns: 1fr;
  }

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
