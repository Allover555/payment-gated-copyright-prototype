import request from '../utils/request'

/** 发起转让 */
export function createTransfer(data: {
  workId: number
  buyerId: number
  price: number
}) {
  return request.post('/transfer', data)
}

/** 确认转让（支付完成后） */
export function confirmTransfer(id: number) {
  return request.put(`/transfer/${id}/confirm`)
}

/** 沙箱兜底确认已支付 */
export function confirmSandboxPaid(id: number) {
  return request.put(`/transfer/${id}/sandbox-paid`)
}

/** 取消转让 */
export function cancelTransfer(id: number) {
  return request.put(`/transfer/${id}/cancel`)
}

/** 我的转让记录 */
export function getMyTransfers(page = 1, size = 10) {
  return request.get('/transfer/my', { params: { page, size } })
}

/** 转让详情 */
export function getTransferDetail(id: number) {
  return request.get(`/transfer/${id}`)
}

/** 创建支付宝支付 */
export function createAlipay(transferId: number) {
  return request.post(`/pay/create/${transferId}`)
}
