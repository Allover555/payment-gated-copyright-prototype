import request from '@/utils/request'

export function getProfile() {
  return request.get('/user/profile')
}

export function getUserCard(userId: number) {
  return request.get(`/user/${userId}/card`)
}
