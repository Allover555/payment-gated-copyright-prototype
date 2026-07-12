import * as THREE from 'three'
import { MeshSurfaceSampler } from 'three/addons/math/MeshSurfaceSampler.js'

/**
 * 数字玉玺：翡翠水晶质感的方印 —— 印台（四棱台）+ 印肩 + 印颈 + 水晶印纽。
 * 同一套几何既用于实体网格，也用于粒子表面采样（粒子壳与实体重合）。
 */

interface SealPart {
  geometry: THREE.BufferGeometry
  /** 几何在玉玺局部空间中的变换 */
  matrix: THREE.Matrix4
  /** 表面采样权重（近似表面积占比） */
  weight: number
}

const SEAL_SCALE = 1.35

function buildSealParts(): SealPart[] {
  const m = (x: number, y: number, z: number, rotY = 0) =>
    new THREE.Matrix4().compose(
      new THREE.Vector3(x, y, z),
      new THREE.Quaternion().setFromEuler(new THREE.Euler(0, rotY, 0)),
      new THREE.Vector3(1, 1, 1),
    )
  const knobMatrix = new THREE.Matrix4().compose(
    new THREE.Vector3(0, 3.18, 0),
    new THREE.Quaternion(),
    new THREE.Vector3(1, 1.42, 1),
  )
  return [
    { geometry: new THREE.CylinderGeometry(1.5, 1.72, 1.4, 4, 1), matrix: m(0, 0.7, 0, Math.PI / 4), weight: 0.42 },
    { geometry: new THREE.CylinderGeometry(0.62, 1.0, 0.42, 4, 1), matrix: m(0, 1.61, 0, Math.PI / 4), weight: 0.18 },
    { geometry: new THREE.CylinderGeometry(0.34, 0.42, 0.5, 24, 1), matrix: m(0, 2.07, 0), weight: 0.1 },
    { geometry: new THREE.OctahedronGeometry(0.74, 0), matrix: knobMatrix, weight: 0.3 },
  ]
}

/** 在玉玺表面采样 n 个点（世界坐标，含悬浮高度偏移由调用方处理） */
export function sampleSealSurface(n: number, hoverY: number): Float32Array {
  const parts = buildSealParts()
  const out = new Float32Array(n * 3)
  const pos = new THREE.Vector3()
  let offset = 0

  parts.forEach((part, idx) => {
    const count = idx === parts.length - 1 ? n - offset : Math.floor(n * part.weight)
    const mesh = new THREE.Mesh(part.geometry)
    const sampler = new MeshSurfaceSampler(mesh).build()
    for (let i = 0; i < count; i++) {
      sampler.sample(pos)
      pos.applyMatrix4(part.matrix)
      pos.multiplyScalar(SEAL_SCALE)
      const j = (offset + i) * 3
      out[j] = pos.x
      out[j + 1] = pos.y + hoverY
      out[j + 2] = pos.z
    }
    offset += count
    part.geometry.dispose()
  })
  return out
}

/** 印面纹样：鎏金印框 + 篆韵「證」字（也用于地面光纹） */
export function createSealFaceTexture(): THREE.CanvasTexture {
  const size = 512
  const c = document.createElement('canvas')
  c.width = c.height = size
  const ctx = c.getContext('2d')!
  ctx.clearRect(0, 0, size, size)

  const gold = ctx.createLinearGradient(0, size, size, 0)
  gold.addColorStop(0, '#d9a73e')
  gold.addColorStop(1, '#f6d188')

  // 印框
  ctx.strokeStyle = gold
  ctx.lineWidth = 26
  roundRect(ctx, 42, 42, size - 84, size - 84, 58)
  ctx.stroke()

  // 内框细线
  ctx.lineWidth = 6
  roundRect(ctx, 92, 92, size - 184, size - 184, 34)
  ctx.stroke()

  // 「證」字
  ctx.fillStyle = gold
  ctx.font = '700 230px "Noto Serif SC", "Source Han Serif SC", "STZhongsong", "KaiTi", "SimSun", serif'
  ctx.textAlign = 'center'
  ctx.textBaseline = 'middle'
  ctx.fillText('證', size / 2, size / 2 + 14)

  const tex = new THREE.CanvasTexture(c)
  tex.colorSpace = THREE.SRGBColorSpace
  tex.anisotropy = 4
  return tex
}

function roundRect(ctx: CanvasRenderingContext2D, x: number, y: number, w: number, h: number, r: number) {
  ctx.beginPath()
  ctx.moveTo(x + r, y)
  ctx.arcTo(x + w, y, x + w, y + h, r)
  ctx.arcTo(x + w, y + h, x, y + h, r)
  ctx.arcTo(x, y + h, x, y, r)
  ctx.arcTo(x, y, x + w, y, r)
  ctx.closePath()
}

