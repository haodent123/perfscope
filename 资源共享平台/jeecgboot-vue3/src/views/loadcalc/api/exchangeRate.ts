import { apiClient } from './client'

export const exchangeRateApi = {
  getRates: (base = 'EUR', target?: string) =>
    apiClient.get<{ success: boolean; data: Record<string, number> }>('/exchange-rates', {
      params: { base, target },
    }),
}
