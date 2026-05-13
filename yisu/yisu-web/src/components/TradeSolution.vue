<template>
  <SolutionDetail
    badge="传统外贸出海"
    title-html="传统外贸出海<br>一站式物流服务"
    desc="为机械、电子、消费品等传统出口行业提供稳定、高效的国际物流解决方案，降本增效。"
    :service-cards="serviceCards"
    :cta-buttons="ctaButtons"
  />
</template>

<script setup lang="ts">
import SolutionDetail from './SolutionDetail.vue'

const serviceCards = [
  { icon: '🏭', title: '工厂到港口', desc: '内陆运输+拖车+港口操作，全程无忧' },
  { icon: '📄', title: '报关报检', desc: '专业团队处理出口许可证、产地证等全套单证' },
  { icon: '🚢', title: '海运/空运', desc: '优质船东合作，稳定舱位，竞争力运价' },
  { icon: '🏪', title: '目的港服务', desc: '清关、内陆运输、仓储分拨一站配套' },
]

const ctaButtons = [
  { label: '立即咨询', link: '/about?tab=contact', preset: 'primary' },
]
</script>
