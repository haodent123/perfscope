<template>
  <header class="header" :class="{ scrolled: hasShadow }">
    <div class="container header-inner">
      <!-- Logo -->
      <RouterLink to="/home" class="logo" @click.prevent="navigateTo('home')">
        <div class="logo-icon">
          <svg width="40" height="40" viewBox="0 0 40 40" fill="none">
            <path d="M20 2L36 11V29L20 38L4 29V11L20 2Z" fill="url(#logoGrad)"/>
            <path d="M12 18L20 13L28 18L20 23L12 18Z" fill="white" opacity="0.9"/>
            <path d="M20 23V31M12 18L12 26M28 18L28 26" stroke="white" stroke-width="1.5" stroke-linecap="round"/>
            <defs>
              <linearGradient id="logoGrad" x1="4" y1="2" x2="36" y2="38" gradientUnits="userSpaceOnUse">
                <stop stop-color="#1E40AF"/>
                <stop offset="1" stop-color="#0EA5E9"/>
              </linearGradient>
            </defs>
          </svg>
        </div>
        <div class="logo-text">
          <span class="logo-cn">翼速国际物流</span>
          <span class="logo-en">YISU GLOBAL LOGISTICS</span>
        </div>
      </RouterLink>

      <!-- Main Nav -->
      <nav class="main-nav" :class="{ 'mobile-open': mobileOpen }">
        <ul class="nav-list">
          <li class="nav-item" :class="{ active: isActive('home') }">
            <RouterLink to="/home">首页</RouterLink>
          </li>
          <li class="nav-item has-dropdown" :class="{ active: isActive('services') }">
            <a href="#" @click.prevent>产品服务 <span class="arrow">▾</span></a>
            <div class="dropdown">
              <div class="dropdown-col">
                <div class="dropdown-title">企业服务</div>
                <RouterLink to="/services?tab=enterprise">跨境直邮</RouterLink>
                <RouterLink to="/services?tab=enterprise">国际快递</RouterLink>
                <RouterLink to="/services?tab=enterprise">仓配一体</RouterLink>
                <RouterLink to="/services?tab=enterprise">前置云仓</RouterLink>
                <RouterLink to="/services?tab=enterprise">港到港干线运输</RouterLink>
                <RouterLink to="/services?tab=enterprise">全域一站式方案</RouterLink>
              </div>
              <div class="dropdown-col">
                <div class="dropdown-title">个人服务</div>
                <RouterLink to="/services?tab=personal">寄快递</RouterLink>
                <RouterLink to="/services?tab=personal">寄重物</RouterLink>
              </div>
            </div>
          </li>
          <li class="nav-item has-dropdown" :class="{ active: isActive('solutions') }">
            <a href="#" @click.prevent>解决方案 <span class="arrow">▾</span></a>
            <div class="dropdown">
              <div class="dropdown-col">
                <div class="dropdown-title">出海方向</div>
                <RouterLink to="/solutions?tab=ai">AI机器人出海</RouterLink>
                <RouterLink to="/solutions?tab=trade">传统外贸出海</RouterLink>
                <RouterLink to="/solutions?tab=furniture">家具运输</RouterLink>
              </div>
              <div class="dropdown-col">
                <div class="dropdown-title">供应链服务</div>
                <RouterLink to="/solutions">跨境电商供应链</RouterLink>
                <RouterLink to="/solutions">海外仓储方案</RouterLink>
              </div>
            </div>
          </li>
          <li class="nav-item has-dropdown" :class="{ active: isActive('support') }">
            <a href="#" @click.prevent>服务与支持 <span class="arrow">▾</span></a>
            <div class="dropdown">
              <div class="dropdown-col">
                <div class="dropdown-title">寄件服务</div>
                <a href="http://www.yisujiyun.com/user.php" target="_blank">集运下单</a>
                <a href="http://www.geswl.com:8086/user/login" target="_blank">直邮批量下单</a>
                <RouterLink to="/support">快递下单</RouterLink>
                <RouterLink to="/support">干线下单</RouterLink>
                <RouterLink to="/support">资料下载</RouterLink>
              </div>
              <div class="dropdown-col">
                <div class="dropdown-title">查询服务</div>
                <RouterLink to="/support?tab=track">运单查询</RouterLink>
                <RouterLink to="/support">服务范围查询</RouterLink>
                <RouterLink to="/support">通关指南</RouterLink>
                <RouterLink to="/support?tab=faq">常见问题解答</RouterLink>
              </div>
              <div class="dropdown-col">
                <div class="dropdown-title">商家服务</div>
                <RouterLink to="/support">电子合同签约</RouterLink>
                <RouterLink to="/support">物流合作</RouterLink>
                <RouterLink to="/support">账号申请</RouterLink>
              </div>
            </div>
          </li>
          <li class="nav-item has-dropdown" :class="{ active: isActive('about') }">
            <a href="#" @click.prevent>关于我们 <span class="arrow">▾</span></a>
            <div class="dropdown">
              <div class="dropdown-col">
                <RouterLink to="/about?tab=intro">公司简介</RouterLink>
                <RouterLink to="/about?tab=history">发展历程</RouterLink>
                <RouterLink to="/about?tab=news">公司动态</RouterLink>
                <RouterLink to="/about">视频中心</RouterLink>
              </div>
              <div class="dropdown-col">
                <RouterLink to="/about?tab=contact">联系我们</RouterLink>
                <RouterLink to="/about?tab=jobs">招贤纳士</RouterLink>
              </div>
            </div>
          </li>
        </ul>
      </nav>

      <!-- CTA Buttons -->
      <div class="header-cta">
        <RouterLink to="/support?tab=track" class="btn btn-ghost">运单查询</RouterLink>
        <RouterLink to="/about?tab=contact" class="btn btn-primary">立即咨询</RouterLink>
      </div>

      <!-- Mobile Toggle -->
      <button class="mobile-toggle" :class="{ open: mobileOpen }" @click="mobileOpen = !mobileOpen" aria-label="菜单">
        <span></span><span></span><span></span>
      </button>
    </div>
  </header>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()
