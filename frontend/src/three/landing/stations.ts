import * as THREE from 'three'
import { getGlowTexture } from './engine'
import { TUNNEL_CENTER_Y, TUNNEL_RADIUS } from './particles'

export interface StationDef {
  z: number
  color: number
  /** 业务语义：上传指纹 / 哈希上链 / 智能交易 / 维权存证 */
  key: string
}

export const STATION_DEFS: StationDef[] = [
  { z: -60, color: 0x7fd8ff, key: 'fingerprint' },
  { z: -110, color: 0x2ee8b5, key: 'chain' },
  { z: -160, color: 0xf6c66b, key: 'trade' },
  { z: -210, color: 0xff5e7a, key: 'defend' },
]

interface Station {
  ring: THREE.Mesh
  ringMaterial: THREE.MeshBasicMaterial
  halo: THREE.Sprite
  haloMaterial: THREE.SpriteMaterial
  baseOpacity: number
}

/** 隧道中的四道发光区块门环，镜头逼近时点亮 */
export class TunnelStations {
  readonly group = new THREE.Group()
  private stations: Station[] = []

  constructor() {
    STATION_DEFS.forEach((def) => {
      const ringMaterial = new THREE.MeshBasicMaterial({
        color: def.color,
        transparent: true,
        opacity: 0.3,
        blending: THREE.AdditiveBlending,
        depthWrite: false,
        side: THREE.DoubleSide,
      })
      const ring = new THREE.Mesh(
        new THREE.TorusGeometry(TUNNEL_RADIUS + 0.45, 0.075, 12, 96),
        ringMaterial,
      )
      ring.position.set(0, TUNNEL_CENTER_Y, def.z)
      ring.scale.y = 0.86

      const haloMaterial = new THREE.SpriteMaterial({
        map: getGlowTexture(),
        color: def.color,
        transparent: true,
        opacity: 0.16,
        blending: THREE.AdditiveBlending,
        depthWrite: false,
      })
      const halo = new THREE.Sprite(haloMaterial)
      halo.position.copy(ring.position)
      halo.scale.setScalar(10)

      this.group.add(ring, halo)
      this.stations.push({ ring, ringMaterial, halo, haloMaterial, baseOpacity: 0.3 })
    })
  }

  /** activations[i] ∈ 0..1，由时间轴驱动各站点的点亮程度 */
  setActivations(activations: number[]) {
    this.stations.forEach((st, i) => {
      const a = activations[i] ?? 0
      st.ringMaterial.opacity = st.baseOpacity + a * 0.7
      st.haloMaterial.opacity = 0.14 + a * 0.5
      const s = 1 + a * 0.06
      st.ring.scale.set(s, 0.86 * s, s)
    })
  }

  update(elapsed: number) {
    this.stations.forEach((st, i) => {
      st.ring.rotation.z = elapsed * 0.12 * (i % 2 === 0 ? 1 : -1)
    })
  }

  dispose() {
    this.stations.forEach((st) => {
      st.ring.geometry.dispose()
      st.ringMaterial.dispose()
      st.haloMaterial.dispose()
    })
  }
}
