<template>
  <header class="app-header" :class="{ 'has-shadow': hasShadow }">
    <div class="header-inner">
      <RouterLink to="/home" class="logo">
        翼速国际物流
      </RouterLink>

      <nav class="desktop-nav">
        <ul class="nav-list">
          <li
            v-for="item in menuStore.tree"
            :key="item.id"
            class="nav-item"
            :class="{ 'has-children': item.children && item.children.length }"
            @mouseenter="openDropdown(item.id)"
            @mouseleave="closeDropdown(item.id)"
          >
            <RouterLink
              v-if="item.path && !item.url"
              :to="item.path"
              class="nav-link"
              active-class="active"
            >
              {{ item.label }}
            </RouterLink>
            <a
              v-else-if="item.url"
              :href="item.url"
              target="_blank"
              rel="noopener"
              class="nav-link"
            >
              {{ item.label }}
            </a>
            <span v-else class="nav-link">{{ item.label }}</span>

            <ul
              v-if="item.children && item.children.length"
              v-show="dropdownOpen[item.id]"
              class="dropdown"
            >
              <li v-for="child in item.children" :key="child.id" class="dropdown-item">
                <RouterLink
                  v-if="child.path && !child.url"
                  :to="child.path"
                  class="dropdown-link"
                  active-class="active"
                >
                  {{ child.label }}
                </RouterLink>
                <a
                  v-else-if="child.url"
                  :href="child.url"
                  target="_blank"
                  rel="noopener"
                  class="dropdown-link"
                >
                  {{ child.label }}
                </a>
                <span v-else class="dropdown-link">{{ child.label }}</span>
              </li>
            </ul>
          </li>
        </ul>
      </nav>

      <div class="header-cta">
        <YButton preset="primary" tag="a" href="#contact">
          立即咨询
        </YButton>
      </div>

      <button
        class="mobile-toggle"
        aria-label="菜单"
        @click="mobileOpen = !mobileOpen"
      >
        <span class="hamburger" :class="{ open: mobileOpen }" />
      </button>
    </div>

    <transition name="mobile-fade">
      <div v-show="mobileOpen" class="mobile-overlay" @click="onOverlayClick">
        <div class="mobile-menu" @click.stop>
          <ul class="mobile-nav-list">
            <li v-for="item in menuStore.tree" :key="item.id" class="mobile-nav-item">
              <RouterLink
                v-if="item.path && !item.url"
                :to="item.path"
                class="mobile-nav-link"
                active-class="active"
                @click="mobileOpen = false"
              >
                {{ item.label }}
              </RouterLink>
              <a
                v-else-if="item.url"
                :href="item.url"
                target="_blank"
                rel="noopener"
                class="mobile-nav-link"
                @click="mobileOpen = false"
              >
                {{ item.label }}
              </a>
              <span v-else class="mobile-nav-link">{{ item.label }}</span>

              <ul v-if="item.children && item.children.length" class="mobile-subnav">
                <li v-for="child in item.children" :key="child.id" class="mobile-subnav-item">
                  <RouterLink
                    v-if="child.path && !child.url"
                    :to="child.path"
                    class="mobile-subnav-link"
                    active-class="active"
                    @click="mobileOpen = false"
                  >
                    {{ child.label }}
                  </RouterLink>
                  <a
                    v-else-if="child.url"
                    :href="child.url"
                    target="_blank"
                    rel="noopener"
                    class="mobile-subnav-link"
                    @click="mobileOpen = false"
                  >
                    {{ child.label }}
                  </a>
                  <span v-else class="mobile-subnav-link">{{ child.label }}</span>
                </li>
              </ul>
            </li>
          </ul>
        </div>
      </div>
    </transition>
  </header>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted, watch } from 'vue'
import { useMenuStore } from '@/stores/menu'
import YButton from '@/components/YButton.vue'

const menuStore = useMenuStore()
const hasShadow = ref(false)
const mobileOpen = ref(false)
const dropdownOpen = ref<Record<string | number, boolean>>({})

function onScroll() {
  hasShadow.value = window.scrollY > 10
}

function openDropdown(id: string | number) {
  dropdownOpen.value[id] = true
}

function closeDropdown(id: string | number) {
  dropdownOpen.value[id] = false
}

function onOverlayClick() {
  mobileOpen.value = false
}

function onKeyDown(e: KeyboardEvent) {
  if (e.key === 'Escape' && mobileOpen.value) {
    mobileOpen.value = false
  }
}

watch(mobileOpen, (open) => {
  if (open) {
    document.body.style.overflow = 'hidden'
  } else {
    document.body.style.overflow = ''
  }
})

onMounted(() => {
  window.addEventListener('scroll', onScroll, { passive: true })
  window.addEventListener('keydown', onKeyDown)
})

