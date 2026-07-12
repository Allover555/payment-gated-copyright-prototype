import request from '../utils/request'

/** 发起网页取证 */
export function captureWebPage(url: string) {
  return request.post('/evidence/capture', { url })
}

/** 我的取证记录 */
export function getMyEvidence() {
  return request.get('/evidence/my')
}

/** 取证详情 */
export function getEvidenceDetail(id: number) {
  return request.get(`/evidence/${id}`)
}
