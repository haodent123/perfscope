import type { AppRouteModule } from '/@/router/types';
import { LAYOUT } from '/@/router/constant';

const freight: AppRouteModule = {
  path: '/freight',
  name: 'Freight',
  component: LAYOUT,
  redirect: '/freight/data/index',
  meta: {
    orderNo: 200,
    icon: 'ant-design:dollar-outlined',
    title: '运价管理',
  },
  children: [
    {
      path: 'customer',
      name: 'FreightCustomer',
      component: () => import('/@/views/freight/customer/CustomerManage.vue'),
      meta: { title: '客户档案', icon: 'ant-design:user-outlined' },
    },
    {
      path: 'data/index',
      name: 'FreightIndexManage',
      component: () => import('/@/views/freight/data/IndexManage.vue'),
      meta: { title: '指数管理', icon: 'ant-design:database-outlined' },
    },
    {
      path: 'data/quote',
      name: 'FreightQuoteHistory',
      component: () => import('/@/views/freight/data/QuoteHistory.vue'),
      meta: { title: '历史报价', icon: 'ant-design:file-text-outlined' },
    },
    {
      path: 'data/collection',
      name: 'FreightCollectionConfig',
      component: () => import('/@/views/freight/data/CollectionConfig.vue'),
      meta: { title: '采集配置', icon: 'ant-design:setting-outlined' },
    },
    {
      path: 'analysis/trend',
      name: 'FreightTrendAnalysis',
      component: () => import('/@/views/freight/analysis/TrendAnalysis.vue'),
      meta: { title: '分析看板', icon: 'ant-design:line-chart-outlined' },
    },
    {
      path: 'forecast/route',
      name: 'FreightRouteForecast',
      component: () => import('/@/views/freight/forecast/RouteForecast.vue'),
      meta: { title: '价格预测', icon: 'ant-design:rise-outlined' },
    },
    {
      path: 'strategy',
      name: 'FreightCustomerStrategy',
      component: () => import('/@/views/freight/strategy/CustomerStrategy.vue'),
      meta: { title: '客户策略', icon: 'ant-design:team-outlined' },
    },
    {
      path: 'calculator/price',
      name: 'FreightPriceCalculator',
      component: () => import('/@/views/freight/calculator/PriceCalculator.vue'),
      meta: { title: '报价测算', icon: 'ant-design:calculator-outlined' },
    },
  ],
};

export default freight;
