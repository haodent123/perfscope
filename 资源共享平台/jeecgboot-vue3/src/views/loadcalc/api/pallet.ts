import { apiClient } from './client'

export interface PalletConfigRequest {
  palletType: string
  length: number
  width: number
  height: number
  maxLoadingHeight: number
  payload: number
  palletWeight: number
}

export interface PalletConfigResponse {
  id: string
  palletType: string
  length: number
  width: number
  height: number
  maxLoadingHeight: number
  payload: number
  palletWeight: number
}

export const palletApi = {
  get: (calcId: string) =>
    apiClient.get<{ success: boolean; data: PalletConfigResponse | null }>(`/calculations/${calcId}/pallet-config`),

  save: (calcId: string, data: PalletConfigRequest) =>
    apiClient.post<{ success: boolean; data: PalletConfigResponse }>(`/calculations/${calcId}/pallet-config`, data),
}
