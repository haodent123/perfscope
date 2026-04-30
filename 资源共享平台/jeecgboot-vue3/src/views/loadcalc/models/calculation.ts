export interface CalculationTask {
  id: string
  reference: string
  status: 'pending' | 'processing' | 'completed' | 'failed'
  equipmentIds: string[]
  cargoIds: string[]
  palletId?: string
  shrinkFactor: number
}

export interface Placement {
  cargoId: string
  copyIndex: number
  position: { x: number; y: number; z: number }
  placedDimensions: { length: number; width: number; height: number }
  rotationType: number
  step: number
}

export interface CalculationResult {
  calculationId: string
  totalCargos: number
  placedCargos: number
  unplacedCargos: number
  spaceUtilization: number
  totalWeight: number
  totalVolume: number
  placements: Placement[]
  unplaced: Array<{ cargoId: string; reason: string }>
  stepByStep: Placement[]
}
