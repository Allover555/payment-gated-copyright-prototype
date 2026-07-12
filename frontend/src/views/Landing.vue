<template>
  <div ref="rootEl" class="landing" :class="{ 'landing--static': isStatic }">
    <canvas v-if="!isStatic" ref="canvasEl" class="landing__canvas"></canvas>
    <div v-else class="landing__static-bg" aria-hidden="true"></div>

    <!-- 顶栏 -->
    <header class="landing__nav">
      <BrandLogo :size="36" />
      <nav class="landing__nav-actions">
        <RouterLink to="/verify" class="nav-link">证书验证</RouterLink>
        <RouterLink :to="workspaceTarget" class="nav-btn">
          {{ isLogged ? '进入工作台' : '登录 / 注册' }}
        </RouterLink>
      </nav>
    </header>

    <!-- 滚动旅程占位（撑出 620vh 的运镜行程） -->
    <div ref="stageEl" class="landing__stage" aria-hidden="true"></div>

    <!-- 第一幕：英雄区 -->
    <section class="ly ly-hero" ref="heroEl">
      <p class="hero-eyebrow" ref="eyebrowEl">BLOCKCHAIN · COPYRIGHT · NOTARIZATION</p>
      <h1 class="hero-title" ref="titleEl">方寸之印 · 万链为证</h1>
      <p class="hero-sub" ref="subEl">
        数字版权保护平台 —— 哈希指纹 · 区块链存证 · 智能交易 · 全链路维权
      </p>
      <div class="hero-ctas" ref="ctasEl">
        <RouterLink class="btn btn--primary" :to="workspaceTarget">开始存证</RouterLink>
        <button class="btn btn--ghost" type="button" @click="enterJourney">开启确权之旅</button>
      </div>
      <div class="hero-scrollhint" ref="hintEl">
        <span class="mouse"><i></i></span>
        <span>滚动，沉入链中</span>
      </div>
    </section>

    <!-- 第二幕：隧道站点 -->
    <section class="ly ly-stations">
      <article
        v-for="(s, i) in stationCopy"
        :key="s.no"
        :ref="(el) => setStationRef(el, i)"
        class="station-card"
        :class="i % 2 ? 'station-card--right' : 'station-card--left'"
        :style="{ '--st-color': s.color }"
      >
        <div class="station-card__no">{{ s.no }} / {{ s.en }}</div>
        <h2>{{ s.title }}</h2>
        <p>{{ s.desc }}</p>
      </article>
    </section>

    <!-- 终章 -->
    <section class="ly ly-finale" ref="finaleEl">
      <p class="finale-kicker">EVERY CREATION, ON CHAIN</p>
      <p class="finale-slogan">每一份创作，都值得被时间铭刻</p>
      <div class="finale-stats">
        <div v-for="(st, i) in stats" :key="st.label" class="finale-stat">
          <b :ref="(el) => setCounterRef(el, i)">0</b>
          <span>{{ st.label }}</span>
        </div>
      </div>
      <div class="finale-ctas">
        <RouterLink class="btn btn--primary" :to="workspaceTarget">开始存证</RouterLink>
        <RouterLink class="btn btn--ghost" to="/verify">验证一份证书</RouterLink>
      </div>
    </section>

    <!-- 穿环过场闪光 -->
    <div class="ly-flash" ref="flashEl" aria-hidden="true"></div>

    <!-- 右侧进度轨 -->
    <aside class="ly-rail" ref="railEl">
      <button
        v-for="(dot, i) in railDots"
        :key="dot"
        type="button"
        :class="{ active: railActive === i }"
        @click="jumpTo(i)"
      >
        <i></i><em>{{ dot }}</em>
      </button>
    </aside>

    <!-- 旅程之后的常规内容 -->
    <div class="landing__after" ref="afterEl">
      <section class="features">
        <h2 class="features__head">链上四件事，护住一件作品</h2>
        <div class="features__grid">
          <div v-for="f in features" :key="f.title" class="feature-card">
            <el-icon :size="26"><component :is="f.icon" /></el-icon>
            <h3>{{ f.title }}</h3>
            <p>{{ f.desc }}</p>
          </div>
        </div>
      </section>

      <footer class="landing__footer">
        <div class="landing__footer-inner">
          <BrandLogo :size="30" />
          <nav>
            <RouterLink to="/login">登录</RouterLink>
            <RouterLink to="/register">注册</RouterLink>
            <RouterLink to="/verify">证书验证</RouterLink>
          </nav>
        </div>
        <p class="landing__footer-note">© 2026 版权链 · 数字版权保护平台 — 区块链毕业设计作品</p>
      </footer>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { gsap } from 'gsap'
