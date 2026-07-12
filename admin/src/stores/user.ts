import { defineStore } from 'pinia'
import { ref } from 'vue'

const TOKEN_KEY = 'admin_token'
const USER_KEY = 'admin_user'

interface UserInfo {
  userId: number
  username: string
  nickname: string
  role: number
}

export const useUserStore = defineStore('admin-user', () => {
  const token = ref<string>(localStorage.getItem(TOKEN_KEY) || '')

  const userRaw = localStorage.getItem(USER_KEY)
  const userInfo = ref<UserInfo | null>(userRaw ? JSON.parse(userRaw) : null)

  function setLogin(data: { token: string; userId: number; username: string; nickname: string; role: number }) {
    token.value = data.token
    userInfo.value = {
      userId: data.userId,
      username: data.username,
      nickname: data.nickname,
      role: data.role,
    }
    localStorage.setItem(TOKEN_KEY, data.token)
    localStorage.setItem(USER_KEY, JSON.stringify(userInfo.value))
  }

  function logout() {
    token.value = ''
    userInfo.value = null
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
  }

  return { token, userInfo, setLogin, logout }
})
