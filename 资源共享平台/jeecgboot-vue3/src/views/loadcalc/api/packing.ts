import { apiClient } from './client'

export interface PackingRuleRequest {
  cargoId: string
  standard0Allowed?: boolean
  standard90Allowed?: boolean
  turnUp0Allowed?: boolean
  turnUp90Allowed?: boolean
  turnSide0Allowed?: boolean
  turnSide90Allowed?: boolean
  noOverstack?: boolean
  noUnderstack?: boolean
  loadingOrder?: 'OPTIMIZED' | 'RANDOM' | 'CLOSEST_TO_REAR_END' | 'CLOSEST_TO_DOOR'
  includeInLoading?: boolean
}

export interface PackingRuleResponse {
  id: string
  cargoId: string
  cargoName: string
  rotationStandard: { deg0: boolean; deg90: boolean }
  rotationTurnUp: { deg0: boolean; deg90: boolean }
  rotationTurnSide: { deg0: boolean; deg90: boolean }
  noOverstack: boolean
  noUnderstack: boolean
  loadingOrder: string
  includeInLoading: boolean
}

export const packingApi = {
  getAll: (calcId: string) =>
    apiClient.get<{ success: boolean; data: PackingRuleResponse[] }>(`/calculations/${calcId}/packing-rules`),

  save: (calcId: string, data: PackingRuleRequest) =>
    apiClient.post<{ success: boolean; data: PackingRuleResponse }>(`/calculations/${calcId}/packing-rules`, data),

  bulkSave: (calcId: string, rules: PackingRuleRequest[]) =>
    apiClient.post<{ success: boolean; data: PackingRuleResponse[] }>(`/calculations/${calcId}/packing-rules/bulk`, rules),
}