import { ScrollTrigger } from 'gsap/ScrollTrigger'
import { ScrollToPlugin } from 'gsap/ScrollToPlugin'
import { SplitText } from 'gsap/SplitText'
import { ScrambleTextPlugin } from 'gsap/ScrambleTextPlugin'
import { AmbientLight, DirectionalLight, PointLight } from 'three'
import '@fontsource/noto-serif-sc/600.css'
import '@fontsource/noto-serif-sc/700.css'
import BrandLogo from '../components/BrandLogo.vue'
import { useUserStore } from '../stores/user'
import { detectQuality } from '../three/landing/quality'
import { LandingEngine } from '../three/landing/engine'
import { JourneyParticles } from '../three/landing/particles'
import { ChainNetwork } from '../three/landing/network'
import { SealMesh, sampleSealSurface } from '../three/landing/sealMesh'
import { TunnelStations, STATION_DEFS } from '../three/landing/stations'
import { CameraRig } from '../three/landing/cameraPath'

gsap.registerPlugin(ScrollTrigger, ScrollToPlugin, SplitText, ScrambleTextPlugin)

const SEAL_HOVER_Y = 0.95
/** 玉玺祭坛整体下沉量，让首屏文字与玉玺上下分区 */
const SEAL_BASE_Y = -5

// ---------- 文案 ----------
const stationCopy = [
  {
    no: '01',
    en: 'FINGERPRINT',
    color: '#7fd8ff',
    title: '上传 · 数字指纹',
    desc: '作品上传的瞬间，SHA-256 数字指纹即刻生成。内容的唯一性，自此被锚定。',
  },
  {
    no: '02',
    en: 'ON-CHAIN',
    color: '#2ee8b5',
    title: '上链 · 不可篡改',
    desc: '指纹与时间戳写入区块，分布式账本共同见证——没有任何人能改写这段历史。',
  },
  {
    no: '03',
    en: 'SMART TRADE',
    color: '#f6c66b',
    title: '交易 · 智能授权',
    desc: '智能合约自动执行授权与分账，每一次流转都有迹可循、有据可依。',
  },
  {
    no: '04',
    en: 'EVIDENCE',
    color: '#ff5e7a',
    title: '维权 · 铁证如山',
    desc: '侵权取证一键固化上链，证据可验可溯。创作者维权，不再举证无门。',
  },
]

const stats = [
  { label: '已确权作品', value: 12860 },
  { label: '链上存证笔数', value: 48200 },
  { label: '维权成功案例', value: 462 },
]

const features = [
  { icon: 'Stamp', title: '确权存证', desc: '上传即生成数字指纹，链上颁发存证证书，确权一步到位。' },
  { icon: 'Sell', title: '智能交易', desc: '授权、转让全程由智能合约驱动，资金与版权同步交割。' },
  { icon: 'Aim', title: '侵权维权', desc: '侵权线索固化为链上证据，维权流程全程留痕可追溯。' },
  { icon: 'Medal', title: 'DID 身份', desc: '去中心化身份贯穿创作生涯，作品与作者永久绑定。' },
]

const railDots = ['序章', '指纹', '上链', '交易', '维权', '终章']

// ---------- 状态 ----------
const userStore = useUserStore()
const isLogged = computed(() => !!userStore.token)
const workspaceTarget = computed(() =>
  isLogged.value ? (userStore.role === 1 ? '/explore' : '/dashboard') : '/login',
)

const rootEl = ref<HTMLElement>()
const canvasEl = ref<HTMLCanvasElement>()
const stageEl = ref<HTMLElement>()
const heroEl = ref<HTMLElement>()
const eyebrowEl = ref<HTMLElement>()
const titleEl = ref<HTMLElement>()
const subEl = ref<HTMLElement>()
const ctasEl = ref<HTMLElement>()
const hintEl = ref<HTMLElement>()
const finaleEl = ref<HTMLElement>()
const railEl = ref<HTMLElement>()
const afterEl = ref<HTMLElement>()
const flashEl = ref<HTMLElement>()

const stationEls: (HTMLElement | null)[] = [null, null, null, null]
function setStationRef(el: unknown, i: number) {
  stationEls[i] = (el as HTMLElement) ?? null
}
const counterEls: (HTMLElement | null)[] = [null, null, null]
function setCounterRef(el: unknown, i: number) {
  counterEls[i] = (el as HTMLElement) ?? null
}

const railActive = ref(0)

/** 仅在 WebGL 不可用时回退静态海报；reduced-motion 用户跳过序章但保留滚动驱动的旅程 */
const prefersReduced =
  typeof window !== 'undefined' && window.matchMedia('(prefers-reduced-motion: reduce)').matches
const isStatic = ref(false)

// ---------- 运行时 ----------
let engine: LandingEngine | null = null
let particles: JourneyParticles | null = null
let network: ChainNetwork | null = null
let seal: SealMesh | null = null
let stations: TunnelStations | null = null
let rig: CameraRig | null = null
let gsapCtx: gsap.Context | null = null
let masterST: ScrollTrigger | null = null
let titleSplit: SplitText | null = null
let countersPlayed = false
const stationLabels = ['st1', 'st2', 'st3', 'st4']

const onMouseMove = (e: MouseEvent) => {
  if (!rig) return
  rig.mouseX = (e.clientX / window.innerWidth - 0.5) * 2
  rig.mouseY = -(e.clientY / window.innerHeight - 0.5) * 2
}

function lockScroll(lock: boolean) {
  document.documentElement.classList.toggle('landing-scroll-lock', lock)
}

