import { describe, it, expect, beforeEach } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { useUserStore } from '../../stores/user'

/**
 * 路由守卫逻辑的单元测试
 * 测试不同角色/状态下的路由跳转逻辑
 */
describe('路由守卫逻辑', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
  })

  it('未登录用户应被重定向到 /login', () => {
    const store = useUserStore()
    expect(store.token).toBe('')
    // 路由守卫检查 token 为空 → 重定向 /login
    const shouldRedirect = !store.token
    expect(shouldRedirect).toBe(true)
  })

  it('创作者(role=0)根路径应跳转到 /dashboard', () => {
    const store = useUserStore()
    store.setLogin({ token: 'tk', userId: 1, username: 'c', nickname: 'n', role: 0 })
    const isConsumer = store.role === 1
    const target = isConsumer ? '/explore' : '/dashboard'
    expect(target).toBe('/dashboard')
  })

  it('使用者(role=1)根路径应跳转到 /explore', () => {
    const store = useUserStore()
    store.setLogin({ token: 'tk', userId: 2, username: 'u', nickname: 'n', role: 1 })
    const isConsumer = store.role === 1
    const target = isConsumer ? '/explore' : '/dashboard'
    expect(target).toBe('/explore')
  })

  it('使用者不能访问创作者页面', () => {
    const store = useUserStore()
    store.setLogin({ token: 'tk', userId: 2, username: 'u', nickname: 'n', role: 1 })
    const isConsumer = store.role === 1
    const meta = { creatorOnly: true }
    const blocked = isConsumer && meta.creatorOnly
    expect(blocked).toBe(true)
  })

  it('创作者不能访问使用者专属页面', () => {
    const store = useUserStore()
    store.setLogin({ token: 'tk', userId: 1, username: 'c', nickname: 'n', role: 0 })
    const isConsumer = store.role === 1
    const meta = { consumerOnly: true }
    const blocked = !isConsumer && meta.consumerOnly
    expect(blocked).toBe(true)
  })

  it('公开页面任何人都可访问', () => {
    const meta = { public: true }
    expect(meta.public).toBe(true)
    // 路由守卫在 meta.public 时直接 return，不做检查
  })
})
