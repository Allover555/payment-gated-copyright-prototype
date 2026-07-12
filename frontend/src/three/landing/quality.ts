export interface QualityTier {
  /** 旅程粒子池数量 */
  particles: number
  /** 背景链网节点数 */
  networkNodes: number
  /** 链网光脉冲数量 */
  pulses: number
  /** 渲染像素比上限 */
  dpr: number
  /** 玉玺是否启用透射水晶材质（移动端降级为发光玉石） */
  transmission: boolean
}

export function detectQuality(): QualityTier {
  const coarse = window.matchMedia('(pointer: coarse)').matches
  const narrow = window.matchMedia('(max-width: 768px)').matches
  const isMobile = coarse || narrow || /Android|iPhone|iPad|Mobile/i.test(navigator.userAgent)

  if (isMobile) {
    return {
      particles: 7000,
      networkNodes: 110,
      pulses: 10,
      dpr: Math.min(window.devicePixelRatio || 1, 1.5),
      transmission: false,
    }
  }
  return {
    particles: 16000,
    networkNodes: 210,
    pulses: 22,
    dpr: Math.min(window.devicePixelRatio || 1, 2),
    transmission: true,
  }
}