/** 把运行中途创建的动画也纳入 gsap.context，统一随组件销毁回收 */
function ctxAdd(fn: () => void) {
  if (gsapCtx) gsapCtx.add(fn)
  else fn()
}

onMounted(() => {
  if (isStatic.value) return
  if ('scrollRestoration' in history) history.scrollRestoration = 'manual'
  window.scrollTo(0, 0)

  try {
    initScene()
  } catch (err) {
    console.error('[landing] WebGL 初始化失败，回退静态模式', err)
    isStatic.value = true
    return
  }

  gsapCtx = gsap.context(() => {
    prepareLayers()
    if (prefersReduced) {
      skipIntro()
    } else {
      lockScroll(true)
      playIntro()
    }
  }, rootEl.value)
})

onBeforeUnmount(() => {
  lockScroll(false)
  window.removeEventListener('mousemove', onMouseMove)
  titleSplit?.revert()
  gsapCtx?.revert()
  particles?.dispose()
  network?.dispose()
  stations?.dispose()
  seal?.dispose()
  engine?.dispose()
  engine = null
})

// ---------- 场景 ----------
function initScene() {
  const quality = detectQuality()
  engine = new LandingEngine(canvasEl.value!, quality.dpr)

  particles = new JourneyParticles(
    quality.particles,
    sampleSealSurface(quality.particles, SEAL_BASE_Y + SEAL_HOVER_Y),
    quality.dpr,
  )
  network = new ChainNetwork(quality.networkNodes, quality.pulses)
  stations = new TunnelStations()
  seal = new SealMesh(quality.transmission)
  seal.group.position.y = SEAL_BASE_Y + SEAL_HOVER_Y
  seal.fxGroup.position.y = SEAL_BASE_Y
  seal.group.visible = false
  rig = new CameraRig(engine.camera)

  const ambient = new AmbientLight(0x35506a, 0.5)
  const key = new DirectionalLight(0xcfeee2, 0.95)
  key.position.set(4, 7, 6)
  const rim = new PointLight(0xf6c66b, 9, 30, 1.8)
  rim.position.set(-4.5, 3.5, -4)
  const under = new PointLight(0x00b894, 5, 18, 1.7)
  under.position.set(0, -0.5, 1.5)

  engine.scene.add(
    particles.points,
    network.group,
    stations.group,
    seal.group,
    seal.fxGroup,
    ambient,
    key,
    rim,
    under,
  )

  engine.onUpdate((dt, elapsed) => {
    particles?.update(elapsed)
    network?.update(dt)
    stations?.update(elapsed)
    rig?.apply(dt)
    if (seal?.group.visible) {
      seal.group.rotation.y += dt * 0.22
    }
  })
  engine.start()
  window.addEventListener('mousemove', onMouseMove)
}

// ---------- 初始层状态 ----------
function prepareLayers() {
  gsap.set([eyebrowEl.value!, subEl.value!, ctasEl.value!, hintEl.value!], { autoAlpha: 0 })
  const narrow = window.matchMedia('(max-width: 768px)').matches
  gsap.set(stationEls.filter(Boolean), { autoAlpha: 0, yPercent: narrow ? 0 : -50 })
  gsap.set(finaleEl.value!, { autoAlpha: 0 })
  gsap.set(railEl.value!, { autoAlpha: 0 })
}

// ---------- reduced-motion：跳过序章，直达成型状态 ----------
function skipIntro() {
  if (!particles || !seal) return
  particles.uniforms.uPhase.value = 1
  particles.uniforms.uOpacity.value = 0.3
  seal.group.visible = true
  seal.setDissolve(0)
  const glyphMat = seal.groundGlyph.material as { opacity: number }
  glyphMat.opacity = 0.3
  gsap.set(
    [eyebrowEl.value!, subEl.value!, ctasEl.value!, hintEl.value!, railEl.value!],
    { autoAlpha: 1 },
  )
  buildMasterTimeline()
}

