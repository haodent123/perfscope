import { apiClient } from './client'

export interface EquipmentRequest {
  id?: string
  name: string
  isStandard?: boolean
  standardCode?: string
  doorPlacement: 'LEFT' | 'TOP' | 'NONE'
  length: number
  width: number
  height: number
  doorWidth?: number
  doorHeight?: number
  maxPayload: number
  taraWeight?: number
  lengthScalePct?: number
  widthScalePct?: number
  heightScalePct?: number
  sortOrder?: number
}

export interface EquipmentResponse {
  id: string
  name: string
  isStandard: boolean
  standardCode: string
  doorPlacement: string
  length: number
  width: number
  height: number
  doorWidth: number
  doorHeight: number
  maxPayload: number
  taraWeight: number
  lengthScalePct: number
  widthScalePct: number
  heightScalePct: number
  effectiveLength: number
  effectiveWidth: number
  effectiveHeight: number
  volumeCbm: number
  sortOrder: number
}

export const equipmentApi = {
  getAll: (calcId: string) =>
    apiClient.get<{ success: boolean; data: EquipmentResponse[] }>(`/calculations/${calcId}/equipments`),

  add: (calcId: string, data: EquipmentRequest) =>
    apiClient.post<{ success: boolean; data: EquipmentResponse }>(`/calculations/${calcId}/equipments`, data),

  update: (calcId: string, eqId: string, data: EquipmentRequest) =>
    apiClient.put<{ success: boolean; data: EquipmentResponse }>(`/calculations/${calcId}/equipments/${eqId}`, data),

  remove: (calcId: string, eqId: string) =>
    apiClient.delete(`/calculations/${calcId}/equipments/${eqId}`),
}
