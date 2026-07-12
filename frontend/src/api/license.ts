import request from '../utils/request'

/** 创建授权（使用者申请） */
export function createLicense(data: {
  workId: number
  licenseeId: number
  licenseType: number
  duration?: number
}) {
  return request.post('/license', data)
}

/** 审批通过 */
export function approveLicense(id: number) {
  return request.put(`/license/${id}/approve`)
}

/** 撤销授权 */
export function revokeLicense(id: number) {
  return request.put(`/license/${id}/revoke`)
}

/** 我发出的授权（创作者） */
export function getGrantedLicenses(page = 1, size = 10) {
  return request.get('/license/granted', { params: { page, size } })
}

/** 我获得的授权（使用者） */
export function getReceivedLicenses(page = 1, size = 10) {
  return request.get('/license/received', { params: { page, size } })
}

/** 授权详情 */
export function getLicenseDetail(id: number) {
  return request.get(`/license/${id}`)
}

/** 使用者申请授权（免费直接生效，付费待支付） */
export function applyLicense(data: { workId: number; licenseType?: number }) {
  return request.post('/license/apply', data)
}

/** 授权支付（支付宝沙箱） */
export function payLicense(licenseId: number) {
  return request.post(`/pay/license/${licenseId}`)
}

/** 沙箱兜底确认授权已支付 */
export function confirmLicenseSandboxPaid(licenseId: number) {
  return request.put(`/license/${licenseId}/sandbox-paid`)
}
