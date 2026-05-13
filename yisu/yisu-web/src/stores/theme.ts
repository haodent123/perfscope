import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { defaultTheme, type ThemeConfig, type ButtonPreset } from '@/config/defaultTheme'
import { fetchThemeConfig } from '@/api/config'

export const useThemeStore = defineStore('theme', () => {
  // State
  const config = ref<ThemeConfig>(defaultTheme)
  const loaded = ref(false)

  // Getters
  const cssVars = computed(() => config.value.cssVars)
  const buttons = computed(() => config.value.buttons)
  const preset = computed(() => config.value.preset)

  // Actions
  function getButtonPreset(name: string): ButtonPreset {
    return config.value.buttons[name] ?? defaultTheme.buttons.primary
  }

  function injectCssVars(): void {
    const root = document.documentElement
    const vars = config.value.cssVars
    for (const [key, value] of Object.entries(vars)) {
      root.style.setProperty(key, value)
    }
  }

  function mergeButtonPresets(apiButtons: Record<string, Partial<ButtonPreset>>): Record<string, ButtonPreset> {
    const merged: Record<string, ButtonPreset> = { ...defaultTheme.buttons }
    for (const [name, override] of Object.entries(apiButtons)) {
      merged[name] = { ...(merged[name] ?? defaultTheme.buttons.primary), ...override }
    }
    return merged
  }

  async function loadConfig(): Promise<void> {
    try {
      const data = await fetchThemeConfig()
      const mergedButtons = data.buttons
        ? mergeButtonPresets(data.buttons)
        : { ...defaultTheme.buttons }
      config.value = {
        preset: data.preset ?? defaultTheme.preset,
        cssVars: { ...defaultTheme.cssVars, ...(data.cssVars || {}) },
        buttons: mergedButtons,
      }
      loaded.value = true
      injectCssVars()
    } catch {
      config.value = { ...defaultTheme }
      loaded.value = true
      injectCssVars()
    }
  }

  return {
    config,
    loaded,
    cssVars,
    buttons,
    preset,
    getButtonPreset,
    injectCssVars,
    loadConfig,
    mergeButtonPresets,
  }
})
