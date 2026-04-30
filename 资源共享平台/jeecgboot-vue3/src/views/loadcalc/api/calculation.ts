import { apiClient } from './client'

export interface CalculationResponse {
  id: string
  referenceNo: string
  status: string
  loadingMode: string | null
  cargoCount: number
  equipmentCount: number
  hasResult: boolean
  hasPrice: boolean
  createdAt: string
  updatedAt: string
}

export interface CreateCalculationRequest {
  referenceNo?: string
}

export const calculationApi = {
  create: (data: CreateCalculationRequest) =>
    apiClient.post<{ success: boolean; data: CalculationResponse }>('/calculations', data),

  getById: (id: string) =>
    apiClient.get<{ success: boolean; data: CalculationResponse }>(`/calculations/${id}`),

  getByReference: (ref: string) =>
    apiClient.get<{ success: boolean; data: CalculationResponse }>(`/calculations/reference/${ref}`),

  getList: () =>
    apiClient.get<{ success: boolean; data: CalculationResponse[] }>('/calculations'),

  delete: (id: string) =>
    apiClient.delete(`/calculations/${id}`),

  setLoadingMode: (id: string, mode: 'BULK_CARGO' | 'ON_PALLETS') =>
    apiClient.post(`/calculations/${id}/loading-mode`, { loadingMode: mode }),

  calculateLoading: (id: string) =>
    apiClient.post<{ success: boolean; data: any }>(`/calculations/${id}/calculate-loading`),

  getLoadingResult: (id: string) =>
    apiClient.get<{ success: boolean; data: any }>(`/calculations/${id}/loading-result`),

  getAllLoadingResults: (id: string) =>
    apiClient.get<{ success: boolean; data: any[] }>(`/calculations/${id}/loading-results`),

  getShareUrl: (id: string) =>
    apiClient.get<{ success: boolean; data: { shareUrl: string; shareToken: string } }>(`/calculations/${id}/share-url`),

  getSharedResult: (token: string) =>
    apiClient.get<{ success: boolean; data: any }>(`/calculations/share/${token}`),

  exportPdf: (id: string) =>
    apiClient.get(`/calculations/${id}/loading-result/pdf`, { responseType: 'blob' }),
}