const hasShadow = ref(false)
const mobileOpen = ref(false)

function isActive(name: string) {
  return route.name === name || route.path.startsWith('/' + name)
}

function navigateTo(name: string) {
  router.push({ name })
}

function onScroll() {
  hasShadow.value = window.scrollY > 20
}

function onKeyDown(e: KeyboardEvent) {
  if (e.key === 'Escape') mobileOpen.value = false
}

function onClickOutside(e: MouseEvent) {
  const header = document.querySelector('.header')
  if (header && !header.contains(e.target as Node)) {
    mobileOpen.value = false
  }
}

onMounted(() => {
  window.addEventListener('scroll', onScroll, { passive: true })
  window.addEventListener('keydown', onKeyDown)
  document.addEventListener('click', onClickOutside)
})

onUnmounted(() => {
  window.removeEventListener('scroll', onScroll)
  window.removeEventListener('keydown', onKeyDown)
  document.removeEventListener('click', onClickOutside)
})
</script>

<style scoped>
.header {
  position: sticky;
  top: 0;
  z-index: 1000;
  height: 68px;
  background: rgba(255,255,255,.97);
  backdrop-filter: blur(20px);
  border-bottom: 1px solid var(--border-light, #F1F5F9);
  transition: box-shadow 0.25s;
}
.header.scrolled {
  box-shadow: 0 4px 16px rgba(0,0,0,.10), 0 2px 6px rgba(0,0,0,.06);
}
.container {
  max-width: 1240px;
  margin: 0 auto;
  padding: 0 24px;
}
.header-inner {
  height: 100%;
  display: flex;
  align-items: center;
  gap: 32px;
}

/* Logo */
.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  text-decoration: none;
  flex-shrink: 0;
}
.logo-icon { display: flex; align-items: center; }
.logo-text {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}
.logo-cn {
  font-size: 1.05rem;
  font-weight: 800;
  color: #0F172A;
  letter-spacing: 0.05em;
}
.logo-en {
  font-size: 0.6rem;
  font-family: 'Inter', sans-serif;
  color: #94A3B8;
  letter-spacing: 0.12em;
  font-weight: 600;
  text-transform: uppercase;
}

/* Main Nav */
.main-nav {
  flex: 1;
  display: flex;
  justify-content: center;
}
.nav-list {
  display: flex;
  align-items: center;
  gap: 2px;
  list-style: none;
  margin: 0;
  padding: 0;
}
.nav-item > a, .nav-item > :deep(.router-link-active), .nav-item > :deep(.router-link-exact-active) {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 0 14px;
  height: 68px;
  font-size: 0.92rem;
  font-weight: 500;
  color: #0F172A;
  transition: all 0.25s;
  position: relative;
  text-decoration: none;
}
.nav-item > a::after {
  content: '';
  position: absolute;
  bottom: 0;
  left: 14px;
  right: 14px;
  height: 2px;
  background: #1D4ED8;
  transform: scaleX(0);
  transition: transform 0.25s;
  border-radius: 2px;
}
.nav-item:hover > a, .nav-item.active > a {
  color: #1D4ED8;
}
.nav-item:hover > a::after, .nav-item.active > a::after {
  transform: scaleX(1);
}
.arrow { font-size: 0.7rem; transition: transform 0.25s; }
.nav-item:hover .arrow { transform: rotate(180deg); }

