import { describe, it, expect, beforeEach, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useThemeStore } from '../theme'
import { defaultTheme } from '@/config/defaultTheme'
import * as api from '@/api/config'

vi.mock('@/api/config', async (importOriginal) => {
  const actual = await importOriginal<typeof import('@/api/config')>()
  return {
    ...actual,
    fetchThemeConfig: vi.fn(),
  }
})

describe('Theme Store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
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

    it('should return defaultTheme preset when config lacks the name', () => {
      const store = useThemeStore()
      store.config.buttons = {}
      const preset = store.getButtonPreset('danger')
      expect(preset).toEqual(defaultTheme.buttons.danger)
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

  describe('loadConfig', () => {
    it('should parse JSON string buttons from API', async () => {
      const mocked = vi.mocked(api.fetchThemeConfig)
      mocked.mockResolvedValue({
        preset: 'test-theme',
        cssVars: { '--primary': '#123456' },
        buttons: {
          primary: '{"backgroundColor":"#123456","color":"#ffffff"}',
        },
      })
      const store = useThemeStore()
      await store.loadConfig()
      expect(store.loaded).toBe(true)
      expect(store.config.preset).toBe('test-theme')
      expect(store.config.buttons.primary.backgroundColor).toBe('#123456')
      expect(store.config.buttons.primary.color).toBe('#ffffff')
    })

    it('should normalize legacy naming (textColor → color, shadow → boxShadow, paddingX/Y → padding)', async () => {
      const mocked = vi.mocked(api.fetchThemeConfig)
      mocked.mockResolvedValue({
        buttons: {
          primary: '{"textColor":"#fff","shadow":"0 0 0","paddingX":"20px","paddingY":"8px"}',
        },
      })
      const store = useThemeStore()
      await store.loadConfig()
      expect(store.config.buttons.primary.color).toBe('#fff')
      expect(store.config.buttons.primary.boxShadow).toBe('0 0 0')
      expect(store.config.buttons.primary.padding).toBe('8px 20px')
    })

    it('should accept object buttons from API (backend already parsed)', async () => {
      const mocked = vi.mocked(api.fetchThemeConfig)
      mocked.mockResolvedValue({
        buttons: {
          primary: { backgroundColor: '#abcdef', color: '#000000' },
        },
      })
      const store = useThemeStore()
      await store.loadConfig()
      expect(store.config.buttons.primary.backgroundColor).toBe('#abcdef')
      expect(store.config.buttons.primary.color).toBe('#000000')
    })

    it('should fallback to default theme on API failure', async () => {
      const mocked = vi.mocked(api.fetchThemeConfig)
      mocked.mockRejectedValue(new Error('network'))
      const store = useThemeStore()
      await store.loadConfig()
      expect(store.loaded).toBe(true)
      expect(store.config.preset).toBe(defaultTheme.preset)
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
