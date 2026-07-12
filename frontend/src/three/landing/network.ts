import * as THREE from 'three'
import { getGlowTexture } from './engine'

/**
 * 背景粒子链网：环绕整条 Z 走廊的节点 + 连线 + 沿边传播的光脉冲。
 * 英雄区它是纵深背景，镜头推进后观众便穿行其间——链网即隧道外壁。
 */
export class ChainNetwork {
  readonly group = new THREE.Group()

  private nodes: THREE.Vector3[] = []
  private adjacency: number[][] = []
  private edges: Array<[number, number]> = []

  private nodePoints: THREE.Points
  private lines: THREE.LineSegments
  private lineMaterial: THREE.LineBasicMaterial
  private nodeMaterial: THREE.PointsMaterial

  private pulsePoints: THREE.Points
  private pulseMaterial: THREE.PointsMaterial
  private pulseGeo: THREE.BufferGeometry
  private pulses: Array<{ from: number; to: number; t: number; speed: number }> = []

  /** 整体能量（线亮度 / 脉冲速度），上链段调高 */
  intensity = 1

  constructor(nodeCount: number, pulseCount: number) {
    // —— 节点：圆柱壳分布，包住隧道 ——
    for (let i = 0; i < nodeCount; i++) {
      const z = 30 - Math.random() * 290
      const radius = 13 + Math.random() * 27
      const angle = Math.random() * Math.PI * 2
      this.nodes.push(
        new THREE.Vector3(Math.cos(angle) * radius, Math.sin(angle) * radius * 0.85 + 1.2, z),
      )
    }

    // —— 邻近连边（每节点封顶 4 条）——
    const maxDist = 14
    const degree = new Array(nodeCount).fill(0)
    this.adjacency = Array.from({ length: nodeCount }, () => [])
    for (let i = 0; i < nodeCount; i++) {
      for (let j = i + 1; j < nodeCount; j++) {
        if (degree[i] >= 4) break
        if (degree[j] >= 4) continue
        if (this.nodes[i].distanceTo(this.nodes[j]) < maxDist) {
          this.edges.push([i, j])
          this.adjacency[i].push(j)
          this.adjacency[j].push(i)
          degree[i]++
          degree[j]++
        }
      }
    }

    // —— 节点渲染 ——
    const nodePos = new Float32Array(nodeCount * 3)
    this.nodes.forEach((p, i) => p.toArray(nodePos, i * 3))
    const nodeGeo = new THREE.BufferGeometry()
    nodeGeo.setAttribute('position', new THREE.BufferAttribute(nodePos, 3))
    this.nodeMaterial = new THREE.PointsMaterial({
      size: 0.55,
      map: getGlowTexture(),
      color: 0x49e0b6,
      transparent: true,
      opacity: 0.85,
      depthWrite: false,
      blending: THREE.AdditiveBlending,
      sizeAttenuation: true,
    })
    this.nodePoints = new THREE.Points(nodeGeo, this.nodeMaterial)

    // —— 连线渲染 ——
    const linePos = new Float32Array(this.edges.length * 6)
    this.edges.forEach(([a, b], i) => {
      this.nodes[a].toArray(linePos, i * 6)
      this.nodes[b].toArray(linePos, i * 6 + 3)
    })
    const lineGeo = new THREE.BufferGeometry()
    lineGeo.setAttribute('position', new THREE.BufferAttribute(linePos, 3))
    this.lineMaterial = new THREE.LineBasicMaterial({
      color: 0x1f9b7e,
      transparent: true,
      opacity: 0.16,
      blending: THREE.AdditiveBlending,
      depthWrite: false,
    })
    this.lines = new THREE.LineSegments(lineGeo, this.lineMaterial)

    // —— 光脉冲：一笔笔“存证广播”沿边奔跑 ——
    this.pulseGeo = new THREE.BufferGeometry()
    this.pulseGeo.setAttribute(
      'position',
      new THREE.BufferAttribute(new Float32Array(pulseCount * 3), 3),
    )
    this.pulseMaterial = new THREE.PointsMaterial({
      size: 1.5,
      map: getGlowTexture(),
      color: 0x9ffce2,
      transparent: true,
      opacity: 0.95,
      depthWrite: false,
      blending: THREE.AdditiveBlending,
      sizeAttenuation: true,
    })
    this.pulsePoints = new THREE.Points(this.pulseGeo, this.pulseMaterial)

    for (let i = 0; i < pulseCount; i++) {
      this.pulses.push(this.spawnPulse())
    }

    this.group.add(this.lines, this.nodePoints, this.pulsePoints)
  }

  private spawnPulse(from?: number) {
    let a = from ?? (Math.random() * this.nodes.length) | 0
    if (!this.adjacency[a]?.length) {
      const withEdges = this.adjacency.map((l, i) => (l.length ? i : -1)).filter((i) => i >= 0)
      a = withEdges.length ? withEdges[(Math.random() * withEdges.length) | 0] : 0
    }
    const neighbors = this.adjacency[a] ?? []
    const b = neighbors.length ? neighbors[(Math.random() * neighbors.length) | 0] : a
    return { from: a, to: b, t: Math.random() * 0.4, speed: 0.35 + Math.random() * 0.6 }
  }

  update(dt: number) {
    const pos = this.pulseGeo.getAttribute('position') as THREE.BufferAttribute
    const tmp = new THREE.Vector3()
    this.pulses.forEach((pulse, i) => {
      pulse.t += dt * pulse.speed * this.intensity
      if (pulse.t >= 1) {
        // 抵达节点后沿邻边继续传播
        const next = this.spawnPulse(pulse.to)
        pulse.from = next.from
        pulse.to = next.to
        pulse.t = 0
        pulse.speed = next.speed
      }
      tmp.lerpVectors(this.nodes[pulse.from], this.nodes[pulse.to], pulse.t)
      pos.setXYZ(i, tmp.x, tmp.y, tmp.z)
    })
    pos.needsUpdate = true

    this.lineMaterial.opacity = 0.13 + 0.1 * (this.intensity - 1) + 0.03 * Math.sin(performance.now() * 0.0011)
  }

  dispose() {
    this.nodePoints.geometry.dispose()
    this.lines.geometry.dispose()
    this.pulseGeo.dispose()
    this.nodeMaterial.dispose()
    this.lineMaterial.dispose()
    this.pulseMaterial.dispose()
  }
}
