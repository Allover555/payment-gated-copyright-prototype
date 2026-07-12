import request from '../utils/request'

export function registerApi(data: {
  username: string
  password: string
  nickname?: string
  role?: number
}) {
  return request.post('/auth/register', data)
}

export function loginApi(data: { username: string; password: string }) {
  return request.post('/auth/login', data)
}
