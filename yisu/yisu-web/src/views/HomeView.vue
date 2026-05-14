<template>
  <div class="home-page">
    <HeroSection />
    <TrackBar />

    <!-- Services Overview -->
    <section class="section services-overview">
      <div class="container">
        <div class="section-header">
          <div class="section-badge">产品服务</div>
          <h2 class="section-title">全面的国际物流服务矩阵</h2>
          <p class="section-desc">
            从单件快递到整柜货物，从标准品到精密设备，翼速为您提供安全、高效、透明的全球物流服务
          </p>
        </div>
        <div class="services-grid">
          <RouterLink
            v-for="(card, index) in serviceCards"
            :key="index"
            :to="card.route"
            class="service-card"
            :class="{ featured: card.featured }"
          >
            <div v-if="card.featured" class="service-badge-tag">推荐</div>
            <div class="service-icon" v-html="card.icon"></div>
            <h3>{{ card.title }}</h3>
            <p>{{ card.description }}</p>
            <div class="service-tags">
              <span v-for="(tag, ti) in card.tags" :key="ti">{{ tag }}</span>
            </div>
            <span class="service-arrow">→</span>
          </RouterLink>
        </div>
      </div>
    </section>

    <!-- AI Solution Section -->
    <section class="section ai-solution-section">
      <div class="container">
        <div class="ai-solution-wrap">
          <div class="ai-sol-left">
            <div class="section-badge">核心优势</div>
            <h2 class="section-title" style="color: white">
              AI机器人出海<br />专属物流方案
            </h2>
            <p class="ai-sol-desc">
              AI机器人产品出口面临超大件运输、精密设备防护、危品申报、目的地清关合规等特殊挑战。翼速凭借8年AI硬件出海经验，提供从工厂到终端客户的完整解决方案。
            </p>
            <div class="ai-features">
              <div class="ai-feature">
                <span class="ai-feat-icon">🤖</span>
                <div>
                  <strong>智能硬件专运</strong>
                  <p>机器臂、服务机器人、无人机等精密设备专属包装+运输方案</p>
                </div>
              </div>
              <div class="ai-feature">
                <span class="ai-feat-icon">📋</span>
                <div>
                  <strong>危品/锂电申报</strong>
                  <p>专业报关团队，熟悉IATA、IMDG规范，确保合规通关</p>
                </div>
              </div>
              <div class="ai-feature">
                <span class="ai-feat-icon">🌍</span>
                <div>
                  <strong>多国联动</strong>
                  <p>中国→日本→东南亚→欧美联动仓储，支持B2B/B2C混合模式</p>
                </div>
              </div>
            </div>
            <RouterLink to="/solutions?tab=ai" class="btn btn-primary btn-lg ai-cta">
              获取专属方案 →
            </RouterLink>
          </div>
          <div class="ai-sol-right">
            <div class="ai-sol-visual">
              <div class="route-map">
                <div class="route-node cn">
                  <span>🇨🇳</span>中国
                </div>
                <div class="route-line">
                  <div class="route-plane">✈</div>
                  <div class="route-ship">🚢</div>
                </div>
                <div class="route-hubs">
                  <div class="route-hub"><span>🇯🇵</span>日本</div>
                  <div class="route-hub"><span>🇺🇸</span>美国</div>
                  <div class="route-hub"><span>🇩🇪</span>德国</div>
                  <div class="route-hub"><span>🇬🇧</span>英国</div>
                  <div class="route-hub"><span>🇦🇺</span>澳洲</div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>

    <StatsSection />

    <!-- Why Choose Us -->
    <section class="section why-section">
      <div class="container">
        <div class="section-header">
          <div class="section-badge">为什么选择翼速</div>
          <h2 class="section-title">专业积累，值得托付</h2>
        </div>
        <div class="why-grid">
          <div v-for="(item, index) in whyItems" :key="index" class="why-card">
            <div class="why-icon" :class="`why-icon-${index + 1}`">
              <svg width="28" height="28" fill="none" viewBox="0 0 28 28" v-html="item.icon"></svg>
            </div>
            <h3>{{ item.title }}</h3>
            <p>{{ item.desc }}</p>
          </div>
        </div>
      </div>
    </section>

    <!-- News Section -->
    <section class="section news-section">
      <div class="container">
        <div class="section-header">
          <div class="section-badge">最新动态</div>
          <h2 class="section-title">新闻资讯</h2>
          <RouterLink to="/about?tab=news" class="section-more">查看全部 →</RouterLink>
        </div>
        <div class="news-grid">
          <RouterLink to="/about?tab=news" class="news-card featured-news">
            <div class="news-img-placeholder news-img-1"></div>
            <div class="news-content">
              <span class="news-tag">行业动态</span>
              <h3>翼速与多家AI机器人头部企业达成战略合作，推出出海专属通道</h3>
              <p>
                随着AI机器人产业快速发展，越来越多的国产AI机器人品牌走向国际市场。翼速国际物流推出…
              </p>
              <div class="news-meta"><span>2026-04-15</span></div>
            </div>
          </RouterLink>
          <div class="news-list">
            <RouterLink
              v-for="(news, index) in newsList"
              :key="index"
              to="/about?tab=news"
              class="news-item"
            >
              <div class="news-item-date">
                <span class="day">{{ news.day }}</span>
                <span class="month">{{ news.month }}</span>
              </div>
              <div class="news-item-info">
                <span class="news-tag-sm">{{ news.tag }}</span>
                <h4>{{ news.title }}</h4>
              </div>
            </RouterLink>
          </div>
        </div>
      </div>
    </section>

    <!-- CTA Section -->
    <section class="section cta-section">
      <div class="container">
        <div class="cta-inner">
          <h2>开启您的全球物流之旅</h2>
          <p>专业团队为您定制最优出海物流方案，欢迎联系获取报价</p>
          <div class="cta-actions">
            <RouterLink to="/about?tab=contact" class="btn btn-white btn-lg cta-btn">
              免费咨询
            </RouterLink>
            <a href="tel:400XXXXXXX" class="btn btn-outline-white btn-lg cta-btn-outline">
              📞 400-XXX-XXXX
            </a>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { RouterLink } from 'vue-router'
