import { apiClient } from './client'

export interface PriceRowRequest {
  id?: string
  priceGroup: 'ORIGIN' | 'FREIGHT' | 'DESTINATION'
  description: string
  calculationType: 'MANUAL' | 'PER_SHIPMENT' | 'PER_EQUIPMENT' | 'PER_TEU' | 'PER_TON' | 'PER_CBM'
  units: number
  pricePerUnit: number
  currency: string
  roe: number
  sortOrder?: number
}

export interface PriceRowResponse {
  id: string
  priceGroup: string
  description: string
  calculationType: string
  units: number
  pricePerUnit: number
  currency: string
  roe: number
  totalLocalCurrency: number
  totalPriceInEur: number
  sortOrder: number
}

export interface PriceCalculationRequest {
  quotedCurrency: string
  freeTextNotes?: string
  incoterm?: 'CFR' | 'CIF' | 'CPT' | 'CIP' | 'DAP' | 'DPU' | 'DDP'
  incotermLocation?: string
  priceRows?: PriceRowRequest[]
}

export interface PriceCalculationResponse {
  id: string
  calculationId: string
  quotedCurrency: string
  totalInQuotedCurrency: number
  totalInEur: number
  freeTextNotes: string
  incoterm: string
  incotermLocation: string
  teuCount: number
  equipmentCount: number
  totalWeightKg: number
  totalVolumeCbm: number
  priceRows: PriceRowResponse[]
}

export const priceApi = {
  calculate: (calcId: string, data: PriceCalculationRequest) =>
    apiClient.post<{ success: boolean; data: PriceCalculationResponse }>(`/calculations/${calcId}/calculate-price`, data),

  get: (calcId: string) =>
    apiClient.get<{ success: boolean; data: PriceCalculationResponse }>(`/calculations/${calcId}/price-calculation`),
}
