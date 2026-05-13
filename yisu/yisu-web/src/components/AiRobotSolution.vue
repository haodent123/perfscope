<template>
  <SolutionDetail
    badge="AI机器人出海"
    title-html="AI智能硬件出海<br>全链条物流解决方案"
    desc="随着国产AI机器人、无人机、智能设备迎来出海浪潮，翼速深耕这一细分领域，为您消除出海物流壁垒。"
    :pain-points="painPoints"
    :flow-steps="flowSteps"
    :cta-buttons="ctaButtons"
  />
</template>

<script setup lang="ts">
import SolutionDetail from './SolutionDetail.vue'

const painPoints = [
  { icon: '⚠️', title: '超大件运输难', desc: '机器人尺寸大、重量重，普通快递无法揽收' },
  { icon: '⚠️', title: '危品/锂电申报复杂', desc: 'AI硬件含锂电、马达等特殊部件，需专业申报' },
  { icon: '⚠️', title: '精密设备易损', desc: '高精度传感器、机械臂等价值高，运输中需特殊保护' },
  { icon: '⚠️', title: '目的地清关卡关', desc: 'AI硬件涉及技术出口管制，清关文件复杂' },
]

const flowSteps = [
  { num: '01', title: '需求评估', desc: '了解货物规格、目的地、时效、特殊要求' },
  { num: '02', title: '专业打包', desc: '定制木箱+减震包装方案，保护精密设备' },
  { num: '03', title: '合规申报', desc: '专业报关员处理技术性商品出口文件' },
  { num: '04', title: '干线运输', desc: '空运优先通道或大件海运专线' },
  { num: '05', title: '目的地清关', desc: '当地清关代理协助，确保顺利提货' },
  { num: '06', title: '末公里配送', desc: '上门交货，含预约配送、安装协助' },
]

const ctaButtons = [
  { label: '获取AI出海方案', link: '/about?tab=contact', preset: 'primary' },
  { label: '专家热线咨询', link: 'tel:400XXXXXXX', preset: 'ghost' },
]
</script>
