<template>
  <section class="hero" @keydown.left="prevSlide" @keydown.right="nextSlide" tabindex="0">
    <div class="hero-slider">
      <div
        v-for="(slide, index) in slides"
        :key="index"
        class="hero-slide"
        :class="{ active: currentSlide === index }"
        :style="{ background: slide.backgroundGradient }"
      >
        <div class="hero-bg-pattern"></div>
        <div class="container hero-content">
          <div class="hero-badge">{{ slide.badge }}</div>
          <h1 class="hero-title" v-html="slide.title"></h1>
          <p class="hero-desc" v-html="slide.description"></p>
          <div class="hero-actions">
            <RouterLink
              v-if="slide.primaryRoute"
              :to="slide.primaryRoute"
              class="btn btn-primary btn-lg"
            >
              {{ slide.primaryLabel }}
            </RouterLink>
            <a
              v-else-if="slide.primaryLink"
              :href="slide.primaryLink"
              class="btn btn-primary btn-lg"
              target="_blank"
            >
              {{ slide.primaryLabel }}
            </a>
            <RouterLink
              v-if="slide.secondaryRoute"
              :to="slide.secondaryRoute"
              class="btn btn-outline btn-lg"
            >
              {{ slide.secondaryLabel }}
            </RouterLink>
            <a
              v-else-if="slide.secondaryLink"
              :href="slide.secondaryLink"
              class="btn btn-outline btn-lg"
              target="_blank"
            >
              {{ slide.secondaryLabel }}
            </a>
          </div>
          <div v-if="slide.stats && slide.stats.length" class="hero-stats">
            <template v-for="(stat, i) in slide.stats" :key="stat.label">
              <div class="stat-item">
                <span class="stat-num" :data-target="stat.value">{{ formatStat(stat) }}</span>
                <span class="stat-unit">{{ stat.suffix }}</span>
                <span class="stat-label">{{ stat.label }}</span>
              </div>
              <div v-if="i < (slide.stats?.length ?? 0) - 1" class="stat-divider"></div>
            </template>
          </div>
        </div>
        <!-- Globe Visual -->
        <div class="hero-visual">
          <div class="globe-wrap">
            <div class="globe"></div>
            <div class="orbit orbit-1"><div class="orbit-dot"></div></div>
            <div class="orbit orbit-2"><div class="orbit-dot"></div></div>
            <div class="orbit orbit-3"><div class="orbit-dot"></div></div>
          </div>
        </div>
      </div>
    </div>

    <div class="slider-controls">
      <button
        v-for="(_, index) in slides"
        :key="index"
        class="slider-dot"
        :class="{ active: currentSlide === index }"
        @click="goSlide(index)"
      ></button>
    </div>

    <button class="slider-arrow slider-prev" @click="prevSlide">&#8249;</button>
    <button class="slider-arrow slider-next" @click="nextSlide">&#8250;</button>
  </section>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'

export interface HeroSlide {
  badge: string
  title: string
  description: string
  backgroundGradient: string
  primaryLabel?: string
  primaryRoute?: string
  primaryLink?: string
  secondaryLabel?: string
  secondaryRoute?: string
  secondaryLink?: string
  stats?: { value: number; suffix: string; label: string }[]
}

const slides: HeroSlide[] = [
  {
    badge: '🤖 AI机器人出海专家',
    title: '连接全球<br><span class="gradient-text">AI新势力出海</span><br>智慧物流解决方案',
    description:
      '专为AI机器人、智能硬件、科技产品出海定制跨境物流方案<br>覆盖40+国家，提供危险品申报、大件专运、海外仓储全链条服务',
    backgroundGradient: 'linear-gradient(135deg, #0F172A 0%, #1E3A5F 50%, #0EA5E9 100%)',
    primaryLabel: '了解AI出海方案',
    primaryRoute: '/solutions?tab=ai',
    secondaryLabel: '运单追踪',
    secondaryRoute: '/support?tab=track',
    stats: [
      { value: 40, suffix: '+', label: '覆盖国家' },
      { value: 500, suffix: '+', label: '合作品牌' },
      { value: 8, suffix: '年', label: '行业积淀' },
      { value: 99.2, suffix: '%', label: '准时交付率' },
    ],
  },
  {
    badge: '🌐 传统外贸出海',
    title: '外贸出海<br><span class="gradient-text">一站到底</span><br>全链路供应链服务',
    description:
      '从国内工厂到海外终端客户，提供报关、运输、仓储、配送全链条服务<br>降低物流成本，提升订单履约效率',
    backgroundGradient: 'linear-gradient(135deg, #0C1445 0%, #1a3a6b 50%, #2563EB 100%)',
    primaryLabel: '查看外贸方案',
    primaryRoute: '/solutions?tab=trade',
    secondaryLabel: '服务详情',
    secondaryRoute: '/services',
  },
  {
    badge: '🚢 港到港干线运输',
    title: '港到港<br><span class="gradient-text">跨境干线</span><br>大宗货物专运',
    description:
      '上海/广州/宁波始发，直达日本、韩国、东南亚、欧美主要港口<br>大件货物专属通道，安全高效，价格透明',
    backgroundGradient: 'linear-gradient(135deg, #0F2027 0%, #203A43 50%, #2C5364 100%)',
    primaryLabel: '立即询价',
    primaryRoute: '/about?tab=contact',
    secondaryLabel: '服务路线图',
    secondaryRoute: '/services',
  },
]

