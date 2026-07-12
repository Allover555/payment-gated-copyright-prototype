import { describe, it, expect, beforeEach } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { useUserStore } from '../../stores/user'

describe('useUserStore', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
  })

  it('初始状态应为未登录', () => {
    const store = useUserStore()
    expect(store.token).toBe('')
    expect(store.userId).toBeNull()
    expect(store.role).toBe(0)
  })

  it('setLogin 应正确保存用户信息', () => {
    const store = useUserStore()
    store.setLogin({
      token: 'test-token-123',
      userId: 1,
      username: 'creator1',
      nickname: '创作者',
      role: 0,
    })

    expect(store.token).toBe('test-token-123')
    expect(store.userId).toBe(1)
    expect(store.username).toBe('creator1')
    expect(store.nickname).toBe('创作者')
    expect(store.role).toBe(0)

    // localStorage 持久化
    expect(localStorage.getItem('token')).toBe('test-token-123')
    const saved = JSON.parse(localStorage.getItem('userInfo')!)
    expect(saved.userId).toBe(1)
    expect(saved.role).toBe(0)
  })

  it('logout 应清除所有状态', () => {
    const store = useUserStore()
    store.setLogin({
      token: 'abc',
      userId: 2,
      username: 'user2',
      nickname: '测试',
      role: 1,
    })
    store.logout()

    expect(store.token).toBe('')
    expect(store.userId).toBeNull()
    expect(localStorage.getItem('token')).toBeNull()
    expect(localStorage.getItem('userInfo')).toBeNull()
  })

  it('创作者角色为 0，使用者角色为 1', () => {
    const store = useUserStore()
    store.setLogin({ token: 't', userId: 1, username: 'a', nickname: 'b', role: 0 })
    expect(store.role).toBe(0)
    store.setLogin({ token: 't', userId: 2, username: 'c', nickname: 'd', role: 1 })
    expect(store.role).toBe(1)
  })
})
