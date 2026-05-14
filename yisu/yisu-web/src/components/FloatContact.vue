<template>
  <div class="float-contact">
    <RouterLink to="/about?tab=contact" class="float-btn">
      <svg width="20" height="20" fill="none" viewBox="0 0 24 24"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z" stroke="currentColor" stroke-width="2" stroke-linecap="round"/></svg>
      <span>在线咨询</span>
    </RouterLink>
    <a href="tel:400XXXXXXX" class="float-btn float-phone">
      <svg width="20" height="20" fill="none" viewBox="0 0 24 24"><path d="M22 16.92v3a2 2 0 0 1-2.18 2 19.79 19.79 0 0 1-8.63-3.07A19.5 19.5 0 0 1 4.69 12.9 19.79 19.79 0 0 1 1.62 4.34 2 2 0 0 1 3.59 2h3a2 2 0 0 1 2 1.72c.127.96.361 1.903.7 2.81a2 2 0 0 1-.45 2.11L7.91 9.91a16 16 0 0 0 6.18 6.18l.91-.91a2 2 0 0 1 2.11-.45c.907.339 1.85.573 2.81.7A2 2 0 0 1 22 16.92z" stroke="currentColor" stroke-width="2" stroke-linecap="round"/></svg>
      <span>电话咨询</span>
    </a>
  </div>
</template>

<script setup lang="ts">
import { RouterLink } from 'vue-router'
</script>

<style scoped>
.float-contact {
  position: fixed;
  right: 24px;
  bottom: 80px;
  z-index: 999;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.float-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 16px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  color: white;
  background: #1D4ED8;
  box-shadow: 0 4px 16px rgba(29,78,216,.3);
  text-decoration: none;
  transition: all 0.25s;
  cursor: pointer;
  border: none;
}
.float-btn:hover {
  background: #1E3A8A;
  transform: translateY(-2px);
}
.float-phone {
  background: #10B981;
  box-shadow: 0 4px 16px rgba(16,185,129,.3);
}
.float-phone:hover {
  background: #059669;
}
@media (max-width: 640px) {
  .float-contact { right: 12px; bottom: 60px; }
  .float-btn span { display: none; }
  .float-btn { padding: 10px; border-radius: 50%; }
}
</style>