const currentSlide = ref(0)
let intervalId: ReturnType<typeof setInterval> | null = null

function formatStat(stat: { value: number; suffix: string }) {
  const isFloat = stat.value % 1 !== 0
  return isFloat ? stat.value.toFixed(1) : String(stat.value)
}

function goSlide(index: number) {
  currentSlide.value = index
  resetAutoplay()
}

function nextSlide() {
  currentSlide.value = (currentSlide.value + 1) % slides.length
  resetAutoplay()
}

function prevSlide() {
  currentSlide.value = (currentSlide.value - 1 + slides.length) % slides.length
  resetAutoplay()
}

function startAutoplay() {
  intervalId = setInterval(() => {
    currentSlide.value = (currentSlide.value + 1) % slides.length
  }, 5000)
}

function resetAutoplay() {
  if (intervalId) clearInterval(intervalId)
  startAutoplay()
}

function onKeyDown(e: KeyboardEvent) {
  if (e.key === 'ArrowLeft') prevSlide()
  if (e.key === 'ArrowRight') nextSlide()
}

let touchStartX = 0
let touchEndX = 0

function onTouchStart(e: Event) {
  touchStartX = (e as TouchEvent).changedTouches[0].screenX
}

function onTouchEnd(e: Event) {
  touchEndX = (e as TouchEvent).changedTouches[0].screenX
  const diff = touchStartX - touchEndX
  if (Math.abs(diff) > 50) {
    if (diff > 0) nextSlide()
    else prevSlide()
  }
}

let heroEl: Element | null = null

onMounted(() => {
  startAutoplay()
  window.addEventListener('keydown', onKeyDown)
  heroEl = document.querySelector('.hero')
  if (heroEl) {
    heroEl.addEventListener('touchstart', onTouchStart, { passive: true })
    heroEl.addEventListener('touchend', onTouchEnd, { passive: true })
  }
})

onUnmounted(() => {
  if (intervalId) clearInterval(intervalId)
  window.removeEventListener('keydown', onKeyDown)
  if (heroEl) {
    heroEl.removeEventListener('touchstart', onTouchStart)
    heroEl.removeEventListener('touchend', onTouchEnd)
  }
})
</script>

<style scoped>
.hero {
  position: relative;
  overflow: hidden;
  outline: none;
}

.hero-slider {
  position: relative;
  width: 100%;
  min-height: calc(100vh - 104px);
}

.hero-slide {
  position: absolute;
  inset: 0;
  opacity: 0;
  transition: opacity 0.6s ease;
  display: flex;
  align-items: center;
}

.hero-slide.active {
  opacity: 1;
  position: relative;
}

.hero-bg-pattern {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(ellipse at 70% 20%, rgba(14,165,233,.15) 0%, transparent 60%),
    radial-gradient(ellipse at 10% 80%, rgba(99,102,241,.1) 0%, transparent 50%);
  pointer-events: none;
}

.container {
  max-width: 1240px;
  margin: 0 auto;
  padding: 0 24px;
  width: 100%;
}

.hero-content {
  position: relative;
  z-index: 2;
  padding: 80px 24px;
  max-width: 680px;
}

.hero-badge {
  display: inline-block;
  background: rgba(255,255,255,.1);
  border: 1px solid rgba(255,255,255,.2);
  color: rgba(255,255,255,.9);
  padding: 6px 18px;
  border-radius: 99px;
  font-size: 0.85rem;
  font-weight: 500;
  margin-bottom: 20px;
  backdrop-filter: blur(8px);
}

.hero-title {
  color: #fff;
  font-size: clamp(2.2rem, 5vw, 3.8rem);
  font-weight: 900;
  line-height: 1.18;
  margin: 0 0 20px;
}

