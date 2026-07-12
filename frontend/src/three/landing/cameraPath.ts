import * as THREE from 'three'
import { LOGO_LOOK } from './particles'

/**
 * 一镜到底的相机轨道：英雄区驻足 → 探入隧道左右穿梭 → 抵达品牌字阵前。
 * 站点处回正穿环，站点之间轻微摆动，制造“穿行”而非“平推”的体感。
 */
const PATH_POINTS: THREE.Vector3[] = [
  new THREE.Vector3(0, 2.15, 20),
  new THREE.Vector3(0, 1.95, 8),
  new THREE.Vector3(1.7, 1.55, -24),
  new THREE.Vector3(0, 1.2, -60),
  new THREE.Vector3(-2.3, 0.95, -85),
  new THREE.Vector3(0, 1.2, -110),
  new THREE.Vector3(2.3, 1.55, -135),
  new THREE.Vector3(0, 1.2, -160),
  new THREE.Vector3(-2.1, 1.0, -185),
  new THREE.Vector3(0, 1.2, -210),
  new THREE.Vector3(0, 1.3, -236),
  new THREE.Vector3(0, 1.5, -262),
  new THREE.Vector3(0, 1.7, -274),
]

export class CameraRig {
  readonly curve = new THREE.CatmullRomCurve3(PATH_POINTS, false, 'centripetal', 0.5)

  /** 由 GSAP 时间轴驱动 */
  readonly state = { t: 0, shake: 0 }
  /** 鼠标视差目标值（Landing 每帧 lerp 平滑） */
  mouseX = 0
  mouseY = 0

  private camera: THREE.PerspectiveCamera
  private pos = new THREE.Vector3()
  private ahead = new THREE.Vector3()
  private look = new THREE.Vector3()
  private smoothedMouse = new THREE.Vector2()

  constructor(camera: THREE.PerspectiveCamera) {
    this.camera = camera
  }

  /** 找到轨道上最接近指定 z 的弧长参数（z 沿轨道单调递减） */
  tAtZ(z: number): number {
    let lo = 0
    let hi = 1
    for (let i = 0; i < 40; i++) {
      const mid = (lo + hi) / 2
      if (this.curve.getPointAt(mid).z > z) lo = mid
      else hi = mid
    }
    return (lo + hi) / 2
  }

  apply(dt: number) {
    const t = THREE.MathUtils.clamp(this.state.t, 0, 1)
    this.curve.getPointAt(t, this.pos)
    this.curve.getPointAt(Math.min(t + 0.045, 1), this.ahead)

    // 接近终点时视线锁定隧道出口正前方
    const finalBlend = THREE.MathUtils.smoothstep(t, 0.92, 1)
    this.look.lerpVectors(this.ahead, LOGO_LOOK, finalBlend)

    // 鼠标视差（隧道内减弱，避免破坏穿环）
    const k = 1 - Math.exp(-dt * 6)
    this.smoothedMouse.x += (this.mouseX - this.smoothedMouse.x) * k
    this.smoothedMouse.y += (this.mouseY - this.smoothedMouse.y) * k
    const parallax = 0.75 - 0.45 * THREE.MathUtils.smoothstep(t, 0.08, 0.3)
    this.pos.x += this.smoothedMouse.x * parallax
    this.pos.y += this.smoothedMouse.y * parallax * 0.5

    if (this.state.shake > 0) {
      this.pos.x += (Math.random() - 0.5) * this.state.shake
      this.pos.y += (Math.random() - 0.5) * this.state.shake
    }

    this.camera.position.copy(this.pos)
    this.camera.lookAt(this.look)
  }
}
