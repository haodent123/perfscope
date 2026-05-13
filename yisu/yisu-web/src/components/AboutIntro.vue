<template>
  <section class="section">
    <div class="container">
      <div class="about-intro-wrap">
        <div class="about-text">
          <div class="section-badge">关于翼速</div>
          <h2 class="section-title">让每一件出海货物<br />都乘上翼速之翼</h2>
          <p>
            翼速国际物流成立于2016年，总部位于上海，在南通、广州、日本设有分支机构。专注于服务中国出口企业的国际物流需求，尤其在<strong>AI机器人出海</strong>和<strong>传统外贸出海</strong>领域积累了丰富的行业经验。
          </p>
          <p>
            我们自建或整合了覆盖40+个国家的物流网络，提供跨境直邮、国际快递、仓配一体、港到港干线运输等全链路服务。截至2026年，已服务500+企业客户，年处理票件量突破百万单。
          </p>
          <p>翼速的核心使命：<strong>让中国好产品更便捷地走向全球。</strong></p>
        </div>
        <div class="about-visual">
          <div class="about-stats-card">
            <div class="asn"><CountUp :target="8" />年</div>
            <div class="asl">行业深耕</div>
          </div>
          <div class="about-stats-card">
            <div class="asn"><CountUp :target="500" />+</div>
            <div class="asl">企业客户</div>
          </div>
          <div class="about-stats-card">
            <div class="asn"><CountUp :target="40" />+</div>
            <div class="asl">覆盖国家</div>
          </div>
          <div class="about-stats-card">
            <div class="asn">4</div>
            <div class="asl">战略布局城市</div>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import CountUp from './CountUp.vue'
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

.about-intro-wrap {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 48px;
  align-items: center;
}

.about-text .section-badge {
  display: inline-block;
  background: rgba(255, 107, 0, 0.1);
  color: var(--primary, #ff6b00);
  padding: 4px 14px;
  border-radius: 20px;
  font-size: 13px;
  font-weight: 500;
  margin-bottom: 12px;
}

.about-text .section-title {
  font-size: 28px;
  font-weight: 700;
  color: var(--text-primary, #fff);
  margin: 0 0 20px;
  line-height: 1.3;
}

.about-text p {
  color: var(--text-secondary, #a0a0a0);
  font-size: 15px;
  line-height: 1.8;
  margin: 0 0 16px;
}

.about-text strong {
  color: var(--text-primary, #fff);
}

.about-visual {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 20px;
}

.about-stats-card {
  background-color: var(--bg-card, #1a1a1a);
  border: 1px solid var(--border-color, #333);
  border-radius: var(--radius-md, 8px);
  padding: 28px;
  text-align: center;
  transition: all 0.3s ease;
}

.about-stats-card:hover {
  border-color: var(--primary, #ff6b00);
}

.asn {
  font-size: 32px;
  font-weight: 800;
  color: var(--primary, #ff6b00);
  margin-bottom: 4px;
}

.asl {
  color: var(--text-secondary, #a0a0a0);
  font-size: 14px;
}

@media (max-width: 900px) {
  .about-intro-wrap {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 480px) {
  .container {
    padding: 0 16px;
  }

  .about-text .section-title {
    font-size: 24px;
  }

  .about-text p {
    font-size: 14px;
  }

  .about-visual {
    grid-template-columns: 1fr 1fr;
    gap: 12px;
  }

  .about-stats-card {
    padding: 20px;
  }

  .asn {
    font-size: 24px;
  }
}
</style>
