<template>
  <div class="service-card" :class="{ featured: data.featured }">
    <div v-if="data.featured" class="service-badge-tag">推荐</div>
    <div class="service-icon" v-html="data.icon"></div>
    <h3>{{ data.title }}</h3>
    <p>{{ data.description }}</p>
    <div class="service-tags">
      <span v-for="tag in data.tags" :key="tag">{{ tag }}</span>
    </div>
    <span class="service-arrow">→</span>
  </div>
</template>

<script setup lang="ts">
export interface ServiceCardData {
  icon: string
  title: string
  description: string
  tags: string[]
  featured?: boolean
}

defineProps<{
  data: ServiceCardData
}>()
</script>

<style scoped>
.service-card {
  position: relative;
  background-color: var(--bg-card, #1a1a1a);
  border: 1px solid var(--border-color, #333);
  border-radius: var(--radius-md, 8px);
  padding: 28px;
  cursor: pointer;
  transition: all 0.3s ease;
  overflow: hidden;
}

.service-card:hover {
  transform: translateY(-4px);
  border-color: var(--primary, #ff6b00);
  box-shadow: var(--shadow-lg, 0 8px 24px rgba(0, 0, 0, 0.4));
}

.service-card.featured {
  border-color: var(--primary, #ff6b00);
}

.service-badge-tag {
  position: absolute;
  top: 12px;
  right: 12px;
  background: var(--primary, #ff6b00);
  color: #fff;
  font-size: 12px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: var(--radius-sm, 4px);
}

.service-icon {
  color: var(--primary, #ff6b00);
  margin-bottom: 16px;
}

.service-card h3 {
  color: var(--text-primary, #fff);
  font-size: 18px;
  font-weight: 600;
  margin: 0 0 10px;
}

.service-card p {
  color: var(--text-secondary, #a0a0a0);
  font-size: 14px;
  line-height: 1.6;
  margin: 0 0 16px;
}

.service-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.service-tags span {
  font-size: 12px;
  color: var(--text-secondary, #a0a0a0);
  background-color: var(--bg-hover, #2a2a2a);
  padding: 4px 10px;
  border-radius: var(--radius-sm, 4px);
}

.service-arrow {
  position: absolute;
  bottom: 20px;
  right: 20px;
  color: var(--primary, #ff6b00);
  font-size: 20px;
  opacity: 0;
  transition: opacity 0.3s;
}

.service-card:hover .service-arrow {
  opacity: 1;
}
</style>
