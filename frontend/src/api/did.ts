import request from '@/utils/request'

export function getDidDocument() {
  return request.get('/did/document')
}

export function issueCredential(workId: number) {
  return request.post(`/did/credential/issue/${workId}`)
}

export function verifyCredential(vc: any) {
  return request.post('/did/credential/verify', vc)
}

export function getWorkCredential(workId: number) {
  return request.get(`/did/credential/${workId}`)
}