// ---------- 序章：混沌聚印 + 盖章（时间驱动） ----------
function playIntro() {
  if (!particles || !seal || !rig) return
  const u = particles.uniforms
  titleSplit = new SplitText(titleEl.value!, { type: 'chars' })
  gsap.set(titleSplit.chars, { autoAlpha: 0, y: 46, rotateX: -55 })

  const intro = gsap.timeline({
    defaults: { ease: 'power2.out' },
    onComplete: () => {
      lockScroll(false)
      ctxAdd(() => buildMasterTimeline())
    },
  })

  // 混沌 → 玉玺粒子壳
  intro.to(u.uPhase, { value: 1, duration: 2.3, ease: 'power2.inOut' }, 0.35)

  // 水晶玉玺在粒子壳中凝实，粒子壳让位退为微光
  intro.add(() => {
    seal!.group.visible = true
    seal!.setDissolve(0)
  }, 1.7)
  intro.to(u.uOpacity, { value: 0.3, duration: 1.2, ease: 'power1.inOut' }, 1.9)
  intro.fromTo(
    seal.group.position,
    { y: SEAL_BASE_Y + SEAL_HOVER_Y + 2.6 },
    { y: SEAL_BASE_Y + SEAL_HOVER_Y + 1.1, duration: 1.1, ease: 'power2.out' },
    1.75,
  )

  // 「哔」——盖印
  intro.to(seal.group.position, { y: SEAL_BASE_Y, duration: 0.24, ease: 'power4.in' }, 3.0)
  intro.add(() => stampImpact(), 3.24)
  intro.to(
    seal.group.position,
    { y: SEAL_BASE_Y + SEAL_HOVER_Y, duration: 1.7, ease: 'power3.out' },
    3.7,
  )

  // 标题逐字升起 + 副标解码
  intro.to(
    titleSplit.chars,
    { autoAlpha: 1, y: 0, rotateX: 0, duration: 0.85, stagger: 0.055, ease: 'back.out(1.6)' },
    3.45,
  )
  intro.to(eyebrowEl.value!, { autoAlpha: 1, duration: 0.4 }, 3.4)
  intro.to(
    eyebrowEl.value!,
    {
      duration: 1.6,
      scrambleText: {
        text: 'BLOCKCHAIN · COPYRIGHT · NOTARIZATION',
        chars: '01▮▯◢◣',
        speed: 0.4,
      },
    },
    3.45,
  )
  intro.to(subEl.value!, { autoAlpha: 1, y: 0, duration: 0.8 }, 4.1)
  intro.to(ctasEl.value!, { autoAlpha: 1, y: 0, duration: 0.8 }, 4.35)
  intro.to([hintEl.value!, railEl.value!], { autoAlpha: 1, duration: 0.8 }, 4.7)

  // 盖章后开始悬浮呼吸
  intro.add(() => {
    ctxAdd(() => {
      gsap.to(seal!.group.position, {
        y: SEAL_BASE_Y + SEAL_HOVER_Y + 0.32,
        duration: 2.6,
        yoyo: true,
        repeat: -1,
        ease: 'sine.inOut',
      })
    })
  }, 5.4)
}

function stampImpact() {
  if (!seal || !rig || !particles) return
  ctxAdd(() => stampImpactTweens())
}

function stampImpactTweens() {
  if (!seal || !rig || !particles) return
  const u = particles.uniforms

  // 镜头震动
  gsap.fromTo(rig.state, { shake: 0.2 }, { shake: 0, duration: 0.55, ease: 'power2.out' })

  // 粒子壳受击外扑再回弹
  gsap.fromTo(u.uScatter, { value: 0.5 }, { value: 0, duration: 0.9, ease: 'power3.out' })

  // 冲击波环
  seal.rings.forEach((ring, i) => {
    const mat = ring.material as { opacity: number }
    gsap.fromTo(ring.scale, { x: 0.4, y: 0.4, z: 0.4 }, {
      x: 15 + i * 3.5,
      y: 15 + i * 3.5,
      z: 1,
      duration: 1.3 + i * 0.22,
      ease: 'power2.out',
      delay: i * 0.09,
    })
    gsap.fromTo(mat, { opacity: 0.85 - i * 0.18 }, {
      opacity: 0,
      duration: 1.25 + i * 0.22,
      ease: 'power1.out',
      delay: i * 0.09,
    })
  })

  // 地面「證」字光纹：闪现后留下余晖
  const glyphMat = seal.groundGlyph.material as { opacity: number }
  gsap.timeline()
    .fromTo(glyphMat, { opacity: 0 }, { opacity: 0.85, duration: 0.16, ease: 'power3.out' })
    .to(glyphMat, { opacity: 0.3, duration: 1.6, ease: 'power2.out' })

  // 翡翠闪光
  gsap.timeline()
    .to(seal.flashLight, { intensity: 110, duration: 0.1, ease: 'power3.out' })
    .to(seal.flashLight, { intensity: 2.4, duration: 1.1, ease: 'power2.out' })
}

