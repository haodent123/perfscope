<template>
  <component
    :is="tag"
    class="y-button"
    :style="buttonStyle"
    @mouseenter="isHovered = true"
    @mouseleave="isHovered = false"
  >
    <slot />
  </component>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useThemeStore } from '@/stores/theme'

const props = withDefaults(defineProps<{
  preset?: string
  tag?: string
}>(), {
  preset: 'primary',
  tag: 'button',
})

const themeStore = useThemeStore()
const isHovered = ref(false)

const btn = computed(() => themeStore.getButtonPreset(props.preset))

const buttonStyle = computed(() => {
  const p = btn.value
  const hovered = isHovered.value
  const bg = hovered && p.hoverBackgroundColor ? p.hoverBackgroundColor : p.backgroundColor
  const style: Record<string, string | undefined> = {
    display: 'inline-flex',
    alignItems: 'center',
    justifyContent: 'center',
    cursor: 'pointer',
    transition: 'all 0.3s ease',
    textDecoration: 'none',
    color: hovered && p.hoverColor ? p.hoverColor : p.color,
    borderColor: hovered && p.hoverBorderColor ? p.hoverBorderColor : p.borderColor,
    borderWidth: p.borderWidth,
    borderStyle: p.borderStyle,
    borderRadius: p.borderRadius,
    padding: p.padding,
    fontSize: p.fontSize,
    fontWeight: p.fontWeight,
    boxShadow: p.boxShadow,
    transform: hovered && p.hoverTransform ? p.hoverTransform : undefined,
  }
  if (bg && bg.includes('gradient')) {
    style.background = bg
  } else {
    style.backgroundColor = bg
  }
  return style
})
</script>

<style scoped>
.y-button {
  outline: none;
  border: 1px solid transparent;
}
</style>
