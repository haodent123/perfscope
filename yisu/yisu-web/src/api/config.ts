import axios from 'axios'

export const api = axios.create({
  baseURL: '/api',
  timeout: 10000,
})

export const fetchThemeConfig = () => api.get('/config/theme').then(r => r.data)
export const fetchMenuTree = () => api.get('/config/menu/tree').then(r => r.data)
export const fetchPageBlocks = (pageKey: string) => api.get(`/config/page/${pageKey}`).then(r => r.data)