// ---------- 主时间轴：滚动驱动的一镜到底 ----------
function buildMasterTimeline() {
  if (!particles || !seal || !rig || !network || !stations) return
  const u = particles.uniforms
  const rigRef = rig
  const networkRef = network
  const stationsRef = stations
  const sealRef = seal

  const tEnd = rigRef.tAtZ(-252)
  const camStart = 2
  const camDur = 86
  const timeAtZ = (z: number) => camStart + (camDur * rigRef.tAtZ(z)) / tEnd

  const activations = [0, 0, 0, 0]
  const dissolve = { v: 0 }

  const tl = gsap.timeline({
    defaults: { ease: 'none' },
    scrollTrigger: {
      trigger: stageEl.value!,
      start: 'top top',
      end: 'bottom bottom',
      scrub: 1,
      // 仅在靠近站点时轻吸附，其余区间保持自由运镜
      snap: {
        snapTo: (value: number) => {
          let best = value
          let bestDist = 0.045
          stationLabels.forEach((l) => {
            const p = labelProgress(l)
            const d = Math.abs(p - value)
            if (p > 0 && d < bestDist) {
              bestDist = d
              best = p
            }
          })
          return best
        },
        duration: { min: 0.2, max: 0.55 },
        ease: 'power1.inOut',
        delay: 0.1,
        inertia: false,
      },
      onUpdate: (self) => updateRail(self.progress),
    },
  })
  tl.addLabel('hero', 0)

  // 相机全程推进
  tl.to(rigRef.state, { t: tEnd, duration: camDur, ease: 'none' }, camStart)
  tl.to(rigRef.state, { t: 1, duration: 10, ease: 'power1.out' }, camStart + camDur)

  // 英雄层退场
  tl.to(heroEl.value!, { autoAlpha: 0, y: -90, duration: 9, ease: 'power1.in' }, 2)

  // 玉玺溶解 → 隧道形态（粒子重新接管亮度）
  tl.to(u.uOpacity, { value: 1, duration: 6, ease: 'power1.in' }, 11)
  tl.to(u.uPhase, { value: 2, duration: 14, ease: 'power1.inOut' }, 12)
  tl.to(
    dissolve,
    {
      v: 1,
      duration: 9,
      ease: 'power1.in',
      onUpdate: () => sealRef.setDissolve(dissolve.v),
    },
    12,
  )
  tl.to(seal.groundGlyph.material as { opacity: number }, { opacity: 0, duration: 6 }, 13)
  tl.to(networkRef, { intensity: 1.9, duration: 12, ease: 'power1.inOut' }, 15)

  // 四个站点：门环点亮 + 穿环闪光 + 文案进出（左右卡片各自从所在侧滑入）
  STATION_DEFS.forEach((def, i) => {
    const at = timeAtZ(def.z)
    tl.addLabel(stationLabels[i], at)
    tl.to(
      activations,
      {
        [i]: 1,
        duration: 4,
        ease: 'power2.out',
        onUpdate: () => stationsRef.setActivations(activations),
      },
      at - 4.5,
    )
    tl.to(
      activations,
      {
        [i]: 0,
        duration: 4,
        ease: 'power1.in',
        onUpdate: () => stationsRef.setActivations(activations),
      },
      at + 3,
    )
    if (flashEl.value) {
      tl.set(flashEl.value, { '--flash-color': stationCopy[i].color } as gsap.TweenVars, at - 0.6)
      tl.fromTo(flashEl.value, { opacity: 0 }, { opacity: 0.15, duration: 0.7, ease: 'power2.in' }, at - 0.7)
      tl.to(flashEl.value, { opacity: 0, duration: 1.6, ease: 'power2.out' }, at + 0.05)
    }
    const card = stationEls[i]
    if (card) {
      const fromX = i % 2 ? 70 : -70
      tl.fromTo(
        card,
        { autoAlpha: 0, x: fromX, y: 26 },
        { autoAlpha: 1, x: 0, y: 0, duration: 4.2, ease: 'power2.out' },
        at - 5,
      )
      tl.to(card, { autoAlpha: 0, x: -fromX * 0.5, y: -34, duration: 3.6, ease: 'power1.in' }, at + 2.6)
    }
  })

  // 隧道 → 品牌字阵
  tl.to(u.uPhase, { value: 3, duration: 13, ease: 'power1.inOut' }, 76)
  tl.to(networkRef, { intensity: 1.1, duration: 10 }, 80)

  // 终章浮现
  tl.addLabel('finale', 96)
  tl.fromTo(
    finaleEl.value!,
    { autoAlpha: 0, y: 64 },
    { autoAlpha: 1, y: 0, duration: 8, ease: 'power2.out' },
    89,
  )
  tl.add(() => playCounters(), 92)

  masterST = tl.scrollTrigger ?? null
  if (import.meta.env.DEV) {
    ;(window as any).__ldbg = { tl, st: masterST, timeAtZ, tEnd, rig: rigRef }
  }

  // 旅程结束后，常规内容自然上卷；进度轨随之隐去
  ScrollTrigger.create({
    trigger: afterEl.value!,
    start: 'top 85%',
    onEnter: () => gsap.to(railEl.value!, { autoAlpha: 0, duration: 0.4 }),
    onLeaveBack: () => gsap.to(railEl.value!, { autoAlpha: 1, duration: 0.4 }),
  })

  gsap.fromTo(
    '.feature-card',
    { autoAlpha: 0, y: 40 },
    {
      autoAlpha: 1,
      y: 0,
      duration: 0.9,
      stagger: 0.12,
      ease: 'power2.out',
      scrollTrigger: { trigger: afterEl.value!, start: 'top 72%' },
    },
  )
}

function playCounters() {
  if (countersPlayed) return
  countersPlayed = true
  ctxAdd(() => {
    stats.forEach((st, i) => {
      const el = counterEls[i]
      if (!el) return
      const obj = { v: 0 }
      gsap.to(obj, {
        v: st.value,
        duration: 1.9,
        ease: 'power2.out',
        onUpdate: () => {
          el.textContent = Math.round(obj.v).toLocaleString('en-US')
        },
      })
    })
  })
}

// ---------- 进度轨 ----------
function labelProgress(label: string): number {
  if (!masterST) return 0
  const anim = masterST.animation
  if (!anim) return 0
  const time = (anim as gsap.core.Timeline).labels[label]
  return time === undefined ? 0 : time / anim.duration()
}