import HeroSection from '@/components/HeroSection.vue'
import TrackBar from '@/components/TrackBar.vue'
import StatsSection from '@/components/StatsSection.vue'

const serviceCards = [
  {
    icon: '<svg width="32" height="32" viewBox="0 0 32 32" fill="none"><path d="M4 8h24v16H4V8z" stroke="currentColor" stroke-width="2" stroke-linecap="round"/><path d="M4 12h24M10 12v12M22 12v12" stroke="currentColor" stroke-width="2"/></svg>',
    title: '跨境直邮',
    description: '门到门全程服务，中国出口至全球主要国家，含清关、配送一体',
    tags: ['DDP关税包', '全程追踪', '安全可靠'],
    route: '/services?tab=enterprise',
  },
  {
    icon: '<svg width="32" height="32" viewBox="0 0 32 32" fill="none"><circle cx="16" cy="16" r="12" stroke="currentColor" stroke-width="2"/><path d="M8 16h16M16 8c-3 4-3 12 0 16M16 8c3 4 3 12 0 16" stroke="currentColor" stroke-width="2"/></svg>',
    title: '国际快递',
    description: '与DHL、UPS、FedEx深度合作，提供优惠渠道价格，72小时送达主要市场',
    tags: ['时效保障', '优惠价格', '全球网络'],
    featured: true,
    route: '/services?tab=enterprise',
  },
  {
    icon: '<svg width="32" height="32" viewBox="0 0 32 32" fill="none"><rect x="2" y="8" width="28" height="18" rx="2" stroke="currentColor" stroke-width="2"/><path d="M6 8V6a2 2 0 012-2h16a2 2 0 012 2v2" stroke="currentColor" stroke-width="2"/><path d="M10 14h12M10 18h8" stroke="currentColor" stroke-width="2" stroke-linecap="round"/></svg>',
    title: '仓配一体',
    description: '海外仓+末公里配送，降低头程成本，提升本地配送时效，支持FBA备货',
    tags: ['海外仓', 'FBA备货', '退货处理'],
    route: '/services?tab=enterprise',
  },
  {
    icon: '<svg width="32" height="32" viewBox="0 0 32 32" fill="none"><path d="M4 20L16 6l12 14" stroke="currentColor" stroke-width="2" stroke-linecap="round"/><path d="M10 26V14h12v12" stroke="currentColor" stroke-width="2"/></svg>',
    title: '前置云仓',
    description: '在目标市场就近备货，大幅缩短交货周期，提升客户满意度',
    tags: ['快速响应', '库存管理', '智能补货'],
    route: '/services?tab=enterprise',
  },
  {
    icon: '<svg width="32" height="32" viewBox="0 0 32 32" fill="none"><path d="M4 24L28 24M6 24V14l6-6h8l8 6v10" stroke="currentColor" stroke-width="2" stroke-linecap="round"/><rect x="12" y="18" width="8" height="6" stroke="currentColor" stroke-width="2"/></svg>',
    title: '港到港干线',
    description: '上海/广州至日本、美国、欧洲主要港口，整柜/拼柜均可，安全高效',
    tags: ['整柜', '拼柜LCL', '大件专运'],
    route: '/services?tab=enterprise',
  },
  {
    icon: '<svg width="32" height="32" viewBox="0 0 32 32" fill="none"><path d="M16 4l10 6v12L16 28 6 22V10L16 4z" stroke="currentColor" stroke-width="2"/><path d="M16 4v24M6 10l10 6 10-6" stroke="currentColor" stroke-width="2"/></svg>',
    title: '全域一站式',
    description: '整合报关、运输、仓储、配送、退换货全流程，一个账号管理全球订单',
    tags: ['一站式', '全链条', '报表分析'],
    route: '/services?tab=enterprise',
  },
]

