import { createRouter, createWebHistory } from 'vue-router'
import OverviewView from '../views/OverviewView.vue'
import InterfaceListView from '../views/InterfaceListView.vue'
import InterfaceDetailView from '../views/InterfaceDetailView.vue'
import TraceDetailView from '../views/TraceDetailView.vue'
import AnalysisView from '../views/AnalysisView.vue'
import ConfigView from '../views/ConfigView.vue'
import AlertsView from '../views/AlertsView.vue'
import LoginView from '../views/LoginView.vue'

const routes = [
  { path: '/login', name: 'Login', component: LoginView, meta: { public: true } },
  { path: '/', name: 'Overview', component: OverviewView },
  { path: '/interfaces', name: 'Interfaces', component: InterfaceListView },
  { path: '/interfaces/:path/traces', name: 'InterfaceTraces', component: InterfaceDetailView, props: true },
  { path: '/traces/:traceId', name: 'TraceDetail', component: TraceDetailView, props: true },
  { path: '/analysis', name: 'Analysis', component: AnalysisView },
  { path: '/config', name: 'Config', component: ConfigView },
  { path: '/alerts', name: 'Alerts', component: AlertsView },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to, _from, next) => {
  const token = localStorage.getItem('accessToken')
  if (to.meta.public) {
    next()
  } else if (!token) {
    next('/login')
  } else {
    next()
  }
})

export default router