function updateRail(progress: number) {
  if (!masterST) return
  const marks = [
    0,
    ...stationLabels.map((l) => labelProgress(l)),
    labelProgress('finale'),
  ]
  let active = 0
  marks.forEach((m, i) => {
    if (progress >= m - 0.015) active = i
  })
  railActive.value = active
}

function jumpTo(i: number) {
  if (!masterST) return
  const label = i === 0 ? 'hero' : i <= 4 ? stationLabels[i - 1] : 'finale'
  ctxAdd(() => {
    gsap.to(window, {
      scrollTo: masterST!.labelToScroll(label),
      duration: 1.1,
      ease: 'power2.inOut',
    })
  })
}

function enterJourney() {
  if (!masterST) return
  ctxAdd(() => {
    gsap.to(window, {
      scrollTo: masterST!.labelToScroll('st1'),
      duration: 1.6,
      ease: 'power2.inOut',
    })
  })
}
</script>

<style scoped>
/* ===================== 基底 ===================== */
.landing {
  position: relative;
  background: #05080f;
  color: #eef6f3;
  min-height: 100vh;
  overflow-x: clip;
}
.landing__canvas {
  position: fixed;
  inset: 0;
  width: 100vw;
  height: 100vh;
  z-index: 0;
  display: block;
}
.landing__static-bg {
  position: fixed;
  inset: 0;
  z-index: 0;
  background:
    radial-gradient(60% 50% at 50% 30%, rgba(0, 184, 148, 0.18), transparent 70%),
    radial-gradient(40% 35% at 75% 70%, rgba(127, 216, 255, 0.1), transparent 70%),
    #05080f;
}
.landing__stage {
  height: 620vh;
}
/* 电影感暗角 */
.landing::after {
  content: '';
  position: fixed;
  inset: 0;
  z-index: 4;
  pointer-events: none;
  background: radial-gradient(ellipse at center, transparent 56%, rgba(2, 5, 10, 0.5) 100%);
}
.landing--static::after {
  display: none;
}
/* 穿环过场闪光 */
.ly-flash {
  --flash-color: #2ee8b5;
  position: fixed;
  inset: 0;
  z-index: 8;
  pointer-events: none;
  opacity: 0;
  background: radial-gradient(ellipse at center, var(--flash-color) 0%, transparent 62%);
}

/* ===================== 顶栏 ===================== */
.landing__nav {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 40;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 15px 4vw;
  background: linear-gradient(rgba(5, 8, 15, 0.78), rgba(5, 8, 15, 0.18) 78%, transparent);
  backdrop-filter: blur(10px) saturate(1.2);
  -webkit-backdrop-filter: blur(10px) saturate(1.2);
  border-bottom: 1px solid rgba(127, 216, 255, 0.07);
}
.landing__nav-actions {
  display: flex;
  align-items: center;
  gap: 22px;
}
.nav-link {
  color: rgba(238, 246, 243, 0.66);
  font-size: 14px;
  text-decoration: none;
  letter-spacing: 1px;
  transition: color 0.25s;
}
.nav-link:hover {
  color: #2ee8b5;
}
.nav-btn {
  padding: 9px 22px;
  border-radius: 999px;
  font-size: 14px;
  letter-spacing: 1px;
  text-decoration: none;
  color: #04231b;
  background: linear-gradient(120deg, #00b894, #2ee8b5);
  box-shadow: 0 0 22px rgba(46, 232, 181, 0.35);
  transition: transform 0.25s, box-shadow 0.25s;
}
.nav-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 0 32px rgba(46, 232, 181, 0.55);
}

