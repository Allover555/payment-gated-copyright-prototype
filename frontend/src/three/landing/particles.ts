import * as THREE from 'three'

/**
 * 旅程粒子池：同一批粒子贯穿全片，在四个形态之间 GPU morph——
 * 混沌云（盗版乱象）→ 玉玺粒子壳（确权）→ 链道隧道壁（上链）→ 品牌字阵（生态）。
 * 所有插值在 vertex shader 内完成，CPU 每帧只更新少量 uniform。
 */

export const TUNNEL_Z_START = -26
export const TUNNEL_Z_END = -248
export const TUNNEL_RADIUS = 7.2
export const TUNNEL_CENTER_Y = 1.2
/** 终点视线落点（隧道出口正前方） */
export const LOGO_LOOK = new THREE.Vector3(0, 1.7, -286)
/** 品牌字阵中心（抬到上半屏，给 HTML 内容让出下半屏） */
export const LOGO_CENTER = new THREE.Vector3(0, 4.9, -286)

function chaosTargets(n: number): Float32Array {
  const out = new Float32Array(n * 3)
  for (let i = 0; i < n; i++) {
    // 以英雄区为中心的厚球壳，少量粒子甩向纵深
    const r = 8 + Math.pow(Math.random(), 0.7) * 16
    const theta = Math.random() * Math.PI * 2
    const phi = Math.acos(2 * Math.random() - 1)
    const j = i * 3
    out[j] = r * Math.sin(phi) * Math.cos(theta)
    out[j + 1] = r * Math.cos(phi) * 0.72 + 1.4
    out[j + 2] = r * Math.sin(phi) * Math.sin(theta) * 0.9 + 2 - Math.random() * 14
  }
  return out
}

function tunnelTargets(n: number): Float32Array {
  const out = new Float32Array(n * 3)
  const golden = Math.PI * (3 - Math.sqrt(5))
  for (let i = 0; i < n; i++) {
    const j = i * 3
    const t = i / n
    const z = TUNNEL_Z_START + (TUNNEL_Z_END - TUNNEL_Z_START) * t + (Math.random() - 0.5) * 3
    if (i % 16 === 0) {
      // 少量内部尘埃，飞行时制造纵深闪烁
      const r = 0.8 + Math.random() * 4.6
      const a = Math.random() * Math.PI * 2
      out[j] = Math.cos(a) * r
      out[j + 1] = Math.sin(a) * r * 0.8 + TUNNEL_CENTER_Y
      out[j + 2] = z
      continue
    }
    const angle = i * golden + Math.sin(z * 0.05) * 0.6
    const radius = TUNNEL_RADIUS + Math.sin(z * 0.085 + angle * 2.0) * 0.5 + Math.random() * 0.9
    out[j] = Math.cos(angle) * radius
    out[j + 1] = Math.sin(angle) * radius * 0.86 + TUNNEL_CENTER_Y
    out[j + 2] = z
  }
  return out
}

/** 离屏 canvas 绘制品牌字样并按像素采样为粒子目标位 */
function logoTargets(n: number): Float32Array {
  const W = 1280
  const H = 420
  const c = document.createElement('canvas')
  c.width = W
  c.height = H
  const ctx = c.getContext('2d', { willReadFrequently: true })!
  ctx.clearRect(0, 0, W, H)
  ctx.fillStyle = '#fff'
  ctx.strokeStyle = '#fff'

  // 左侧印章符号：印框 + 中央菱形确权块
  ctx.lineWidth = 16
  ctx.beginPath()
  ctx.roundRect(60, 70, 280, 280, 56)
  ctx.stroke()
  ctx.save()
  ctx.translate(200, 210)
  ctx.rotate(Math.PI / 4)
  ctx.fillRect(-62, -62, 124, 124)
  ctx.restore()

  // 「版权链」字阵
  ctx.font = '700 252px "Noto Serif SC", "Source Han Serif SC", "STZhongsong", "SimSun", serif'
  ctx.textAlign = 'center'
  ctx.textBaseline = 'middle'
  const chars = ['版', '权', '链']
  chars.forEach((ch, i) => {
    ctx.fillText(ch, 560 + i * 300, 218)
  })

  const data = ctx.getImageData(0, 0, W, H).data
  const candidates: number[] = []
  for (let y = 0; y < H; y += 2) {
    for (let x = 0; x < W; x += 2) {
      if (data[(y * W + x) * 4 + 3] > 110) candidates.push(x, y)
    }
  }

  const out = new Float32Array(n * 3)
  const scale = 16.5 / W
  const total = candidates.length / 2
  for (let i = 0; i < n; i++) {
    const pick = (Math.random() * total) | 0
    const px = candidates[pick * 2]
    const py = candidates[pick * 2 + 1]
    const j = i * 3
    out[j] = (px - W / 2) * scale + (Math.random() - 0.5) * 0.05
    out[j + 1] = (H / 2 - py) * scale + LOGO_CENTER.y + (Math.random() - 0.5) * 0.05
    out[j + 2] = LOGO_CENTER.z + (Math.random() - 0.5) * 0.6
  }
  return out
}

