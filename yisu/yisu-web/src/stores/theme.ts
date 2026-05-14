import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { defaultTheme, type ThemeConfig, type ButtonPreset } from '@/config/defaultTheme'
import { fetchThemeConfig, type ThemeApiResponse } from '@/api/config'

function normalizeButtonPreset(raw: Record<string, unknown>): Partial<ButtonPreset> {
  const mapped: Record<string, unknown> = { ...raw }
  // legacy naming compatibility
  if ('textColor' in mapped && !('color' in mapped)) {
    mapped.color = mapped.textColor
    delete mapped.textColor
  }
  if ('shadow' in mapped && !('boxShadow' in mapped)) {
    mapped.boxShadow = mapped.shadow
    delete mapped.shadow
  }
  if ('paddingX' in mapped || 'paddingY' in mapped) {
    const px = (mapped.paddingX as string) || '22px'
    const py = (mapped.paddingY as string) || '10px'
    mapped.padding = `${py} ${px}`
    delete mapped.paddingX
    delete mapped.paddingY
  }
  return mapped as Partial<ButtonPreset>
}

function parseApiButtons(
  apiButtons: Record<string, unknown>,
): Record<string, Partial<ButtonPreset>> {
  const result: Record<string, Partial<ButtonPreset>> = {}
  for (const [name, val] of Object.entries(apiButtons)) {
    if (val == null) continue
    let obj: Record<string, unknown>
    if (typeof val === 'string') {
      try {
        obj = JSON.parse(val) as Record<string, unknown>
      } catch {
        continue
      }
    } else if (typeof val === 'object') {
      obj = val as Record<string, unknown>
    } else {
      continue
    }
    result[name] = normalizeButtonPreset(obj)
  }
  return result
}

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
    return (
      config.value.buttons[name] ??
      defaultTheme.buttons[name] ??
      defaultTheme.buttons.primary
    )
  }

  function injectCssVars(): void {
    const root = document.documentElement
    const vars = config.value.cssVars
    for (const [key, value] of Object.entries(vars)) {
      root.style.setProperty(key, value)
    }
  }

  function mergeButtonPresets(
    apiButtons: Record<string, Partial<ButtonPreset>>,
  ): Record<string, ButtonPreset> {
    const merged: Record<string, ButtonPreset> = { ...defaultTheme.buttons }
    for (const [name, override] of Object.entries(apiButtons)) {
      merged[name] = {
        ...(merged[name] ?? defaultTheme.buttons.primary),
        ...override,
      }
    }
    return merged
  }

  async function loadConfig(): Promise<void> {
    try {
      const data: ThemeApiResponse = await fetchThemeConfig()
      const apiButtons = data.buttons ? parseApiButtons(data.buttons) : {}
      const mergedButtons = mergeButtonPresets(apiButtons)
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
