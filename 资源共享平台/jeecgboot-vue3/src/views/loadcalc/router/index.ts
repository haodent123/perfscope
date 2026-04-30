import { createRouter, createWebHistory } from 'vue-router'
import { useCalculationStore } from '@/stores/calculation'

const routes = [
  { path: '/', name: 'Start', component: () => import('@/views/StartView.vue') },
  { path: '/history', name: 'History', component: () => import('@/views/HistoryView.vue') },
  { path: '/cargo', name: 'CargoDimensions', component: () => import('@/views/CargoDimensionsView.vue') },
  {
    path: '/loading',
    name: 'Loading',
    component: () => import('@/views/LoadingView.vue'),
    beforeEnter: (_to: any, _from: any, next: any) => {
      const store = useCalculationStore()
      if (store.currentCalculationId && store.cargoCount > 0) next()
      else next('/')
    },
  },
  {
    path: '/pallets',
    name: 'Pallets',
    component: () => import('@/views/PalletsView.vue'),
    beforeEnter: (_to: any, _from: any, next: any) => {
      const store = useCalculationStore()
      store.loadingMode === 'ON_PALLETS' ? next() : next('/equipment')
    },
  },
  { path: '/equipment', name: 'Equipment', component: () => import('@/views/EquipmentView.vue') },
  {
    path: '/packing',
    name: 'Packing',
    component: () => import('@/views/PackingView.vue'),
    beforeEnter: (_to: any, _from: any, next: any) => {
      const store = useCalculationStore()
      if (store.equipmentCount > 0) next()
      else next('/equipment')
    },
  },
  {
    path: '/result',
    name: 'Result',
    component: () => import('@/views/ResultView.vue'),
    beforeEnter: (_to: any, _from: any, next: any) => {
      const store = useCalculationStore()
      if (store.hasResult) next()
      else next('/packing')
    },
  },
  {
    path: '/price',
    name: 'CalculatePrice',
    component: () => import('@/views/CalculatePriceView.vue'),
    beforeEnter: (_to: any, _from: any, next: any) => {
      const store = useCalculationStore()
      if (store.hasResult) next()
      else next('/result')
    },
  },
  {
    path: '/share/:token',
    name: 'Share',
    component: () => import('@/views/ShareView.vue'),
  },
]

export const router = createRouter({
  history: createWebHistory('/loadcalc'),
  routes,
})
