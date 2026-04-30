export interface PackingRule {
  cargoId: string
  rotationStandard: { deg0: boolean; deg90: boolean }
  rotationTurnUp: { deg0: boolean; deg90: boolean }
  rotationTurnSide: { deg0: boolean; deg90: boolean }
  noOverstack: boolean
  noUnderstack: boolean
  loadingOrder: 'optimized' | 'random' | 'rearFirst' | 'doorFirst'
  included: boolean
}

export interface PackingConfig {
  loadingMode: 'floor_loaded' | 'palletized'
  shrinkFactor: number
  rules: PackingRule[]
}