export class SealMesh {
  readonly group = new THREE.Group()
  readonly crystalMaterial: THREE.MeshPhysicalMaterial | THREE.MeshStandardMaterial
  readonly goldMaterial: THREE.MeshStandardMaterial

  /** 盖印特效（世界空间，不随玉玺浮动） */
  readonly fxGroup = new THREE.Group()
  readonly rings: THREE.Mesh[] = []
  readonly groundGlyph: THREE.Mesh
  readonly flashLight: THREE.PointLight

  constructor(useTransmission: boolean) {
    if (useTransmission) {
      this.crystalMaterial = new THREE.MeshPhysicalMaterial({
        color: 0xaef3dd,
        metalness: 0,
        roughness: 0.1,
        transmission: 0.94,
        thickness: 2.2,
        ior: 1.45,
        attenuationColor: new THREE.Color(0x00b894),
        attenuationDistance: 4.2,
        clearcoat: 0.6,
        clearcoatRoughness: 0.16,
        envMapIntensity: 1.05,
        emissive: new THREE.Color(0x0a4435),
        emissiveIntensity: 1.0,
        transparent: true,
      })
    } else {
      this.crystalMaterial = new THREE.MeshStandardMaterial({
        color: 0x3ad6ab,
        metalness: 0.1,
        roughness: 0.22,
        emissive: 0x0b4a3a,
        emissiveIntensity: 0.9,
        transparent: true,
        opacity: 0.96,
        envMapIntensity: 1.1,
      })
    }

    this.goldMaterial = new THREE.MeshStandardMaterial({
      color: 0xe8b54d,
      metalness: 1,
      roughness: 0.28,
      emissive: 0x6b4e16,
      emissiveIntensity: 0.35,
      transparent: true,
    })

    buildSealParts().forEach((part) => {
      const mesh = new THREE.Mesh(part.geometry, this.crystalMaterial)
      mesh.applyMatrix4(part.matrix)
      this.group.add(mesh)
    })

    // 印肩鎏金方环
    const band = new THREE.Mesh(new THREE.TorusGeometry(1.06, 0.05, 10, 4), this.goldMaterial)
    band.rotation.x = Math.PI / 2
    band.rotation.z = Math.PI / 4
    band.position.y = 1.42
    this.group.add(band)

    this.group.scale.setScalar(SEAL_SCALE)

    // ---- 盖印特效 ----
    const faceTex = createSealFaceTexture()

    const ringColors = [0x2ee8b5, 0x2ee8b5, 0xf6c66b]
    ringColors.forEach((color) => {
      const ring = new THREE.Mesh(
        new THREE.RingGeometry(0.96, 1.0, 72),
        new THREE.MeshBasicMaterial({
          color,
          transparent: true,
          opacity: 0,
          blending: THREE.AdditiveBlending,
          depthWrite: false,
          side: THREE.DoubleSide,
        }),
      )
      ring.rotation.x = -Math.PI / 2
      ring.position.y = 0.04
      this.rings.push(ring)
      this.fxGroup.add(ring)
    })

    this.groundGlyph = new THREE.Mesh(
      new THREE.PlaneGeometry(3.4, 3.4),
      new THREE.MeshBasicMaterial({
        map: faceTex,
        transparent: true,
        opacity: 0,
        blending: THREE.AdditiveBlending,
        depthWrite: false,
      }),
    )
    this.groundGlyph.rotation.x = -Math.PI / 2
    this.groundGlyph.position.y = 0.02
    this.groundGlyph.scale.setScalar(SEAL_SCALE)
    this.fxGroup.add(this.groundGlyph)

    this.flashLight = new THREE.PointLight(0x2ee8b5, 0, 30, 1.6)
    this.flashLight.position.set(0, 1.8, 2.4)
    this.fxGroup.add(this.flashLight)
  }

  /** 溶解进度 0..1：透明度衰减 + 轻微膨胀，交给粒子壳接管 */
  setDissolve(v: number) {
    const opacity = 1 - v
    this.crystalMaterial.opacity = opacity * (this.crystalMaterial instanceof THREE.MeshPhysicalMaterial ? 1 : 0.96)
    this.goldMaterial.opacity = opacity
    const s = SEAL_SCALE * (1 + v * 0.55)
    this.group.scale.setScalar(s)
    this.group.visible = v < 0.995
  }

  dispose() {
    const glyphMat = this.groundGlyph.material as THREE.MeshBasicMaterial
    glyphMat.map?.dispose()
  }
}
