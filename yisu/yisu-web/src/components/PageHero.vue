<template>
  <div class="page-hero">
    <div class="container">
      <h1>{{ title }}</h1>
      <p v-if="subtitle">{{ subtitle }}</p>
      <nav class="breadcrumb">
        <RouterLink to="/home">首页</RouterLink>
        <span v-if="breadcrumb"> / {{ breadcrumb }}</span>
      </nav>
    </div>
  </div>
</template>

<script setup lang="ts">
import { RouterLink } from 'vue-router'

defineProps<{
  title: string
  subtitle?: string
  breadcrumb?: string
}>()
</script>

<style scoped>
.page-hero {
  background: linear-gradient(135deg, #0f172a 0%, #1e3a5f 100%);
  padding: 64px 0 56px;
  text-align: center;
}

.page-hero h1 {
  font-size: 36px;
  font-weight: 800;
  color: #fff;
  margin: 0 0 12px;
}

.page-hero p {
  color: rgba(255, 255, 255, 0.75);
  font-size: 16px;
  margin: 0 0 16px;
}

.breadcrumb {
  color: rgba(255, 255, 255, 0.55);
  font-size: 14px;
}

.breadcrumb a {
  color: rgba(255, 255, 255, 0.75);
  text-decoration: none;
}

.breadcrumb a:hover {
  color: var(--primary, #ff6b00);
}

@media (max-width: 768px) {
  .page-hero {
    padding: 48px 0 40px;
  }

  .page-hero h1 {
    font-size: 28px;
  }

  .page-hero p {
    font-size: 14px;
  }
}

@media (max-width: 480px) {
  .page-hero h1 {
    font-size: 24px;
  }

  .page-hero p {
    font-size: 13px;
  }
}
</style>
