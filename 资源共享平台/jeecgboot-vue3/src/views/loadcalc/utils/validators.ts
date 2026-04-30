export function required(val: any): string | true {
  if (val === '' || val === null || val === undefined) return 'This field is required'
  return true
}

export function positiveNumber(val: any): string | true {
  const n = Number(val)
  if (isNaN(n) || n <= 0) return 'Must be a positive number'
  return true
}

export function nonNegative(val: any): string | true {
  const n = Number(val)
  if (isNaN(n) || n < 0) return 'Must be non-negative'
  return true
}