const whyItems = [
  {
    icon: '<circle cx="14" cy="14" r="12" stroke="currentColor" stroke-width="2"/><path d="M8 14l4 4 8-8" stroke="currentColor" stroke-width="2" stroke-linecap="round"/>',
    title: '深耕AI出海',
    desc: '专注AI硬件、机器人、智能设备等新兴品类出海，积累丰富的特种货物运输经验',
  },
  {
    icon: '<rect x="2" y="6" width="24" height="16" rx="3" stroke="currentColor" stroke-width="2"/><path d="M6 10h16M6 14h10" stroke="currentColor" stroke-width="2" stroke-linecap="round"/>',
    title: '透明价格体系',
    desc: '在线询价、实时报价，无隐性费用，所有费用明细清晰可查，让您放心托运',
  },
  {
    icon: '<path d="M14 2l3 9h9l-7.5 5.5L21 26 14 21l-7 5 2.5-9.5L2 11h9L14 2z" stroke="currentColor" stroke-width="2" stroke-linejoin="round"/>',
    title: '全程可视化追踪',
    desc: '实时更新货物状态，从发出到签收每个节点清晰呈现，支持多单批量查询',
  },
  {
    icon: '<circle cx="14" cy="10" r="5" stroke="currentColor" stroke-width="2"/><path d="M4 26c0-5.523 4.477-10 10-10s10 4.477 10 10" stroke="currentColor" stroke-width="2" stroke-linecap="round"/>',
    title: '专属客户经理',
    desc: '每位企业客户配备专属服务团队，7×24小时在线，随时响应您的物流需求',
  },
]

const newsList = [
  { day: '10', month: '04月', tag: '公司公告', title: '翼速日本仓正式投入运营，覆盖东京、大阪核心区域配送' },
  { day: '02', month: '04月', tag: '政策解读', title: '2026年最新跨境电商监管政策解读及应对策略' },
  { day: '28', month: '03月', tag: '物流知识', title: 'AI硬件出口报关注意事项：锂电池、危品如何合规申报' },
  { day: '20', month: '03月', tag: '行业动态', title: '翼速荣获"2025年度最佳跨境物流服务商"称号' },
]
</script>

<style scoped>
.home-page {
  color: #0F172A;
}

.section {
  padding: 80px 0;
}

.container {
  max-width: 1240px;
  margin: 0 auto;
  padding: 0 24px;
}

.section-header {
  text-align: center;
  margin-bottom: 56px;
  position: relative;
}

