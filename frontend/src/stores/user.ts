import { defineStore } from 'pinia'
import { ref } from 'vue'

function loadUserInfo() {
  try {
    const raw = localStorage.getItem('userInfo')
    return raw ? JSON.parse(raw) : null
  } catch { return null }
}

export const useUserStore = defineStore('user', () => {
  const saved = loadUserInfo()
  const token = ref(localStorage.getItem('token') || '')
  const userId = ref<number | null>(saved?.userId ?? null)
  const username = ref(saved?.username ?? '')
  const nickname = ref(saved?.nickname ?? '')
  const role = ref<number>(saved?.role ?? 0)

  function setLogin(data: {
    token: string
    userId: number
    username: string
    nickname: string
    role: number
  }) {
    token.value = data.token
    userId.value = data.userId
    username.value = data.username
    nickname.value = data.nickname
    role.value = data.role
    localStorage.setItem('token', data.token)
    localStorage.setItem('userInfo', JSON.stringify({
      userId: data.userId,
      username: data.username,
      nickname: data.nickname,
      role: data.role,
    }))
  }

  function logout() {
    token.value = ''
    userId.value = null
    username.value = ''
    nickname.value = ''
    role.value = 0
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
  }

  return { token, userId, username, nickname, role, setLogin, logout }
})
