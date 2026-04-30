export const INCOTERMS = ['CFR', 'CIF', 'CPT', 'CIP', 'DAP', 'DPU', 'DDP'] as const

export const CALCULATION_TYPES = [
  'Manual',
  'Per shipment',
  'Per equipment',
  'Per TEU',
  'Per ton',
  'Per CBM',
] as const

export const PRICE_GROUPS = ['Origin', 'Freight', 'Destination'] as const

export const CURRENCIES = [
  'USD', 'EUR', 'CNY', 'GBP', 'JPY', 'AUD', 'CAD', 'CHF',
  'SEK', 'NOK', 'DKK', 'PLN', 'CZK', 'HUF', 'RON', 'TRY',
  'BRL', 'MXN', 'ZAR', 'SGD', 'HKD', 'KRW', 'INR', 'AED', 'SAR', 'RUB',
] as const

export const LOADING_ORDERS = [
  { value: 'OPTIMIZED', label: 'optimized' },
  { value: 'RANDOM', label: 'random' },
  { value: 'CLOSEST_TO_REAR_END', label: 'rearFirst' },
  { value: 'CLOSEST_TO_DOOR', label: 'doorFirst' },
] as const
