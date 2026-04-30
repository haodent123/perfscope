export interface Equipment {
  id: string
  name: string
  type: '20GP' | '40GP' | '40HQ' | 'truck' | 'custom'
  dimensions: {
    length: number
    width: number
    height: number
  }
  doorWidth: number
  doorHeight: number
  maxPayload: number
  tareWeight?: number
}

export const STANDARD_CONTAINERS: Equipment[] = [
  {
    id: '20GP',
    name: "Container - 20' DC",
    type: '20GP',
    dimensions: { length: 589.8, width: 235.2, height: 239.3 },
    doorWidth: 234,
    doorHeight: 228,
    maxPayload: 28200,
  },
  {
    id: '40GP',
    name: "Container - 40' DC",
    type: '40GP',
    dimensions: { length: 1203.5, width: 235.2, height: 239.3 },
    doorWidth: 234,
    doorHeight: 228,
    maxPayload: 28800,
  },
  {
    id: '40HQ',
    name: "Container - 40' HC",
    type: '40HQ',
    dimensions: { length: 1203.2, width: 235.0, height: 269.5 },
    doorWidth: 234,
    doorHeight: 257.7,
    maxPayload: 28620,
  },
]
