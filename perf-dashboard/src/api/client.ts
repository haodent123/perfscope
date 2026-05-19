import axios from 'axios'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8093/api',
  timeout: 10000,
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('accessToken')
  if (token) {
    config.headers.Authorization = 'Bearer ' + token
  }
  return config
})

api.interceptors.response.use(
  (res) => res.data,
  (err) => {
    const status = err.response?.status
    if (status === 401 || status === 403) {
      localStorage.removeItem('accessToken')
      window.location.href = '/login'
    }
    const msg = err.response?.data?.message || err.message || 'Request failed'
    return Promise.reject(msg)
  }
)

export interface OverviewData {
  projectId: string
  range: string
  summary: {
    totalRequests: number
    slowCount: number
    slowRate: number
    avgDurationMs: number
    p95DurationMs: number
    p99DurationMs: number
  }
  trend5Min: Array<{
    timestamp: string
    totalCount: number
    slowCount: number
    avgMs: number
    p95Ms: number
    p99Ms: number
  }>
  topSlowInterfaces: Array<{
    interfacePath: string
    httpMethod: string
    slowCount: number
    slowRate: number
    avgMs: number
    p95Ms: number
  }>
}

export interface InterfaceStats {
  interfacePath: string
  httpMethod: string
  totalCount: number
  slowCount: number
  errorCount: number
  slowRate: number
  errorRate: number
  avgMs: number
  maxMs: number
  p95Ms: number
  p99Ms: number
}

export interface TraceItem {
  traceId: string
  projectId: string
  interfacePath: string
  httpMethod: string
  statusCode: number
  durationMs: number
  thresholdMs: number
  requestParams: string
  stackTrace: string
  clientIp: string
  agentVersion: string
  createdAt: string
}

export async function getOverview(projectId: string, range: string): Promise<{ code: number; data: OverviewData }> {
  return api.get('/dashboard/overview', { params: { project_id: projectId, range } }) as any
}

export async function listInterfaces(projectId: string, search?: string, sort?: string, order?: string, page?: number, size?: number): Promise<{ code: number; data: InterfaceStats[] }> {
  return api.get('/interfaces', { params: { project_id: projectId, search, sort, order, page, size } }) as any
}

export async function getTrace(traceId: string): Promise<{ code: number; data: TraceItem }> {
  return api.get(`/traces/${traceId}`) as any
}

export async function listTracesByInterface(projectId: string, interfacePath: string, page?: number, size?: number): Promise<{ code: number; data: TraceItem[] }> {
  return api.get('/traces', { params: { project_id: projectId, interface_path: interfacePath, page, size } }) as any
}
