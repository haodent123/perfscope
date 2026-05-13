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
            <YButton
              v-if="slide.primaryButton"
              preset="primary"
              tag="a"
              :href="slide.primaryButton.link"
            >
              {{ slide.primaryButton.label }}
            </YButton>
            <YButton
              v-if="slide.secondaryButton"
              preset="outline"
              tag="a"
              :href="slide.secondaryButton.link"
            >
              {{ slide.secondaryButton.label }}
            </YButton>
          </div>
          <div v-if="slide.stats && slide.stats.length" class="hero-stats">
            <template v-for="(stat, i) in slide.stats" :key="stat.label">
              <div class="stat-item">
                <CountUp :target="stat.value" />
                <span class="stat-unit">{{ stat.suffix }}</span>
                <span class="stat-label">{{ stat.label }}</span>
              </div>
              <div v-if="i < (slide.stats?.length ?? 0) - 1" class="stat-divider"></div>
            </template>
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
import YButton from '@/components/YButton.vue'
import CountUp from '@/components/CountUp.vue'

export interface HeroSlide {
  badge: string
  title: string
  description: string
  backgroundGradient: string
  primaryButton?: { label: string; link: string }
  secondaryButton?: { label: string; link: string }
  stats?: { value: number; suffix: string; label: string }[]
}

const slides: HeroSlide[] = [
  {
    badge: '🤖 AI机器人出海专家',
    title: '连接全球<br><span class="gradient-text">AI新势力出海</span><br>智慧物流解决方案',
    description:
      '专为AI机器人、智能硬件、科技产品出海定制跨境物流方案<br>覆盖40+国家，提供危险品申报、大件专运、海外仓储全链条服务',
    backgroundGradient: 'linear-gradient(135deg, #0F172A 0%, #1E3A5F 50%, #0EA5E9 100%)',
    primaryButton: { label: '了解AI出海方案', link: '#' },
    secondaryButton: { label: '运单追踪', link: '#' },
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
    primaryButton: { label: '查看外贸方案', link: '#' },
    secondaryButton: { label: '服务详情', link: '#' },
  },
  {
    badge: '🚢 港到港干线运输',
    title: '港到港<br><span class="gradient-text">跨境干线</span><br>大宗货物专运',
    description:
      '上海/广州/宁波始发，直达日本、韩国、东南亚、欧美主要港口<br>大件货物专属通道，安全高效，价格透明',
    backgroundGradient: 'linear-gradient(135deg, #0F2027 0%, #203A43 50%, #2C5364 100%)',
    primaryButton: { label: '立即询价', link: '#' },
    secondaryButton: { label: '服务路线图', link: '#' },
  },
]

const currentSlide = ref(0)
let intervalId: ReturnType<typeof setInterval> | null = null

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

// Touch support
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
  min-height: 600px;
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
  opacity: 0.05;
  background-image: radial-gradient(circle, #fff 1px, transparent 1px);
  background-size: 24px 24px;
}

.container {
  max-width: 1280px;
  margin: 0 auto;
  padding: 0 24px;
  width: 100%;
}

.hero-content {
  position: relative;
  z-index: 2;
  padding: 80px 24px;
}

.hero-badge {
  display: inline-block;
  background: rgba(255, 255, 255, 0.1);
  color: #fff;
  padding: 6px 16px;
  border-radius: 20px;
  font-size: 14px;
  font-weight: 500;
  margin-bottom: 20px;
  backdrop-filter: blur(8px);
}

.hero-title {
  color: #fff;
  font-size: 48px;
  font-weight: 700;
  line-height: 1.2;
  margin: 0 0 20px;
}

.hero-title :deep(.gradient-text) {
  background: linear-gradient(135deg, #38bdf8, #60a5fa);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.hero-desc {
  color: rgba(255, 255, 255, 0.8);
  font-size: 16px;
  line-height: 1.8;
  margin: 0 0 28px;
  max-width: 640px;
}

.hero-actions {
  display: flex;
  gap: 16px;
  margin-bottom: 48px;
}

.hero-stats {
  display: flex;
  align-items: center;
  gap: 32px;
  flex-wrap: wrap;
}

.stat-item {
  display: flex;
  align-items: baseline;
  gap: 4px;
}

.stat-item :deep(.count-up-value) {
  color: #fff;
  font-size: 28px;
  font-weight: 700;
}

.stat-unit {
  color: #fff;
  font-size: 28px;
  font-weight: 700;
}

.stat-label {
  color: rgba(255, 255, 255, 0.7);
  font-size: 14px;
  margin-left: 4px;
}

.stat-divider {
  width: 1px;
  height: 32px;
  background: rgba(255, 255, 255, 0.2);
}

.slider-controls {
  position: absolute;
  bottom: 24px;
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  gap: 10px;
  z-index: 3;
}

.slider-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  border: none;
  background: rgba(255, 255, 255, 0.4);
  cursor: pointer;
  transition: all 0.3s;
}

.slider-dot.active {
  background: #fff;
  width: 28px;
  border-radius: 5px;
}

.slider-arrow {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  width: 44px;
  height: 44px;
  border-radius: 50%;
  border: none;
  background: rgba(255, 255, 255, 0.1);
  color: #fff;
  font-size: 24px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s;
  z-index: 3;
  backdrop-filter: blur(4px);
}

.slider-arrow:hover {
  background: rgba(255, 255, 255, 0.25);
}

.slider-prev {
  left: 24px;
}

.slider-next {
  right: 24px;
}

@media (max-width: 768px) {
  .hero-title {
    font-size: 32px;
  }

  .hero-stats {
    gap: 16px;
  }

  .stat-divider {
    display: none;
  }

  .slider-arrow {
    display: none;
  }
}

@media (max-width: 480px) {
  .hero-title {
    font-size: 26px;
  }

  .hero-desc {
    font-size: 14px;
  }

  .hero-content {
    padding: 48px 16px;
  }

  .hero-actions {
    flex-direction: column;
    gap: 12px;
  }

  .hero-stats {
    gap: 12px;
  }

  .stat-item :deep(.count-up-value) {
    font-size: 22px;
  }

  .stat-unit {
    font-size: 22px;
  }

  .stat-label {
    font-size: 12px;
  }

  .container {
    padding: 0 16px;
  }

  .hero-slider {
    min-height: 520px;
  }
}
</style>
