import { request } from '@/utils/request'

export interface LoginParams {
  username: string
  password: string
}

export interface LoginResult {
  token: string
  userId: number
  username: string
  nickname: string
  role: number
}

export const loginApi = (data: LoginParams) =>
  request<LoginResult>({ url: '/auth/login', method: 'post', data })
