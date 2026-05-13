import { createRouter, createWebHistory } from 'vue-router'
import AppLayout from '@/layouts/AppLayout.vue'

const router = createRouter({
  history: createWebHistory(),
  scrollBehavior() {
    return { top: 0 }
  },
  routes: [
    {
      path: '/',
      component: AppLayout,
      children: [
        { path: '', redirect: '/home' },
        {
          path: 'home',
          name: 'Home',
          component: () => import('@/views/HomeView.vue'),
        },
        {
          path: 'services',
          name: 'Services',
          component: () => import('@/views/ServicesView.vue'),
        },
        {
          path: 'solutions',
          name: 'Solutions',
          component: () => import('@/views/SolutionsView.vue'),
        },
        {
          path: 'support',
          name: 'Support',
          component: () => import('@/views/SupportView.vue'),
        },
        {
          path: 'about',
          name: 'About',
          component: () => import('@/views/AboutView.vue'),
        },
      ],
    },
  ],
})

export default router
