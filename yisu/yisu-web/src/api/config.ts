import axios from 'axios'
import type { MenuNode } from '@/stores/menu'

export const api = axios.create({
  baseURL: '/api',
  timeout: 10000,
})

export interface ThemeApiResponse {
  preset?: string
  cssVars?: Record<string, string>
  buttons?: Record<string, Record<string, unknown> | string>
}

export interface PageBlock {
  id: number
  pageKey: string
  blockKey: string
  tabKey?: string
  visible: number
  sortOrder: number
  contentJson?: string
}

export const fetchThemeConfig = (): Promise<ThemeApiResponse> =>
  api.get('/config/theme').then(r => r.data)

export const fetchMenuTree = (): Promise<MenuNode[]> =>
  api.get('/config/menu/tree').then(r => r.data)

export const fetchPageBlocks = (pageKey: string): Promise<PageBlock[]> =>
  api.get(`/config/page/${pageKey}`).then(r => r.data)
