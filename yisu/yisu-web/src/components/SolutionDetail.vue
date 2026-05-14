<template>
  <section class="section">
    <div class="container">
      <div class="solution-detail-wrap">
        <!-- Intro -->
        <div class="sol-intro">
          <div class="section-badge">{{ badge }}</div>
          <h2 class="section-title" v-html="titleHtml" />
          <p class="section-desc">{{ desc }}</p>
        </div>

        <!-- Pain Points -->
        <div v-if="painPoints && painPoints.length" class="pain-points">
          <h3>行业痛点</h3>
          <div class="pain-grid">
            <div v-for="(p, i) in painPoints" :key="i" class="pain-card">
              <span class="pain-icon">{{ p.icon || '⚠️' }}</span>
              <h4>{{ p.title }}</h4>
              <p>{{ p.desc }}</p>
            </div>
          </div>
        </div>

        <!-- Flow Steps -->
        <div v-if="flowSteps && flowSteps.length" class="solution-flow">
          <h3>翼速解决方案</h3>
          <div class="flow-steps">
            <template v-for="(step, i) in flowSteps" :key="i">
              <div class="flow-step">
                <div class="flow-num">{{ step.num }}</div>
                <h4>{{ step.title }}</h4>
                <p>{{ step.desc }}</p>
              </div>
              <div v-if="i < flowSteps.length - 1" class="flow-arrow">→</div>
            </template>
          </div>
        </div>

        <!-- Service Cards (for simple solutions) -->
        <div v-if="serviceCards && serviceCards.length" class="trade-services">
          <div v-for="(c, i) in serviceCards" :key="i" class="trade-card">
            <div class="tc-icon">{{ c.icon }}</div>
            <h4>{{ c.title }}</h4>
            <p>{{ c.desc }}</p>
          </div>
        </div>

        <!-- CTA -->
        <div v-if="ctaButtons && ctaButtons.length" class="sol-cta">
          <template v-for="(btn, i) in ctaButtons" :key="i">
            <a
              v-if="btn.link?.startsWith('http') || btn.link?.startsWith('tel:')"
              :href="btn.link"
              target="_blank"
              class="cta-link"
            >
              <YButton :preset="btn.preset || 'primary'" tag="span">{{ btn.label }}</YButton>
            </a>
            <RouterLink v-else :to="btn.link || '#contact'" class="cta-link">
              <YButton :preset="btn.preset || 'primary'" tag="span">{{ btn.label }}</YButton>
            </RouterLink>
          </template>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { RouterLink } from 'vue-router'
import YButton from './YButton.vue'

interface PainPoint {
  icon?: string
  title: string
  desc: string
}

interface FlowStep {
  num: string
  title: string
  desc: string
}

interface ServiceCard {
  icon: string
  title: string
  desc: string
}

interface CtaButton {
  label: string
  link?: string
  preset?: string
}

defineProps<{
  badge: string
  titleHtml: string
  desc: string
  painPoints?: PainPoint[]
  flowSteps?: FlowStep[]
  serviceCards?: ServiceCard[]
  ctaButtons?: CtaButton[]
}>()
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

.sol-intro {
  text-align: center;
  margin-bottom: 48px;
}

.section-badge {
  display: inline-block;
  background: rgba(255, 107, 0, 0.1);
  color: var(--primary, #1D4ED8);
  padding: 4px 14px;
  border-radius: 20px;
  font-size: 13px;
  font-weight: 500;
  margin-bottom: 12px;
}

.section-title {
  font-size: 28px;
  font-weight: 700;
  color: var(--text-primary, #0F172A);
  margin: 0 0 12px;
  line-height: 1.3;
}

.section-desc {
  color: var(--text-secondary, #475569);
  font-size: 16px;
  max-width: 640px;
  margin: 0 auto;
  line-height: 1.6;
}

/* Pain Points */
.pain-points {
  margin-bottom: 48px;
}

.pain-points h3 {
  color: var(--text-primary, #0F172A);
  font-size: 20px;
  font-weight: 600;
  margin: 0 0 20px;
}

.pain-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
}

.pain-card {
  background-color: var(--bg-card, #FFFFFF);
  border: 1px solid var(--border-color, #E2E8F0);
  border-radius: var(--radius-md, 8px);
  padding: 24px;
  transition: all 0.3s ease;
}

.pain-card:hover {
  border-color: var(--primary, #ff6b00);
}

.pain-icon {
  font-size: 24px;
  margin-bottom: 8px;
  display: block;
}

.pain-card h4 {
  color: var(--text-primary, #0F172A);
  font-size: 15px;
  font-weight: 600;
  margin: 0 0 8px;
}

.pain-card p {
  color: var(--text-secondary, #475569);
  font-size: 13px;
  line-height: 1.5;
  margin: 0;
}

/* Flow Steps */
.solution-flow {
  margin-bottom: 48px;
}

.solution-flow h3 {
  color: var(--text-primary, #0F172A);
  font-size: 20px;
  font-weight: 600;
  margin: 0 0 20px;
}

.flow-steps {
  display: flex;
  align-items: stretch;
  gap: 12px;
  overflow-x: auto;
  padding-bottom: 8px;
}

.flow-step {
  flex: 1;
  min-width: 140px;
  background-color: var(--bg-card, #FFFFFF);
  border: 1px solid var(--border-color, #E2E8F0);
  border-radius: var(--radius-md, 8px);
  padding: 20px;
  text-align: center;
}

.flow-num {
  font-size: 24px;
  font-weight: 800;
  color: var(--primary, #1D4ED8);
  margin-bottom: 8px;
}

.flow-step h4 {
  color: var(--text-primary, #0F172A);
  font-size: 15px;
  font-weight: 600;
  margin: 0 0 6px;
}

.flow-step p {
  color: var(--text-secondary, #475569);
  font-size: 13px;
  line-height: 1.5;
  margin: 0;
}

.flow-arrow {
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--primary, #1D4ED8);
  font-size: 20px;
  font-weight: 700;
  flex-shrink: 0;
}

/* Trade / Service Cards */
.trade-services {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
  margin-bottom: 48px;
}

.trade-card {
  background-color: var(--bg-card, #FFFFFF);
  border: 1px solid var(--border-color, #E2E8F0);
  border-radius: var(--radius-md, 8px);
  padding: 24px;
  text-align: center;
  transition: all 0.3s ease;
}

.trade-card:hover {
  transform: translateY(-4px);
  border-color: var(--primary, #ff6b00);
}

.tc-icon {
  font-size: 32px;
  margin-bottom: 12px;
}

.trade-card h4 {
  color: var(--text-primary, #0F172A);
  font-size: 16px;
  font-weight: 600;
  margin: 0 0 8px;
}

.trade-card p {
  color: var(--text-secondary, #475569);
  font-size: 13px;
  line-height: 1.5;
  margin: 0;
}

/* CTA */
.sol-cta {
  display: flex;
  gap: 16px;
  justify-content: center;
  flex-wrap: wrap;
}

.cta-link {
  text-decoration: none;
  display: inline-flex;
}

@media (max-width: 1100px) {
  .pain-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .trade-services {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 900px) {
  .flow-steps {
    flex-wrap: wrap;
  }
  .flow-step {
    min-width: calc(50% - 20px);
  }
  .flow-arrow {
    display: none;
  }
}

@media (max-width: 480px) {
  .container {
    padding: 0 16px;
  }

  .section-title {
    font-size: 24px;
  }

  .pain-grid {
    grid-template-columns: 1fr;
  }

  .flow-step {
    min-width: 100%;
  }

  .trade-services {
    grid-template-columns: 1fr;
  }

  .sol-cta {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
