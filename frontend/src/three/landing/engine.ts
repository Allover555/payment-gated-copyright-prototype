import * as THREE from 'three'
import { RoomEnvironment } from 'three/addons/environments/RoomEnvironment.js'

export type UpdateFn = (dt: number, elapsed: number) => void

/**
 * Landing 专用渲染引擎：单 Canvas、单场景，
 * 负责 RAF 循环、resize、页面隐藏时自动暂停与资源释放。
 */
export class LandingEngine {
  readonly renderer: THREE.WebGLRenderer
  readonly scene: THREE.Scene
  readonly camera: THREE.PerspectiveCamera

  private clock = new THREE.Clock()
  private updates = new Set<UpdateFn>()
  private rafId = 0
  private running = false
  private disposed = false

  private onResizeBound = () => this.handleResize()
  private onVisibilityBound = () => {
    if (document.hidden) this.pause()
    else this.resume()
  }

  constructor(canvas: HTMLCanvasElement, dpr: number) {
    this.renderer = new THREE.WebGLRenderer({
      canvas,
      antialias: true,
      alpha: false,
      powerPreference: 'high-performance',
    })
    this.renderer.setPixelRatio(dpr)
    this.renderer.setSize(window.innerWidth, window.innerHeight, false)
    this.renderer.toneMapping = THREE.ACESFilmicToneMapping
    this.renderer.toneMappingExposure = 1.05

    this.scene = new THREE.Scene()
    this.scene.background = new THREE.Color(0x05080f)
    this.scene.fog = new THREE.FogExp2(0x05080f, 0.0075)

    this.camera = new THREE.PerspectiveCamera(
      58,
      window.innerWidth / window.innerHeight,
      0.1,
      420,
    )
    this.camera.position.set(0, 1.25, 26)

    // 给水晶/金属材质一个室内环境贴图，否则透射材质会显得呆板
    const pmrem = new THREE.PMREMGenerator(this.renderer)
    this.scene.environment = pmrem.fromScene(new RoomEnvironment(), 0.04).texture
    pmrem.dispose()

    window.addEventListener('resize', this.onResizeBound)
    document.addEventListener('visibilitychange', this.onVisibilityBound)
  }

  onUpdate(fn: UpdateFn) {
    this.updates.add(fn)
    return () => this.updates.delete(fn)
  }

  start() {
    if (this.running || this.disposed) return
    this.running = true
    this.clock.start()
    const loop = () => {
      if (!this.running) return
      this.rafId = requestAnimationFrame(loop)
      const dt = Math.min(this.clock.getDelta(), 0.05)
      const elapsed = this.clock.elapsedTime
      this.updates.forEach((fn) => fn(dt, elapsed))
      this.renderer.render(this.scene, this.camera)
    }
    loop()
  }

  pause() {
    this.running = false
    cancelAnimationFrame(this.rafId)
  }

  resume() {
    if (!this.disposed && !this.running) {
      this.clock.getDelta() // 丢弃隐藏期间累积的时间差
      this.start()
    }
  }

  private handleResize() {
    const w = window.innerWidth
    const h = window.innerHeight
    this.camera.aspect = w / h
    this.camera.updateProjectionMatrix()
    this.renderer.setSize(w, h, false)
  }

  dispose() {
    this.disposed = true
    this.pause()
    window.removeEventListener('resize', this.onResizeBound)
    document.removeEventListener('visibilitychange', this.onVisibilityBound)
    this.updates.clear()

    this.scene.traverse((obj) => {
      const mesh = obj as THREE.Mesh
      if (mesh.geometry) mesh.geometry.dispose()
      const mat = (mesh as THREE.Mesh).material as THREE.Material | THREE.Material[] | undefined
      if (Array.isArray(mat)) mat.forEach((m) => disposeMaterial(m))
      else if (mat) disposeMaterial(mat)
    })
    this.scene.environment?.dispose()
    this.renderer.dispose()
  }
}

function disposeMaterial(mat: THREE.Material) {
  Object.values(mat).forEach((v) => {
    if (v && typeof v === 'object' && 'isTexture' in v) (v as THREE.Texture).dispose()
  })
  mat.dispose()
}

/** 共享的径向辉光贴图（节点 / 脉冲 / 光晕通用） */
let glowTexture: THREE.CanvasTexture | null = null
export function getGlowTexture(): THREE.CanvasTexture {
  if (glowTexture) return glowTexture
  const c = document.createElement('canvas')
  c.width = c.height = 64
  const ctx = c.getContext('2d')!
  const g = ctx.createRadialGradient(32, 32, 0, 32, 32, 32)
  g.addColorStop(0, 'rgba(255,255,255,1)')
  g.addColorStop(0.25, 'rgba(255,255,255,0.6)')
  g.addColorStop(1, 'rgba(255,255,255,0)')
  ctx.fillStyle = g
  ctx.fillRect(0, 0, 64, 64)
  glowTexture = new THREE.CanvasTexture(c)
  return glowTexture
}
