<template>
  <SolutionDetail
    badge="家具运输"
    title-html="家具出口运输<br>专属物流方案"
    desc="家具品类体积大、易损、安装复杂，翼速提供从国内工厂到海外买家的专业家具物流服务。"
    :service-cards="serviceCards"
    :cta-buttons="ctaButtons"
  />
</template>

<script setup lang="ts">
import SolutionDetail from './SolutionDetail.vue'

const serviceCards = [
  { icon: '📐', title: '超大件专运', desc: '沙发、床架、衣柜等大件，专业打包防损' },
  { icon: '🔒', title: '保险服务', desc: '货物全险，高价值家具有保障' },
  { icon: '🚚', title: '到门配送', desc: '送货上门+楼层配送，可预约配送时间' },
  { icon: '🔧', title: '安装协助', desc: '部分市场提供开箱检验+安装辅助服务' },
]

const ctaButtons = [
  { label: '获取家具运输报价', link: '/about?tab=contact', preset: 'primary' },
]
</script>
