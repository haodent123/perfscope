import axios from 'axios'

export const apiClient = axios.create({
  baseURL: '/jeecg-boot/loadcalc',
  headers: {
    'Content-Type': 'application/json',
  },
})

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const message = error.response?.data?.message || error.message || 'Request failed'
    console.error('API Error:', message)
    return Promise.reject(error)
  }
)
