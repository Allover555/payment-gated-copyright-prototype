import { describe, it, expect } from 'vitest'
import { getDashboardStats, getDashboardTrend, getTypeDistribution } from '../../api/work'

/**
 * API 模块测试 - 验证 API 函数导出和类型正确
 */
describe('work API 模块', () => {
  it('getDashboardStats 应为函数', () => {
    expect(typeof getDashboardStats).toBe('function')
  })

  it('getDashboardTrend 应为函数', () => {
    expect(typeof getDashboardTrend).toBe('function')
  })

  it('getTypeDistribution 应为函数', () => {
    expect(typeof getTypeDistribution).toBe('function')
  })
})