.hero-title :deep(.gradient-text) {
  background: linear-gradient(135deg, #38BDF8, #818CF8, #A78BFA);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.hero-desc {
  font-size: 1.05rem;
  color: rgba(255,255,255,.75);
  line-height: 1.85;
  margin: 0 0 32px;
}

.hero-actions {
  display: flex;
  gap: 14px;
  flex-wrap: wrap;
  margin-bottom: 48px;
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
  text-decoration: none;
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
.btn-outline {
  background: transparent;
  color: white;
  border-color: rgba(255,255,255,.4);
}
.btn-outline:hover {
  background: rgba(255,255,255,.1);
  border-color: white;
}

.hero-stats {
  display: flex;
  align-items: center;
  gap: 24px;
  flex-wrap: wrap;
}

.stat-item {
  text-align: center;
  display: flex;
  align-items: baseline;
  gap: 2px;
}

.stat-num {
  font-size: 2rem;
  font-weight: 800;
  color: white;
  font-family: 'Inter', sans-serif;
  line-height: 1;
}

.stat-unit {
  font-size: 1rem;
  font-weight: 700;
  color: #0EA5E9;
}

.stat-label {
  display: block;
  font-size: 0.78rem;
  color: rgba(255,255,255,.6);
  margin-top: 4px;
  letter-spacing: 0.05em;
  margin-left: 4px;
}

.stat-divider {
  width: 1px;
  height: 36px;
  background: rgba(255,255,255,.2);
}

/* Globe Visual */
.hero-visual {
  position: absolute;
  right: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 500px;
  height: 500px;
  display: flex;
  align-items: center;
  justify-content: center;
  pointer-events: none;
  z-index: 1;
}
.globe-wrap {
  position: relative;
  width: 360px;
  height: 360px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.globe {
  width: 240px;
  height: 240px;
  border-radius: 50%;
  background: radial-gradient(circle at 35% 35%, rgba(56,189,248,.4), rgba(29,78,216,.8));
  border: 1px solid rgba(56,189,248,.4);
  box-shadow: 0 0 60px rgba(56,189,248,.2), inset 0 0 40px rgba(29,78,216,.3);
  position: relative;
}
.orbit {
  position: absolute;
  border: 1px dashed rgba(255,255,255,.15);
  border-radius: 50%;
  animation: spin 8s linear infinite;
}
.orbit-1 { width: 280px; height: 280px; top: 50%; left: 50%; transform: translate(-50%,-50%) rotateX(65deg); animation-duration: 6s; }
.orbit-2 { width: 330px; height: 330px; top: 50%; left: 50%; transform: translate(-50%,-50%) rotateX(65deg) rotateZ(45deg); animation-duration: 9s; animation-direction: reverse; }
.orbit-3 { width: 380px; height: 380px; top: 50%; left: 50%; transform: translate(-50%,-50%) rotateX(40deg) rotateZ(20deg); animation-duration: 12s; }
.orbit-dot {
  width: 8px; height: 8px;
  background: #0EA5E9;
  border-radius: 50%;
  position: absolute;
  top: -4px; left: 50%;
  box-shadow: 0 0 12px #0EA5E9;
}
@keyframes spin { to { transform: translate(-50%,-50%) rotateX(65deg) rotate(360deg); } }

/* Slider Controls */
.slider-controls {
  position: absolute;
  bottom: 32px;
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  gap: 8px;
  z-index: 10;
}
.slider-dot {
  width: 8px; height: 8px;
  border-radius: 99px;
  background: rgba(255,255,255,.4);
  cursor: pointer;
  transition: all 0.25s;
  border: none;
}
.slider-dot.active { background: white; width: 24px; }
.slider-arrow {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  z-index: 10;
  width: 44px; height: 44px;
  background: rgba(255,255,255,.15);
  border: 1px solid rgba(255,255,255,.25);
  backdrop-filter: blur(8px);
  border-radius: 50%;
  color: white;
  font-size: 1.5rem;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.25s;
}
.slider-arrow:hover { background: rgba(255,255,255,.25); transform: translateY(-50%) scale(1.1); }
.slider-prev { left: 24px; }
.slider-next { right: 24px; }

@media (max-width: 1100px) {
  .hero-visual { display: none; }
}
@media (max-width: 768px) {
  .hero-title { font-size: 32px; }
  .hero-stats { gap: 16px; }
  .stat-divider { display: none; }
  .slider-arrow { display: none; }
}
@media (max-width: 480px) {
  .hero-title { font-size: 26px; }
  .hero-desc { font-size: 14px; }
  .hero-content { padding: 48px 16px; }
  .hero-actions { flex-direction: column; gap: 12px; }
  .hero-stats { gap: 12px; }
  .stat-num { font-size: 22px; }
  .stat-unit { font-size: 22px; }
  .stat-label { font-size: 12px; }
  .container { padding: 0 16px; }
  .hero-slider { min-height: 520px; }
}
</style>
