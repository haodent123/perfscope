<template>
  <div class="share-view">
    <div v-if="loading" class="loading">
      <p>正在加载分享内容...</p>
    </div>
    <div v-else-if="error" class="error">
      <p>{{ error }}</p>
      <button class="btn-primary" @click="$router.push('/')">回到首页</button>
    </div>
    <template v-else-if="result">
      <div class="stats-bar">
        <StatCard label="总件数" :value="result.totalPieces || 0" />
        <StatCard label="重量" :value="formatNumber(result.totalWeightKg || 0) + ' kg'" />
        <StatCard label="体积" :value="formatNumber(result.totalVolumeCbm || 0, 4) + ' CBM'" />
        <StatCard label="利用率" :value="formatNumber(result.spaceUtilizationPct || 0, 3) + '%'" />
      </div>

      <div class="main-panel">
        <div class="three-wrapper">
          <template v-if="result.placedCargos?.length">
            <img :src="isometricImageUrl" class="isometric-image" alt="2D Isometric View" />
          </template>
          <div v-else class="no-result">
            <p>无可视化数据</p>
          </div>
        </div>

        <aside class="sidebar">
          <AnimationControls
            v-model="animationStep"
            :max-step="(result.placedCargos?.length || 0)"
            @play="play"
            @pause="pause"
            @reset="reset"
          />
          <PlacementTable :placements="result.placedCargos || []" />
        </aside>
      </div>

      <div class="share-footer">
        <button class="btn-primary" @click="$router.push('/')">回到首页</button>
        <span class="share-meta">
          设备: {{ result.equipmentName || 'Container' }} | 参考编号: {{ result.referenceNo || '-' }}
        </span>
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { calculationApi } from '@/api/calculation'
import StatCard from '@/components/StatCard.vue'
import AnimationControls from '@/components/AnimationControls.vue'
import PlacementTable from '@/components/PlacementTable.vue'
import { formatNumber } from '@/utils/helpers'
import { renderIsometric } from '@/utils/IsometricRenderer'

const route = useRoute()
const router = useRouter()
const token = route.params.token as string

const result = ref<any>(null)
const loading = ref(true)
const error = ref('')
const animationStep = ref(0)

onMounted(async () => {
  if (!token) {
    error.value = '无效的分享链接'
    loading.value = false
    return
  }
  try {
    const res = await calculationApi.getSharedResult(token)
    if (res.data.success) {
      result.value = res.data.data
      if (result.value?.placedCargos?.length) {
        animationStep.value = result.value.placedCargos.length
      }
    } else {
      error.value = '分享内容不存在或已过期'
    }
  } catch (e: any) {
    error.value = e.response?.data?.message || '加载失败，请稍后重试'
  } finally {
    loading.value = false
  }
})

const isometricOptions = computed(() => {
  if (!result.value?.placedCargos?.length) return null

  const equipment = {
    length: result.value.equipmentLength || 1200,
    width: result.value.equipmentWidth || 240,
    height: result.value.equipmentHeight || 260,
    name: result.value.equipmentName || 'Container',
  }

  const step = animationStep.value
  const cargos = result.value.placedCargos.slice(0, step).map((p: any) => ({
    cargoId: p.cargoId,
    cargoName: p.cargoName,
    posX: p.posX,
    posY: p.posY,
    posZ: p.posZ,
    length: p.length,
    width: p.width,
    height: p.height,
    color: p.color || '#4A90D9',
  }))

  return {
    width: 1400,
    height: 950,
    equipment,
    cargos,
    showDimensions: true,
  }
})

const isometricImageUrl = computed(() => {
  if (!isometricOptions.value) return ''
  const canvas = renderIsometric(isometricOptions.value)
  return canvas.toDataURL('image/jpeg', 0.85)
})

let playTimer: ReturnType<typeof setInterval> | null = null

function play() {
  if (playTimer) return
  animationStep.value = 0
  playTimer = setInterval(() => {
    if (animationStep.value < (result.value?.placedCargos?.length || 0)) {
      animationStep.value++
    } else {
      stopPlay()
    }
  }, 600)
}

function stopPlay() {
  if (playTimer) {
    clearInterval(playTimer)
    playTimer = null
  }
}

function pause() {
  stopPlay()
}

function reset() {
  stopPlay()
  animationStep.value = 0
}
</script>

<style scoped lang="scss">
.share-view {
  padding: var(--space-md) 0;
}
.loading,
.error {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 400px;
  gap: var(--space-md);
}
.error p {
  color: var(--color-danger, #dc3545);
  font-size: var(--font-size-lg);
}
.stats-bar {
  display: flex;
  gap: var(--space-md);
  margin-bottom: var(--space-md);
}
.main-panel {
  display: flex;
  gap: var(--space-md);
}
.three-wrapper {
  flex: 1;
  min-width: 0;
}
.no-result {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 400px;
  background: var(--color-bg-alt);
  border-radius: var(--border-radius-lg);
}
.sidebar {
  flex: 0 0 360px;
  display: flex;
  flex-direction: column;
  gap: var(--space-md);
}
.isometric-image {
  width: 100%;
  height: auto;
  display: block;
  border-radius: var(--border-radius-lg, 8px);
}
.share-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: var(--space-md);
  padding: var(--space-md);
  background: var(--color-bg-alt);
  border-radius: var(--border-radius);
}
.share-meta {
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
}
</style>
