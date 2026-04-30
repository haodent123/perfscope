import { ref, computed } from 'vue'

export function useUnitConversion() {
  const currentUnit = ref<'CM' | 'MM' | 'INCH'>('CM')

  const unitLabel = computed(() => {
    switch (currentUnit.value) {
      case 'CM': return 'cm'
      case 'MM': return 'mm'
      case 'INCH': return 'in'
    }
  })

  function toMm(value: number, from?: string): number {
    const u = from || currentUnit.value
    if (u === 'CM') return value * 10
    if (u === 'INCH') return value * 25.4
    return value
  }

  function fromMm(value: number, to?: string): number {
    const u = to || currentUnit.value
    if (u === 'CM') return value / 10
    if (u === 'INCH') return value / 25.4
    return value
  }

  function convert(value: number, from: string, to: string): number {
    return fromMm(toMm(value, from), to)
  }

  return {
    currentUnit,
    unitLabel,
    toMm,
    fromMm,
    convert,
  }
}
