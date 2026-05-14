<template>
  <button
    v-show="visible"
    class="back-top"
    @click="scrollToTop"
    aria-label="回到顶部"
  >
    ↑
  </button>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'

const visible = ref(false)

function onScroll() {
  visible.value = window.scrollY > 400
}

function scrollToTop() {
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

onMounted(() => {
  window.addEventListener('scroll', onScroll, { passive: true })
})

onUnmounted(() => {
  window.removeEventListener('scroll', onScroll)
})
</script>

<style scoped>
.back-top {
  position: fixed;
  right: 24px;
  bottom: 24px;
  z-index: 998;
  width: 44px;
  height: 44px;
  border-radius: 50%;
  border: none;
  background: white;
  color: #1D4ED8;
  font-size: 18px;
  font-weight: 700;
  cursor: pointer;
  box-shadow: 0 4px 16px rgba(0,0,0,.12);
  transition: all 0.25s;
  display: flex;
  align-items: center;
  justify-content: center;
}
.back-top:hover {
  transform: translateY(-3px);
  box-shadow: 0 8px 24px rgba(0,0,0,.16);
}
@media (max-width: 640px) {
  .back-top { right: 12px; bottom: 12px; }
}
</style>
