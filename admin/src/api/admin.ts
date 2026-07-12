import { request } from '@/utils/request'

export interface PageQuery {
  page?: number
  size?: number
}

export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
}

// ============ 用户管理 ============
export const fetchUsers = (params: PageQuery) =>
  request<PageResult<any>>({ url: '/admin/users', method: 'get', params })

export const toggleUser = (id: number) =>
  request<void>({ url: `/admin/users/${id}/toggle`, method: 'put' })

export const fetchUserCard = (id: number) =>
  request<any>({ url: `/user/${id}/card`, method: 'get' })

// ============ 作品管理 ============
export const fetchAllWorks = (params: PageQuery) =>
  request<PageResult<any>>({ url: '/admin/works', method: 'get', params })

export const approveWork = (id: number) =>
  request<void>({ url: `/admin/works/${id}/approve`, method: 'put' })

export const removeWork = (id: number) =>
  request<void>({ url: `/admin/works/${id}/remove`, method: 'put' })

export const fetchWorkDetail = (id: number) =>
  request<any>({ url: `/work/${id}`, method: 'get' })

// ============ 侵权管理 ============
export const fetchInfringements = (params: PageQuery) =>
  request<PageResult<any>>({ url: '/admin/infringements', method: 'get', params })

export const handleInfringement = (id: number, status: number) =>
  request<void>({ url: `/admin/infringements/${id}/handle`, method: 'put', params: { status } })

// ============ 授权管理 ============
export const fetchAllLicenses = (params: PageQuery) =>
  request<PageResult<any>>({ url: '/admin/licenses', method: 'get', params })

// ============ 转让管理 ============
export const fetchAllTransfers = (params: PageQuery) =>
  request<PageResult<any>>({ url: '/admin/transfers', method: 'get', params })
