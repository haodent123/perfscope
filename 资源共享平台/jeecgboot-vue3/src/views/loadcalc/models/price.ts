export interface PriceRow {
  id: string
  group: 'origin' | 'freight' | 'destination'
  text: string
  calculationType: 'manual' | 'perShipment' | 'perEquipment' | 'perTEU' | 'perTon' | 'perCBM'
  units: number
  pricePerUnit: number
  currency: string
  roe: number
  totalLocal: number
  totalEUR: number
}

export interface PriceCalculation {
  rows: PriceRow[]
  incoterm: 'CFR' | 'CIF' | 'CPT' | 'CIP' | 'DAP' | 'DPU' | 'DDP'
  incotermLocation: string
  freeTextNotes: string
  totalEUR: number
}
