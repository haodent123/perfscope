<template>
  <SolutionDetail
    badge="跨境电商"
    title-html="跨境电商供应链<br>一体化解决方案"
    desc="覆盖亚马逊、速卖通、独立站等主流平台，提供FBA头程、海外仓、退货处理全套服务。"
    :service-cards="serviceCards"
    :cta-buttons="ctaButtons"
  />
</template>

<script setup lang="ts">
import SolutionDetail from './SolutionDetail.vue'

const serviceCards = [
  { icon: '🛒', title: 'FBA头程', desc: '专业FBA头程服务，准时进仓，避免违规' },
  { icon: '📦', title: '海外仓', desc: '日/美/欧多仓，缩短配送时效，提升好评率' },
  { icon: '↩️', title: '退货处理', desc: '海外退货收集、检验、返修、销毁一站处理' },
  { icon: '📊', title: '数据看板', desc: '实时库存、订单、物流状态全程可视化' },
]

const ctaButtons = [
  { label: '了解更多', link: '/about?tab=contact', preset: 'primary' },
]
</script>
