export interface CargoItem {
  id: string
  name: string
  type: 'box' | 'cylinder'
  dimensions: {
    length: number
    width: number
    height: number
  }
  quantity: number
  weightPerPiece: number
  totalWeight: number
  volume: number
  color: string
  rotation: {
    x: boolean
    y: boolean
    z: boolean
  }
  stackable: boolean
  maxStackWeight: number
  fragile: boolean
  mustBeUpright: boolean
  included: boolean
}

export const DEFAULT_CARGO: Partial<CargoItem> = {
  color: '#4A90D9',
  rotation: { x: true, y: true, z: true },
  stackable: true,
  included: true,
}