/* ===================== 浮层通用 ===================== */
.ly {
  position: fixed;
  inset: 0;
  z-index: 10;
  pointer-events: none;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

/* ===================== 英雄区 ===================== */
.ly-hero {
  text-align: center;
  justify-content: flex-start;
  padding: 15vh 6vw 0;
}
.hero-eyebrow {
  font-family: ui-monospace, 'SFMono-Regular', Consolas, monospace;
  font-size: 13px;
  letter-spacing: 6px;
  color: rgba(46, 232, 181, 0.85);
  margin-bottom: 26px;
}
.hero-title {
  font-family: 'Noto Serif SC', 'Source Han Serif SC', 'STZhongsong', 'SimSun', serif;
  font-size: clamp(42px, 6.4vw, 88px);
  font-weight: 700;
  letter-spacing: 0.1em;
  line-height: 1.22;
  margin: 0 0 26px;
  background: linear-gradient(180deg, #ffffff 30%, #c8efe4 70%, #9fdcc9 100%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
  filter:
    drop-shadow(0 0 32px rgba(46, 232, 181, 0.3))
    drop-shadow(0 0 80px rgba(127, 216, 255, 0.16));
}
.hero-title :deep(div) {
  display: inline-block;
}
.hero-sub {
  font-size: clamp(14px, 1.3vw, 17px);
  letter-spacing: 0.18em;
  color: rgba(238, 246, 243, 0.62);
  margin-bottom: 44px;
}
.hero-ctas {
  display: flex;
  gap: 18px;
  pointer-events: auto;
}
.btn {
  display: inline-block;
  padding: 14px 38px;
  border-radius: 999px;
  font-size: 15px;
  letter-spacing: 2px;
  text-decoration: none;
  cursor: pointer;
  transition: transform 0.25s, box-shadow 0.25s, border-color 0.25s;
}
.btn--primary {
  color: #04231b;
  font-weight: 600;
  background: linear-gradient(120deg, #00b894, #2ee8b5 60%, #7fd8ff);
  border: none;
  box-shadow: 0 0 30px rgba(46, 232, 181, 0.4);
}
.btn--primary:hover {
  transform: translateY(-2px) scale(1.02);
  box-shadow: 0 0 48px rgba(46, 232, 181, 0.6);
}
.btn--ghost {
  color: #bfe9ff;
  background: rgba(127, 216, 255, 0.06);
  border: 1px solid rgba(127, 216, 255, 0.35);
}
.btn--ghost:hover {
  transform: translateY(-2px);
  border-color: rgba(127, 216, 255, 0.75);
}
.hero-scrollhint {
  position: absolute;
  bottom: 34px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  font-size: 12px;
  letter-spacing: 4px;
  color: rgba(238, 246, 243, 0.45);
}
.mouse {
  width: 22px;
  height: 34px;
  border: 1.5px solid rgba(238, 246, 243, 0.4);
  border-radius: 12px;
  display: flex;
  justify-content: center;
  padding-top: 6px;
}
.mouse i {
  width: 3px;
  height: 7px;
  border-radius: 3px;
  background: #2ee8b5;
  animation: mouse-wheel 1.6s ease-in-out infinite;
}
@keyframes mouse-wheel {
  0% { transform: translateY(0); opacity: 1; }
  70% { transform: translateY(10px); opacity: 0; }
  100% { transform: translateY(0); opacity: 0; }
}

/* ===================== 站点卡 ===================== */
.station-card {
  position: absolute;
  top: 50%;
  /* 垂直居中由 gsap yPercent 处理，避免与滚动 y 动画的 transform 冲突 */
  max-width: 430px;
  padding: 28px 32px 26px;
  border-left: 2px solid var(--st-color);
  border-radius: 0 18px 18px 0;
  background: linear-gradient(135deg, rgba(10, 18, 32, 0.62), rgba(10, 18, 32, 0.28));
  backdrop-filter: blur(12px) saturate(1.15);
  -webkit-backdrop-filter: blur(12px) saturate(1.15);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.05),
    0 18px 48px rgba(0, 0, 0, 0.35);
}
.station-card--left {
  left: 8vw;
  text-align: left;
}
.station-card--right {
  right: 8vw;
  text-align: left;
}
.station-card__no {
  font-family: ui-monospace, Consolas, monospace;
  font-size: 12px;
  letter-spacing: 5px;
  color: var(--st-color);
  margin-bottom: 16px;
}
.station-card__no::after {
  content: '';
  display: inline-block;
  vertical-align: middle;
  width: 44px;
  height: 1px;
  margin-left: 14px;
  background: linear-gradient(90deg, var(--st-color), transparent);
  opacity: 0.7;
}
.station-card h2 {
  font-family: 'Noto Serif SC', 'STZhongsong', serif;
  font-size: clamp(26px, 2.5vw, 33px);
  font-weight: 700;
  letter-spacing: 0.1em;
  margin: 0 0 14px;
}
.station-card p {
  font-size: 15px;
  line-height: 2.05;
  letter-spacing: 0.05em;
  color: rgba(238, 246, 243, 0.72);
  margin: 0;
}

/* ===================== 终章 ===================== */
.ly-finale {
  text-align: center;
  justify-content: flex-end;
  padding: 0 6vw 9vh;
  gap: 0;
}
.finale-kicker {
  font-family: ui-monospace, Consolas, monospace;
  font-size: 12px;
  letter-spacing: 6px;
  color: rgba(246, 198, 107, 0.85);
  margin: 0;
}
.finale-slogan {
  font-family: 'Noto Serif SC', 'STZhongsong', serif;
  font-size: clamp(22px, 2.4vw, 32px);
  font-weight: 600;
  letter-spacing: 0.16em;
  color: rgba(238, 246, 243, 0.92);
  margin: 18px 0 40px;
}
.finale-stats {
  display: flex;
  gap: clamp(34px, 6vw, 84px);
  justify-content: center;
  margin-bottom: 48px;
}
.finale-stat {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.finale-stat b {
  font-family: 'Noto Serif SC', serif;
  font-size: clamp(30px, 3.4vw, 46px);
  font-weight: 700;
  background: linear-gradient(120deg, #2ee8b5, #7fd8ff);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}
.finale-stat span {
  font-size: 13px;
  letter-spacing: 3px;
  color: rgba(238, 246, 243, 0.5);
}
.finale-ctas {
  display: flex;
  gap: 18px;
  justify-content: center;
  pointer-events: auto;
}

/* ===================== 进度轨 ===================== */
.ly-rail {
  position: fixed;
  right: 26px;
  top: 50%;
  transform: translateY(-50%);
  z-index: 30;
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.ly-rail button {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  background: none;
  border: none;
  cursor: pointer;
  padding: 2px;
}
.ly-rail i {
  width: 9px;
  height: 9px;
  border-radius: 50%;
  border: 1.5px solid rgba(46, 232, 181, 0.55);
  background: transparent;
  transition: all 0.3s;
}
.ly-rail button.active i {
  background: #2ee8b5;
  box-shadow: 0 0 12px rgba(46, 232, 181, 0.8);
}
.ly-rail em {
  position: absolute;
  right: 22px;
  font-style: normal;
  font-size: 12px;
  letter-spacing: 2px;
  white-space: nowrap;
  color: rgba(238, 246, 243, 0.75);
  opacity: 0;
  transform: translateX(6px);
  transition: all 0.3s;
  pointer-events: none;
}
.ly-rail button:hover em,
.ly-rail button.active em {
  opacity: 1;
  transform: translateX(0);
}

/* ===================== 旅程之后 ===================== */
.landing__after {
  position: relative;
  z-index: 20;
  background: linear-gradient(#05080f 0%, #070d18 30%, #070d18 100%);
  border-top: 1px solid rgba(127, 216, 255, 0.08);
}
.features {
  width: min(1180px, 92vw);
  margin: 0 auto;
  padding: 110px 0 80px;
}
.features__head {
  font-family: 'Noto Serif SC', 'STZhongsong', serif;
  font-size: clamp(24px, 2.6vw, 34px);
  letter-spacing: 0.14em;
  text-align: center;
  margin: 0 0 56px;
}
.features__grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 22px;
}
.feature-card {
  position: relative;
  overflow: hidden;
  border: 1px solid rgba(127, 216, 255, 0.14);
  border-radius: 16px;
  padding: 30px 26px;
  background: linear-gradient(160deg, rgba(15, 26, 44, 0.72), rgba(10, 17, 30, 0.5));
  transition: transform 0.35s var(--ease-out-expo, ease), border-color 0.35s, box-shadow 0.35s;
}
.feature-card::before {
  content: '';
  position: absolute;
  inset: 0;
  background: radial-gradient(420px 160px at 20% 0%, rgba(46, 232, 181, 0.12), transparent 70%);
  opacity: 0;
  transition: opacity 0.35s;
}
.feature-card:hover {
  transform: translateY(-6px);
  border-color: rgba(46, 232, 181, 0.45);
  box-shadow: 0 18px 48px rgba(0, 184, 148, 0.14);
}
.feature-card:hover::before {
  opacity: 1;
}
.feature-card .el-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 48px;
  height: 48px;
  border-radius: 12px;
  color: #2ee8b5;
  background: rgba(46, 232, 181, 0.1);
  border: 1px solid rgba(46, 232, 181, 0.22);
  margin-bottom: 18px;
}
.feature-card h3 {
  font-size: 17px;
  letter-spacing: 2px;
  margin: 0 0 12px;
}
.feature-card p {
  font-size: 13.5px;
  line-height: 1.9;
  color: rgba(238, 246, 243, 0.55);
  margin: 0;
}

.landing__footer {
  border-top: 1px solid rgba(127, 216, 255, 0.08);
  padding: 44px 0 36px;
}
.landing__footer-inner {
  width: min(1180px, 92vw);
  margin: 0 auto 18px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 18px;
}
.landing__footer-inner nav {
  display: flex;
  gap: 26px;
}
.landing__footer-inner a {
  color: rgba(238, 246, 243, 0.6);
  font-size: 14px;
  text-decoration: none;
  transition: color 0.25s;
}
.landing__footer-inner a:hover {
  color: #2ee8b5;
}
.landing__footer-note {
  text-align: center;
  font-size: 12.5px;
  letter-spacing: 1px;
  color: rgba(238, 246, 243, 0.32);
  margin: 0;
}

/* ===================== 静态降级模式 ===================== */
.landing--static .landing__stage {
  display: none;
}
.landing--static .ly {
  position: relative;
  z-index: 5;
  pointer-events: auto;
  min-height: 60vh;
  padding: 14vh 6vw;
}
.landing--static .ly-hero {
  min-height: 92vh;
}
.landing--static .station-card {
  position: relative;
  transform: none;
  left: auto;
  right: auto;
  margin: 44px auto;
}
.landing--static .ly-rail {
  display: none;
}
.landing--static .finale-kicker {
  margin-top: 0;
}

/* ===================== 响应式 ===================== */
@media (max-width: 1024px) {
  .features__grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
@media (max-width: 768px) {
  .station-card,
  .station-card--left,
  .station-card--right {
    left: 8vw;
    right: 8vw;
    top: auto;
    bottom: 12vh;
    max-width: none;
  }
  .ly-rail {
    right: 12px;
  }
  .nav-link {
    display: none;
  }
  .hero-ctas {
    flex-direction: column;
  }
  .features__grid {
    grid-template-columns: 1fr;
  }
  .finale-stats {
    flex-wrap: wrap;
  }
}
</style>

<style>
/* 序章播放期间锁定滚动（全局类，不能 scoped） */
html.landing-scroll-lock,
html.landing-scroll-lock body {
  overflow: hidden !important;
}
</style>
