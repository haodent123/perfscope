import { apiClient } from './client'

export interface CargoRequest {
  id?: string
  name: string
  cargoType: 'BOX' | 'CYLINDRIC'
  length?: number
  width?: number
  height?: number
  diameter?: number
  quantity: number
  weightPerPiece: number
  color?: string
  rotationAllowed?: boolean
  stackingAllowed?: boolean
  stackOnTop?: boolean
  stackUnder?: boolean
  includeInLoading?: boolean
  lengthUnit?: 'CM' | 'MM' | 'INCH'
  sortOrder?: number
}

export interface CargoResponse {
  id: string
  name: string
  cargoType: 'BOX' | 'CYLINDRIC'
  length: number | null
  width: number | null
  height: number | null
  diameter: number | null
  quantity: number
  weightPerPiece: number
  weightTotal: number
  volume: number
  color: string
  rotationAllowed: boolean
  stackingAllowed: boolean
  stackOnTop: boolean
  stackUnder: boolean
  includeInLoading: boolean
  lengthUnit: string
  sortOrder: number
}

export const cargoApi = {
  getAll: (calcId: string) =>
    apiClient.get<{ success: boolean; data: CargoResponse[] }>(`/calculations/${calcId}/cargos`),

  add: (calcId: string, data: CargoRequest) =>
    apiClient.post<{ success: boolean; data: CargoResponse }>(`/calculations/${calcId}/cargos`, data),

  update: (calcId: string, cargoId: string, data: CargoRequest) =>
    apiClient.put<{ success: boolean; data: CargoResponse }>(`/calculations/${calcId}/cargos/${cargoId}`, data),

  remove: (calcId: string, cargoId: string) =>
    apiClient.delete(`/calculations/${calcId}/cargos/${cargoId}`),

  bulkDelete: (calcId: string, cargoIds: string[]) =>
    apiClient.post(`/calculations/${calcId}/cargos/bulk-delete`, cargoIds),

  importJson: (calcId: string, items: any[]) =>
    apiClient.post<{ success: boolean; data: CargoResponse[] }>(`/calculations/${calcId}/cargos/import`, { items }),

  importFile: (calcId: string, file: File) => {
    const form = new FormData()
    form.append('file', file)
    return apiClient.post<{ success: boolean; data: CargoResponse[] }>(`/calculations/${calcId}/cargos/import-file`, form, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
  },

  convertUnits: (calcId: string, targetUnit: 'CM' | 'MM' | 'INCH') =>
    apiClient.post<{ success: boolean; data: CargoResponse[] }>(`/calculations/${calcId}/cargos/convert-units`, { targetUnit }),

  sortByName: (calcId: string) =>
    apiClient.post<{ success: boolean; data: CargoResponse[] }>(`/calculations/${calcId}/cargos/sort-by-name`),
}