.section-badge {
  display: inline-block;
  background: linear-gradient(135deg, #1D4ED8, #0EA5E9);
  color: white;
  font-size: 0.78rem;
  font-weight: 600;
  padding: 5px 16px;
  border-radius: 99px;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  margin-bottom: 14px;
}

.section-title {
  font-size: clamp(1.8rem, 3vw, 2.5rem);
  font-weight: 800;
  line-height: 1.25;
  color: #0F172A;
  margin-bottom: 14px;
}

.section-desc {
  font-size: 1.05rem;
  color: #475569;
  max-width: 640px;
  margin: 0 auto;
  line-height: 1.8;
}

.section-more {
  position: absolute;
  right: 0;
  top: 50%;
  transform: translateY(-50%);
  color: #1D4ED8;
  text-decoration: none;
  font-size: 0.95rem;
  font-weight: 500;
}
.section-more:hover { color: #0EA5E9; }

/* Services */
.services-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
}
.service-card {
  background: white;
  border: 1px solid #E2E8F0;
  border-radius: 12px;
  padding: 28px 24px 24px;
  transition: all 0.25s;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  text-decoration: none;
  color: inherit;
  display: block;
}
.service-card::before {
  content: '';
  position: absolute;
  top: 0; left: 0; right: 0;
  height: 3px;
  background: linear-gradient(90deg, #1D4ED8, #0EA5E9);
  transform: scaleX(0);
  transition: transform 0.25s;
  transform-origin: left;
}
.service-card:hover {
  border-color: #3B82F6;
  box-shadow: 0 10px 40px rgba(0,0,0,.12), 0 4px 12px rgba(0,0,0,.08);
  transform: translateY(-4px);
}
.service-card:hover::before { transform: scaleX(1); }
.service-card.featured {
  background: linear-gradient(135deg, #EFF6FF, #DBEAFE);
  border-color: #BFDBFE;
}
.service-badge-tag {
  position: absolute;
  top: 16px; right: 16px;
  background: #1D4ED8;
  color: white;
  font-size: 0.72rem;
  font-weight: 600;
  padding: 3px 10px;
  border-radius: 99px;
}
.service-icon {
  width: 56px; height: 56px;
  background: linear-gradient(135deg, #EFF6FF, #DBEAFE);
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #1D4ED8;
  margin-bottom: 16px;
}
.service-card.featured .service-icon {
  background: linear-gradient(135deg, #1D4ED8, #0EA5E9);
  color: white;
}
.service-card h3 {
  font-size: 1.1rem;
  font-weight: 700;
  margin-bottom: 10px;
  color: #0F172A;
}
.service-card p {
  font-size: 0.88rem;
  color: #475569;
  line-height: 1.7;
  margin-bottom: 14px;
}
.service-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 12px;
}
.service-tags span {
  background: #F8FAFC;
  color: #475569;
  font-size: 0.75rem;
  padding: 3px 9px;
  border-radius: 99px;
  border: 1px solid #E2E8F0;
}
.service-arrow {
  color: #1D4ED8;
  font-size: 1rem;
  font-weight: 700;
  display: block;
  transition: transform 0.25s;
}
.service-card:hover .service-arrow { transform: translateX(4px); }

/* AI Solution */
.ai-solution-section {
  background: linear-gradient(135deg, #0F172A 0%, #1E3A5F 60%, #0C1A3A 100%);
  position: relative;
  overflow: hidden;
}
.ai-solution-section::before {
  content: '';
  position: absolute;
  inset: 0;
  background:
    radial-gradient(ellipse at 20% 50%, rgba(29,78,216,.2) 0%, transparent 60%),
    radial-gradient(ellipse at 80% 20%, rgba(14,165,233,.15) 0%, transparent 50%);
  pointer-events: none;
}
.ai-solution-wrap {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 80px;
  align-items: center;
  position: relative;
  z-index: 1;
}
.ai-sol-desc {
  color: rgba(255,255,255,.75);
  margin: 1.5rem 0 2rem;
  line-height: 1.8;
}
.ai-features { display: flex; flex-direction: column; gap: 20px; }
.ai-feature {
  display: flex;
  gap: 14px;
  align-items: flex-start;
}
.ai-feat-icon {
  font-size: 1.5rem;
  flex-shrink: 0;
  margin-top: 2px;
}
.ai-feature strong {
  display: block;
  font-size: 1rem;
  font-weight: 700;
  color: white;
  margin-bottom: 4px;
}
.ai-feature p { font-size: 0.88rem; color: rgba(255,255,255,.6); margin: 0; }
.ai-cta {
  margin-top: 2rem;
  display: inline-flex;
  text-decoration: none;
}
.btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 10px 22px;
  border-radius: 6px;
  font-size: 0.92rem;
  font-weight: 600;
  transition: all 0.25s;
  cursor: pointer;
  letter-spacing: 0.02em;
  border: 2px solid transparent;
  white-space: nowrap;
}
.btn-lg { padding: 14px 32px; font-size: 1rem; border-radius: 10px; }
.btn-primary {
  background: linear-gradient(135deg, #1D4ED8, #3B82F6);
  color: white;
  box-shadow: 0 8px 32px rgba(29,78,216,.25);
}
.btn-primary:hover {
  transform: translateY(-2px);
  box-shadow: 0 12px 40px rgba(29,78,216,.35);
  background: linear-gradient(135deg, #1E3A8A, #1D4ED8);
}
.ai-sol-visual {
  display: flex;
  align-items: center;
  justify-content: center;
}
.route-map {
  background: rgba(255,255,255,.06);
  border: 1px solid rgba(255,255,255,.12);
  border-radius: 20px;
  padding: 36px 32px;
  backdrop-filter: blur(8px);
  width: 100%;
}
.route-node.cn {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 1.1rem;
  font-weight: 700;
  color: white;
  margin-bottom: 20px;
}
.route-node.cn span { font-size: 1.6rem; }
.route-line {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 20px;
  padding: 12px 16px;
  background: rgba(255,255,255,.05);
  border-radius: 8px;
  border: 1px solid rgba(255,255,255,.1);
}
.route-plane, .route-ship { font-size: 1.4rem; }
.route-hubs {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
}
.route-hub {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 10px 8px;
  background: rgba(255,255,255,.06);
  border-radius: 8px;
  border: 1px solid rgba(255,255,255,.1);
  font-size: 0.8rem;
  color: rgba(255,255,255,.8);
  font-weight: 500;
  transition: all 0.25s;
}
.route-hub span { font-size: 1.4rem; }
.route-hub:hover { background: rgba(255,255,255,.12); border-color: #0EA5E9; }

/* Why Choose Us */
.why-section { background: #F8FAFC; }
.why-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
}
.why-card {
  background: white;
  border: 1px solid #E2E8F0;
  border-radius: 12px;
  padding: 32px 24px;
  text-align: center;
  transition: all 0.25s;
}
.why-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 10px 40px rgba(0,0,0,.12), 0 4px 12px rgba(0,0,0,.08);
}
.why-icon {
  width: 60px; height: 60px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 18px;
}
.why-icon-1 { background: #EFF6FF; color: #1D4ED8; }
.why-icon-2 { background: #F0FDF4; color: #10B981; }
.why-icon-3 { background: #FFF7ED; color: #F59E0B; }
.why-icon-4 { background: #FDF2F8; color: #A855F7; }
.why-card h3 { font-size: 1.05rem; font-weight: 700; margin-bottom: 10px; }
.why-card p { font-size: 0.875rem; color: #475569; line-height: 1.75; }

/* News */
.news-section { background: white; }
.news-section .section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  text-align: left;
  flex-wrap: wrap;
  gap: 12px;
}
.news-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 24px;
}
.featured-news {
  background: #F8FAFC;
  border: 1px solid #E2E8F0;
  border-radius: 12px;
  overflow: hidden;
  transition: all 0.25s;
  cursor: pointer;
  text-decoration: none;
  color: inherit;
  display: block;
}
.featured-news:hover { box-shadow: 0 10px 40px rgba(0,0,0,.12), 0 4px 12px rgba(0,0,0,.08); transform: translateY(-3px); }
.news-img-placeholder {
  height: 200px;
  background: linear-gradient(135deg, #1E3A5F, #0EA5E9);
}
.news-content { padding: 20px; }
.news-tag {
  display: inline-block;
  background: #EFF6FF;
  color: #1D4ED8;
  font-size: 0.72rem;
  font-weight: 700;
  padding: 3px 10px;
  border-radius: 99px;
  margin-bottom: 10px;
  letter-spacing: 0.05em;
}
.news-content h3 {
  font-size: 1rem;
  font-weight: 700;
  line-height: 1.5;
  margin-bottom: 8px;
  color: #0F172A;
}
.news-content p {
  font-size: 0.875rem;
  color: #475569;
  line-height: 1.7;
  margin-bottom: 10px;
}
.news-meta { font-size: 0.78rem; color: #94A3B8; }
.news-list { display: flex; flex-direction: column; gap: 12px; }
.news-item {
  display: flex;
  gap: 16px;
  align-items: flex-start;
  padding: 16px;
  background: #F8FAFC;
  border: 1px solid #E2E8F0;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.25s;
  text-decoration: none;
  color: inherit;
}
.news-item:hover { background: white; box-shadow: 0 1px 3px rgba(0,0,0,.08), 0 1px 2px rgba(0,0,0,.06); }
.news-item-date {
  display: flex;
  flex-direction: column;
  align-items: center;
  flex-shrink: 0;
  background: #1D4ED8;
  color: white;
  border-radius: 8px;
  padding: 8px 12px;
  min-width: 52px;
}
.news-item-date .day { font-size: 1.3rem; font-weight: 800; line-height: 1; }
.news-item-date .month { font-size: 0.68rem; margin-top: 2px; opacity: .85; }
.news-item-info { flex: 1; }
.news-tag-sm {
  display: inline-block;
  background: #EFF6FF;
  color: #1D4ED8;
  font-size: 0.7rem;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 99px;
  margin-bottom: 6px;
}
.news-item-info h4 {
  font-size: 0.9rem;
  font-weight: 600;
  line-height: 1.5;
  color: #0F172A;
}

/* CTA */
.cta-section {
  background: linear-gradient(135deg, #1E3A8A, #1D4ED8, #0EA5E9);
  padding: 80px 0;
  text-align: center;
}
.cta-inner h2 {
  color: #fff;
  font-size: 32px;
  font-weight: 700;
  margin: 0 0 12px;
}
.cta-inner p {
  color: rgba(255,255,255,.85);
  font-size: 16px;
  margin: 0 0 32px;
}
.cta-actions {
  display: flex;
  gap: 16px;
  justify-content: center;
}
.btn-white {
  background: white;
  color: #1D4ED8;
  border-color: white;
}
.btn-white:hover {
  background: #F1F5F9;
  transform: translateY(-2px);
}
.btn-outline-white {
  background: transparent;
  color: white;
  border-color: rgba(255,255,255,.6);
}
.btn-outline-white:hover {
  background: rgba(255,255,255,.1);
  border-color: white;
}

@media (max-width: 1100px) {
  .services-grid { grid-template-columns: repeat(2, 1fr); }
  .why-grid { grid-template-columns: repeat(2, 1fr); }
  .news-grid { grid-template-columns: 1fr; }
  .ai-solution-wrap { gap: 40px; }
}
@media (max-width: 900px) {
  .ai-solution-wrap { grid-template-columns: 1fr; }
  .section-more { position: static; transform: none; }
}
@media (max-width: 480px) {
  .section { padding: 48px 0; }
  .container { padding: 0 16px; }
  .section-title { font-size: 24px; }
  .section-desc { font-size: 14px; }
  .services-grid { grid-template-columns: 1fr; gap: 16px; }
  .why-grid { grid-template-columns: 1fr; gap: 16px; }
  .news-grid { gap: 16px; }
  .news-item { padding: 12px; }
  .news-item-date { min-width: 48px; padding: 8px; }
  .news-item-date .day { font-size: 20px; }
  .news-item-info h4 { font-size: 14px; }
  .cta-inner h2 { font-size: 24px; }
  .cta-inner p { font-size: 14px; }
  .cta-actions { flex-direction: column; align-items: center; }
  .ai-sol-desc { font-size: 14px; }
  .route-map { padding: 20px; }
}
</style>
