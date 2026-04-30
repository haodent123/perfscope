import type { AppRouteModule } from '/@/router/types';
import { LAYOUT } from '/@/router/constant';

const loadcalc: AppRouteModule = {
  path: '/loadcalc',
  name: 'LoadCalc',
  component: LAYOUT,
  redirect: '/loadcalc/start',
  meta: {
    orderNo: 3000,
    icon: 'ion:cube-outline',
    title: '装载计算',
  },
  children: [
    {
      path: 'start',
      name: 'LoadCalcStart',
      component: () => import('/@/views/loadcalc/views/StartView.vue'),
      meta: { title: '开始', ignoreKeepAlive: true },
    },
    {
      path: 'cargo',
      name: 'LoadCalcCargo',
      component: () => import('/@/views/loadcalc/views/CargoDimensionsView.vue'),
      meta: { title: '货物', ignoreKeepAlive: true },
    },
    {
      path: 'equipment',
      name: 'LoadCalcEquipment',
      component: () => import('/@/views/loadcalc/views/EquipmentView.vue'),
      meta: { title: '设备', ignoreKeepAlive: true },
    },
    {
      path: 'loading',
      name: 'LoadCalcLoading',
      component: () => import('/@/views/loadcalc/views/LoadingView.vue'),
      meta: { title: '装载', ignoreKeepAlive: true },
    },
    {
      path: 'pallets',
      name: 'LoadCalcPallets',
      component: () => import('/@/views/loadcalc/views/PalletsView.vue'),
      meta: { title: '托盘', ignoreKeepAlive: true },
    },
    {
      path: 'packing',
      name: 'LoadCalcPacking',
      component: () => import('/@/views/loadcalc/views/PackingView.vue'),
      meta: { title: '装箱', ignoreKeepAlive: true },
    },
    {
      path: 'result',
      name: 'LoadCalcResult',
      component: () => import('/@/views/loadcalc/views/ResultView.vue'),
      meta: { title: '结果', ignoreKeepAlive: true },
    },
    {
      path: 'price',
      name: 'LoadCalcPrice',
      component: () => import('/@/views/loadcalc/views/CalculatePriceView.vue'),
      meta: { title: '报价', ignoreKeepAlive: true },
    },
    {
      path: 'history',
      name: 'LoadCalcHistory',
      component: () => import('/@/views/loadcalc/views/HistoryView.vue'),
      meta: { title: '历史', ignoreKeepAlive: true },
    },
    {
      path: 'share/:token',
      name: 'LoadCalcShare',
      component: () => import('/@/views/loadcalc/views/ShareView.vue'),
      meta: { title: '分享', hideMenu: true, ignoreKeepAlive: true },
    },
  ],
};

export default loadcalc;