onUnmounted(() => {
  window.removeEventListener('scroll', onScroll)
  window.removeEventListener('keydown', onKeyDown)
  document.body.style.overflow = ''
})
</script>

<style scoped>
.app-header {
  position: sticky;
  top: 0;
  z-index: 100;
  background-color: var(--bg-dark, #0a0a0a);
  border-bottom: 1px solid var(--border-color, #333);
  transition: box-shadow 0.3s ease;
}

.app-header.has-shadow {
  box-shadow: var(--shadow-md, 0 4px 12px rgba(0, 0, 0, 0.3));
}

.header-inner {
  max-width: 1280px;
  margin: 0 auto;
  padding: 0 24px;
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.logo {
  font-size: 20px;
  font-weight: 700;
  color: var(--primary, #ff6b00);
  text-decoration: none;
  white-space: nowrap;
}

.desktop-nav {
  display: flex;
}

.nav-list {
  display: flex;
  gap: 32px;
  list-style: none;
  margin: 0;
  padding: 0;
}

.nav-item {
  position: relative;
}

.nav-link {
  display: block;
  padding: 20px 0;
  color: var(--text-primary, #fff);
  text-decoration: none;
  font-size: 14px;
  font-weight: 500;
  transition: color 0.2s;
}

.nav-link:hover,
.nav-link.active {
  color: var(--primary, #ff6b00);
}

.dropdown {
  position: absolute;
  top: 100%;
  left: 0;
  min-width: 180px;
  background-color: var(--bg-card, #1a1a1a);
  border: 1px solid var(--border-color, #333);
  border-radius: var(--radius-md, 8px);
  box-shadow: var(--shadow-lg, 0 8px 24px rgba(0, 0, 0, 0.4));
  list-style: none;
  margin: 4px 0 0;
  padding: 8px 0;
}

.dropdown-item {
  padding: 0;
}

.dropdown-link {
  display: block;
  padding: 8px 16px;
  color: var(--text-primary, #fff);
  text-decoration: none;
  font-size: 14px;
  transition: background-color 0.2s;
  white-space: nowrap;
}

.dropdown-link:hover,
.dropdown-link.active {
  background-color: var(--bg-hover, #2a2a2a);
  color: var(--primary, #ff6b00);
}

.mobile-toggle {
  display: none;
  background: none;
  border: none;
  cursor: pointer;
  padding: 8px;
}

.hamburger {
  display: block;
  width: 24px;
  height: 2px;
  background-color: var(--text-primary, #fff);
  position: relative;
  transition: background-color 0.2s;
}

.hamburger::before,
.hamburger::after {
  content: '';
  position: absolute;
  left: 0;
  width: 24px;
  height: 2px;
  background-color: var(--text-primary, #fff);
  transition: transform 0.2s;
}

.hamburger::before {
  top: -7px;
}

.hamburger::after {
  top: 7px;
}

.hamburger.open {
  background-color: transparent;
}

.hamburger.open::before {
  transform: translateY(7px) rotate(45deg);
}

.hamburger.open::after {
  transform: translateY(-7px) rotate(-45deg);
}

.mobile-overlay {
  display: none;
  position: fixed;
  inset: 64px 0 0 0;
  background: rgba(0, 0, 0, 0.6);
  z-index: 99;
  overflow-y: auto;
}

.mobile-menu {
  background-color: var(--bg-card, #1a1a1a);
  border-top: 1px solid var(--border-color, #333);
  padding: 16px 0;
}

.mobile-nav-list {
  list-style: none;
  margin: 0;
  padding: 8px 24px;
}

.mobile-nav-item {
  padding: 8px 0;
  border-bottom: 1px solid rgba(255, 255, 255, 0.05);
}

.mobile-nav-item:last-child {
  border-bottom: none;
}

.mobile-nav-link {
  display: block;
  color: var(--text-primary, #fff);
  text-decoration: none;
  font-size: 16px;
  font-weight: 500;
  padding: 8px 0;
}

.mobile-nav-link.active {
  color: var(--primary, #ff6b00);
}

.mobile-subnav {
  list-style: none;
  margin: 4px 0 0 16px;
  padding: 0;
}

.mobile-subnav-item {
  padding: 4px 0;
}

.mobile-subnav-link {
  display: block;
  color: var(--text-secondary, #a0a0a0);
  text-decoration: none;
  font-size: 14px;
  padding: 4px 0;
}

.mobile-subnav-link.active {
  color: var(--primary, #ff6b00);
}

.mobile-fade-enter-active,
.mobile-fade-leave-active {
  transition: opacity 0.25s ease;
}

.mobile-fade-enter-from,
.mobile-fade-leave-to {
  opacity: 0;
}

@media (max-width: 900px) {
  .desktop-nav,
  .header-cta {
    display: none;
  }

  .mobile-toggle {
    display: block;
  }

  .mobile-overlay {
    display: block;
  }
}
</style>
