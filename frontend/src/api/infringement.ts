import request from '../utils/request'

/** 提交侵权举报 */
export function reportInfringement(data: { suspectHash: string }) {
  return request.post('/infringement/report', data)
}

/** 我的举报记录 */
export function getMyInfringements(page = 1, size = 10) {
  return request.get('/infringement/my', { params: { page, size } })
}

/** 举报详情 */
export function getInfringementDetail(id: number) {
  return request.get(`/infringement/${id}`)
}

/** 上传图片进行pHash相似度检测 */
export function detectByImage(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/infringement/detect', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}

/** 上传音频进行指纹相似度检测 */
export function detectByAudio(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/infringement/detect-audio', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}
