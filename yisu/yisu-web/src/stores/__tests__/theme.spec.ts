import { describe, it, expect, beforeEach } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useThemeStore } from '../theme'
import { defaultTheme } from '@/config/defaultTheme'

describe('Theme Store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  describe('mergeButtonPresets', () => {
    it('should keep default presets when api returns empty object', () => {
      const store = useThemeStore()
      const result = store.mergeButtonPresets({})
      expect(result).toEqual(defaultTheme.buttons)
    })

    it('should override existing preset properties', () => {
      const store = useThemeStore()
      const result = store.mergeButtonPresets({
        primary: { backgroundColor: '#ff0000' },
      })
      expect(result.primary.backgroundColor).toBe('#ff0000')
      expect(result.primary.color).toBe(defaultTheme.buttons.primary.color)
    })

    it('should add new presets while keeping defaults', () => {
      const store = useThemeStore()
      const result = store.mergeButtonPresets({
        custom: { backgroundColor: '#123456', color: '#ffffff' },
      })
      expect(result.custom.backgroundColor).toBe('#123456')
      expect(result.primary).toEqual(defaultTheme.buttons.primary)
    })

    it('should merge partial overrides for multiple presets', () => {
      const store = useThemeStore()
      const result = store.mergeButtonPresets({
        primary: { backgroundColor: '#000000', hoverBackgroundColor: '#111111' },
        outline: { color: '#000000' },
      })
      expect(result.primary.backgroundColor).toBe('#000000')
      expect(result.primary.hoverBackgroundColor).toBe('#111111')
      expect(result.primary.borderRadius).toBe(defaultTheme.buttons.primary.borderRadius)
      expect(result.outline.color).toBe('#000000')
      expect(result.outline.borderColor).toBe(defaultTheme.buttons.outline.borderColor)
    })
  })

  describe('getButtonPreset', () => {
    it('should return existing preset by name', () => {
      const store = useThemeStore()
      const preset = store.getButtonPreset('outline')
      expect(preset).toEqual(defaultTheme.buttons.outline)
    })

    it('should fallback to primary when preset name does not exist', () => {
      const store = useThemeStore()
      const preset = store.getButtonPreset('nonexistent')
      expect(preset).toEqual(defaultTheme.buttons.primary)
    })

    it('should return merged preset after mergeButtonPresets', () => {
      const store = useThemeStore()
      const merged = store.mergeButtonPresets({
        primary: { backgroundColor: '#changed' },
      })
      store.config.buttons = merged
      const preset = store.getButtonPreset('primary')
      expect(preset.backgroundColor).toBe('#changed')
    })
  })

  describe('initial state', () => {
    it('should start with default theme config', () => {
      const store = useThemeStore()
      expect(store.config.preset).toBe(defaultTheme.preset)
      expect(store.loaded).toBe(false)
    })

    it('should expose cssVars getter', () => {
      const store = useThemeStore()
      expect(store.cssVars).toEqual(defaultTheme.cssVars)
    })

    it('should expose buttons getter', () => {
      const store = useThemeStore()
      expect(store.buttons).toEqual(defaultTheme.buttons)
    })
  })
})
