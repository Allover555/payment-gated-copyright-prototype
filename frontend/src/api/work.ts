import request from '../utils/request'

export function uploadWork(formData: FormData) {
  return request.post('/work/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}

export function getMyWorks(page = 1, size = 10) {
  return request.get('/work/my', { params: { page, size } })
}

export function getPublicWorks(page = 1, size = 10, keyword?: string, workType?: number) {
  return request.get('/work/public', { params: { page, size, keyword: keyword || undefined, workType: workType || undefined } })
}

export function getWorkDetail(id: number) {
  return request.get(`/work/${id}`)
}

export function downloadSourceFile(workId: number) {
  return request.get(`/work/${workId}/source`, { responseType: 'blob' })
}

export function downloadCertificate(workId: number) {
  return request.get(`/certificate/${workId}`, { responseType: 'blob' })
}

export function downloadEvidencePackage(workId: number) {
  return request.get(`/certificate/${workId}/package`, { responseType: 'blob' })
}

export function verifyCertificate(params: { certNo?: string; fileHash?: string }) {
  return request.get('/certificate/verify', { params })
}

export function getVersionHistory(workId: number) {
  return request.get(`/version/history/${workId}`)
}

/** 创作者仪表盘统计 */
export function getDashboardStats() {
  return request.get('/dashboard/stats')
}

/** 趋势数据（最近N天每日统计） */
export function getDashboardTrend(days = 7) {
  return request.get('/dashboard/trend', { params: { days } })
}

/** 作品类型分布 */
export function getTypeDistribution() {
  return request.get('/dashboard/type-distribution')
}
