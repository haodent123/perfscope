<template>
  <span ref="el">{{ displayValue }}</span>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'

const props = withDefaults(defineProps<{
  target: number
  suffix?: string
  duration?: number
}>(), {
  duration: 1800,
})

const el = ref<HTMLElement | null>(null)
const current = ref(0)
const hasAnimated = ref(false)
let rafId: number | null = null

const displayValue = computed(() => {
  // Show target value immediately if animation hasn't started yet
  if (!hasAnimated.value) {
    if (Number.isInteger(props.target)) {
      return String(props.target)
    }
    return props.target.toFixed(1)
  }
  if (Number.isInteger(props.target)) {
    return Math.floor(current.value).toString()
  }
  return current.value.toFixed(1)
})

function easeOutQuart(t: number) {
  return 1 - Math.pow(1 - t, 4)
}

function animate() {
  const startTime = performance.now()
  const startValue = 0
  const endValue = props.target

  function step(now: number) {
    const elapsed = now - startTime
    const progress = Math.min(elapsed / props.duration, 1)
    const eased = easeOutQuart(progress)
    current.value = startValue + (endValue - startValue) * eased

    if (progress < 1) {
      rafId = requestAnimationFrame(step)
    } else {
      current.value = endValue
      rafId = null
    }
  }

  rafId = requestAnimationFrame(step)
}

let observer: IntersectionObserver | null = null

onMounted(() => {
  if (!el.value) return
  // Fallback: if element is already in viewport, animate immediately
  const rect = el.value.getBoundingClientRect()
  const inViewport = rect.top < window.innerHeight && rect.bottom > 0
  if (inViewport && !hasAnimated.value) {
    hasAnimated.value = true
    animate()
    return
  }
  observer = new IntersectionObserver(
    (entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting && !hasAnimated.value) {
          hasAnimated.value = true
          animate()
        }
      })
    },
    { threshold: 0.1 }
  )
  observer.observe(el.value)
})

onUnmounted(() => {
  if (rafId) cancelAnimationFrame(rafId)
  if (observer) observer.disconnect()
})
</script>
