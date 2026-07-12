import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../stores/user'
import router from '../router'

const request = axios.create({
  baseURL: '/api',
  timeout: 30000,
})

// 请求拦截：带上 Token
request.interceptors.request.use((config) => {
  const userStore = useUserStore()
  if (userStore.token) {
    config.headers.Authorization = `Bearer ${userStore.token}`
  }
  return config
})

// 响应拦截：统一错误处理
request.interceptors.response.use(
  (res) => {
    if (res.config.responseType === 'blob') {
      const contentType = String(res.headers['content-type'] || '')
      if (contentType.includes('application/json') && res.data instanceof Blob) {
        return res.data.text().then((text: string) => {
          const data = JSON.parse(text)
          ElMessage.error(data.msg || '请求失败')
          return Promise.reject(new Error(data.msg || '请求失败'))
        })
      }
      return res.data
    }

    const data = res.data
    if (data.code !== 200) {
      ElMessage.error(data.msg || '请求失败')
      return Promise.reject(new Error(data.msg))
    }
    return data
  },
  (err) => {
    if (err.response?.status === 401) {
      const userStore = useUserStore()
      userStore.logout()
      router.push('/login')
      ElMessage.error('登录已过期，请重新登录')
    } else {
      ElMessage.error(err.message || '网络错误')
    }
    return Promise.reject(err)
  }
)

export default request
