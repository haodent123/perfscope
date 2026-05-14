<template>
  <div class="topbar">
    <div class="container topbar-inner">
      <div class="topbar-left">
        <span class="topbar-item">📞 400-XXX-XXXX</span>
        <span class="topbar-sep">|</span>
        <a href="#" class="topbar-item">中文</a>
        <span class="topbar-sep">|</span>
        <a href="#" class="topbar-item">English</a>
      </div>
      <div class="topbar-right">
        <RouterLink to="/about?tab=contact" class="topbar-item">联系我们</RouterLink>
        <span class="topbar-sep">|</span>
        <a href="http://www.yisujiyun.com/user.php" target="_blank" class="topbar-item">集运下单</a>
        <span class="topbar-sep">|</span>
        <a href="http://www.geswl.com:8086/user/login" target="_blank" class="topbar-item topbar-login">客户登录</a>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { RouterLink } from 'vue-router'
</script>

<style scoped>
.topbar {
  height: 36px;
  background: #0F172A;
  color: rgba(255,255,255,.75);
  font-size: 0.82rem;
}
.topbar-inner {
  max-width: 1240px;
  margin: 0 auto;
  padding: 0 24px;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.topbar-item {
  color: rgba(255,255,255,.75);
  text-decoration: none;
  transition: color 0.25s;
}
.topbar-item:hover { color: #0EA5E9; }
.topbar-sep { margin: 0 10px; opacity: .3; }
.topbar-login {
  background: #1D4ED8;
  color: white;
  padding: 3px 12px;
  border-radius: 4px;
  font-size: 0.8rem;
}
.topbar-login:hover { background: #3B82F6; }

@media (max-width: 640px) {
  .topbar-left { display: none; }
  .topbar-inner { justify-content: flex-end; }
}
</style>