/* Dropdown */
.dropdown {
  position: absolute;
  top: calc(36px + 68px);
  left: 50%;
  transform: translateX(-50%) translateY(-8px);
  min-width: 600px;
  background: white;
  border: 1px solid #E2E8F0;
  border-radius: 12px;
  box-shadow: 0 20px 60px rgba(0,0,0,.16);
  padding: 24px 28px;
  display: flex;
  gap: 40px;
  opacity: 0;
  visibility: hidden;
  transition: all 0.25s;
  z-index: 100;
}
.nav-item.has-dropdown { position: static; }
.nav-item:hover .dropdown {
  opacity: 1;
  visibility: visible;
  transform: translateX(-50%) translateY(0);
}
.dropdown-col { display: flex; flex-direction: column; gap: 4px; min-width: 140px; }
.dropdown-title {
  font-size: 0.75rem;
  font-weight: 700;
  color: #94A3B8;
  text-transform: uppercase;
  letter-spacing: 0.1em;
  padding-bottom: 8px;
  border-bottom: 1px solid #F1F5F9;
  margin-bottom: 4px;
}
.dropdown a, .dropdown :deep(a) {
  padding: 6px 10px;
  border-radius: 6px;
  font-size: 0.9rem;
  color: #475569;
  transition: all 0.25s;
  text-decoration: none;
  display: block;
}
.dropdown a:hover, .dropdown :deep(a:hover) {
  background: #F8FAFC;
  color: #1D4ED8;
  padding-left: 14px;
}

/* Header CTA */
.header-cta {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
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
.btn-ghost {
  background: transparent;
  color: #1D4ED8;
  border-color: #E2E8F0;
}
.btn-ghost:hover {
  background: #F8FAFC;
  border-color: #1D4ED8;
  transform: translateY(-1px);
}

/* Mobile Toggle */
.mobile-toggle {
  display: none;
  flex-direction: column;
  gap: 5px;
  padding: 6px;
  background: none;
  border: none;
  cursor: pointer;
}
.mobile-toggle span {
  display: block;
  width: 22px;
  height: 2px;
  background: #0F172A;
  border-radius: 2px;
  transition: all 0.25s;
}
.mobile-toggle.open span:nth-child(1) { transform: rotate(45deg) translate(5px, 5px); }
.mobile-toggle.open span:nth-child(2) { opacity: 0; }
.mobile-toggle.open span:nth-child(3) { transform: rotate(-45deg) translate(5px, -5px); }

/* Mobile */
@media (max-width: 900px) {
  .main-nav { display: none; }
  .header-cta { display: none; }
  .mobile-toggle { display: flex; }

  .main-nav.mobile-open {
    display: flex !important;
    position: fixed;
    top: 104px;
    left: 0; right: 0; bottom: 0;
    background: rgba(15,23,42,.97);
    backdrop-filter: blur(20px);
    flex-direction: column;
    padding: 24px;
    overflow-y: auto;
    z-index: 999;
    justify-content: flex-start;
  }
  .main-nav.mobile-open .nav-list {
    flex-direction: column;
    align-items: flex-start;
    gap: 0;
    width: 100%;
  }
  .main-nav.mobile-open .nav-item > a {
    height: auto;
    padding: 14px 0;
    color: rgba(255,255,255,.85);
    font-size: 1.1rem;
    width: 100%;
    border-bottom: 1px solid rgba(255,255,255,.08);
  }
  .main-nav.mobile-open .nav-item > a::after { display: none; }
  .main-nav.mobile-open .dropdown {
    position: static;
    transform: none;
    background: rgba(255,255,255,.06);
    border: none;
    box-shadow: none;
    opacity: 1;
    visibility: visible;
    min-width: 0;
    margin: 8px 0;
    border-radius: 10px;
    padding: 12px 16px;
    flex-direction: column;
    gap: 16px;
  }
  .main-nav.mobile-open .dropdown a, .main-nav.mobile-open .dropdown :deep(a) {
    color: rgba(255,255,255,.7);
  }
  .main-nav.mobile-open .dropdown-title {
    color: rgba(255,255,255,.4);
  }
}
</style>