const VERT = /* glsl */ `
uniform float uPhase;
uniform float uTime;
uniform float uScatter;
uniform float uSize;
uniform float uPixelRatio;

attribute vec3 aChaos;
attribute vec3 aSeal;
attribute vec3 aTunnel;
attribute vec3 aLogo;
attribute float aRand;
attribute float aSize;
attribute float aMix;

varying float vAlpha;
varying float vMix;
varying float vGold;

float stag(float f, float r) {
  return smoothstep(0.0, 1.0, clamp((f - r * 0.35) / 0.65, 0.0, 1.0));
}

void main() {
  float f1 = stag(clamp(uPhase, 0.0, 1.0), aRand);
  float f2 = stag(clamp(uPhase - 1.0, 0.0, 1.0), fract(aRand * 7.31));
  float f3 = stag(clamp(uPhase - 2.0, 0.0, 1.0), fract(aRand * 3.97));

  vec3 pos = mix(aChaos, aSeal, f1);
  pos = mix(pos, aTunnel, f2);
  pos = mix(pos, aLogo, f3);

  // 形态切换瞬间的湍流爆发（中点最强）
  float burst = 4.0 * f1 * (1.0 - f1) + 4.0 * f2 * (1.0 - f2) + 4.0 * f3 * (1.0 - f3);

  // 各形态的基础呼吸幅度
  float baseWob = 0.55;
  baseWob = mix(baseWob, 0.07, f1);
  baseWob = mix(baseWob, 0.11, f2);
  baseWob = mix(baseWob, 0.045, f3);
  float wob = baseWob + burst * 1.8 + uScatter * 2.4;

  pos += vec3(
    sin(uTime * 0.72 + aRand * 61.0 + pos.y * 0.55),
    cos(uTime * 0.84 + aRand * 43.0 + pos.x * 0.5),
    sin(uTime * 0.6 + aRand * 29.0 + pos.z * 0.35)
  ) * 0.18 * wob;

  vec4 mv = modelViewMatrix * vec4(pos, 1.0);
  gl_Position = projectionMatrix * mv;

  // 玉玺壳阶段收敛亮度与尺寸，避免高密度叠加过曝
  float sealWeight = f1 * (1.0 - f2);
  float tunnelWeight = f2 * (1.0 - f3);
  float dist = max(-mv.z, 0.001);
  float sizeScale = mix(1.0, 0.58, sealWeight) * mix(1.0, 0.5, tunnelWeight) * mix(1.0, 0.66, f3);
  gl_PointSize = clamp(uSize * aSize * sizeScale * uPixelRatio * (340.0 / dist), 0.6, 17.0);

  // 距离衰减 + 贴脸淡出，避免穿行时糊屏
  vAlpha = clamp(exp(-dist * 0.0075), 0.0, 1.0) * smoothstep(0.9, 3.4, dist);
  vAlpha *= 0.55 + 0.45 * sin(uTime * (0.8 + aRand) + aRand * 40.0);
  vAlpha *= mix(1.0, 0.26, sealWeight);
  vAlpha *= mix(0.5, 1.0, f1); // 开场混沌雾化，避免满屏过曝
  vAlpha *= mix(1.0, 0.4, f3); // 字阵阶段压低叠加亮度，保住笔画细节
  vMix = aMix;
  vGold = step(0.88, aMix);
}
`

