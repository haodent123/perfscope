export function generateId(): string {
  return crypto.randomUUID()
}

export function formatNumber(n: number | null | undefined, digits = 2): string {
  if (n == null) return ''
  return n.toFixed(digits)
}

export function convertUnit(value: number, from: string, to: string): number {
  if (from === to) return value
  // Convert to mm first
  let mm = value
  if (from === 'cm') mm = value * 10
  else if (from === 'inch') mm = value * 25.4
  // Convert from mm to target
  if (to === 'mm') return mm
  if (to === 'cm') return mm / 10
  if (to === 'inch') return mm / 25.4
  return value
}

export function downloadBlob(blob: Blob, filename: string) {
  const url = window.URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  document.body.appendChild(a)
  a.click()
  document.body.removeChild(a)
  window.URL.revokeObjectURL(url)
}