const FRAG = /* glsl */ `
uniform vec3 uColorA;
uniform vec3 uColorB;
uniform vec3 uColorC;
uniform float uOpacity;

varying float vAlpha;
varying float vMix;
varying float vGold;

void main() {
  vec2 uv = gl_PointCoord - 0.5;
  float d = length(uv);
  float disc = smoothstep(0.5, 0.08, d);
  float core = smoothstep(0.24, 0.0, d);

  vec3 col = mix(uColorA, uColorB, clamp(vMix * 1.15, 0.0, 1.0));
  col = mix(col, uColorC, vGold);
  col *= 0.55 + core * 1.6;

  float a = disc * vAlpha * uOpacity;
  if (a < 0.003) discard;
  gl_FragColor = vec4(col, a);
}
`

export class JourneyParticles {
  readonly points: THREE.Points
  readonly material: THREE.ShaderMaterial
  readonly uniforms: {
    uPhase: { value: number }
    uTime: { value: number }
    uScatter: { value: number }
    uSize: { value: number }
    uPixelRatio: { value: number }
    uOpacity: { value: number }
    uColorA: { value: THREE.Color }
    uColorB: { value: THREE.Color }
    uColorC: { value: THREE.Color }
  }

  constructor(count: number, sealTargets: Float32Array, pixelRatio: number) {
    const geometry = new THREE.BufferGeometry()
    // position 仅占位（实际位置由 morph 属性算出），但必须存在
    geometry.setAttribute('position', new THREE.BufferAttribute(new Float32Array(count * 3), 3))
    geometry.setAttribute('aChaos', new THREE.BufferAttribute(chaosTargets(count), 3))
    geometry.setAttribute('aSeal', new THREE.BufferAttribute(sealTargets, 3))
    geometry.setAttribute('aTunnel', new THREE.BufferAttribute(tunnelTargets(count), 3))
    geometry.setAttribute('aLogo', new THREE.BufferAttribute(logoTargets(count), 3))

    const rand = new Float32Array(count)
    const size = new Float32Array(count)
    const mixAttr = new Float32Array(count)
    for (let i = 0; i < count; i++) {
      rand[i] = Math.random()
      size[i] = 0.55 + Math.pow(Math.random(), 2.2) * 1.5
      mixAttr[i] = Math.random()
    }
    geometry.setAttribute('aRand', new THREE.BufferAttribute(rand, 1))
    geometry.setAttribute('aSize', new THREE.BufferAttribute(size, 1))
    geometry.setAttribute('aMix', new THREE.BufferAttribute(mixAttr, 1))
    geometry.boundingSphere = new THREE.Sphere(new THREE.Vector3(0, 0, -130), 320)

    this.uniforms = {
      uPhase: { value: 0 },
      uTime: { value: 0 },
      uScatter: { value: 0 },
      uSize: { value: 1.05 },
      uPixelRatio: { value: pixelRatio },
      uOpacity: { value: 1 },
      uColorA: { value: new THREE.Color(0x2ee8b5) },
      uColorB: { value: new THREE.Color(0x7fd8ff) },
      uColorC: { value: new THREE.Color(0xf6c66b) },
    }

    this.material = new THREE.ShaderMaterial({
      vertexShader: VERT,
      fragmentShader: FRAG,
      uniforms: this.uniforms,
      transparent: true,
      depthWrite: false,
      blending: THREE.AdditiveBlending,
    })

    this.points = new THREE.Points(geometry, this.material)
    this.points.frustumCulled = false
  }

  update(elapsed: number) {
    this.uniforms.uTime.value = elapsed
  }

  dispose() {
    this.points.geometry.dispose()
    this.material.dispose()
  }
}
