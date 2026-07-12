<template>
  <div class="upload-page" ref="rootEl">
    <!-- 顶部 Banner -->
    <div class="page-banner">
      <div class="banner-deco"><div class="bd-c1"></div><div class="bd-c2"></div></div>
      <div class="banner-inner">
        <h1>上传作品存证</h1>
        <p>将你的作品哈希上链，获得不可篡改的版权证明</p>
      </div>
    </div>

    <!-- 链式步骤指示器 -->
    <div class="chain-steps">
      <template v-for="(s, i) in wizardSteps" :key="s.key">
        <div
          class="chain-node"
          :class="{ active: step === i + 1, done: step > i + 1 }"
          @click="goBackTo(i + 1)"
        >
          <span class="chain-node__diamond">
            <svg v-if="step > i + 1" width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3.2" stroke-linecap="round"><path d="M20 6L9 17l-5-5"/></svg>
            <i v-else>{{ i + 1 }}</i>
          </span>
          <span class="chain-node__text">
            <b>{{ s.title }}</b>
            <small>{{ s.sub }}</small>
          </span>
        </div>
        <div v-if="i < wizardSteps.length - 1" class="chain-link" :class="{ filled: step > i + 1 }">
          <i></i>
        </div>
      </template>
    </div>

    <div class="wizard-shell">
      <!-- ===== Step 1 · 上传文件，生成指纹 ===== -->
      <section v-show="step === 1" ref="panel1" class="wizard-panel">
        <div
          class="drop-stage"
          :class="{ dragging: dragActive, 'has-file': files.length > 0 }"
          @dragover.prevent="dragActive = true"
          @dragleave="dragActive = false"
          @drop.prevent="handleDrop"
        >
          <canvas ref="fxCanvas" class="drop-stage__fx"></canvas>

          <input type="file" ref="fileInput" multiple style="display: none" @change="handleFileInput" />

          <div v-if="files.length === 0" class="drop-empty" @click="fileInput?.click()">
            <div class="drop-empty__icon">
              <svg width="34" height="34" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round">
                <path d="M21 15v4a2 2 0 01-2 2H5a2 2 0 01-2-2v-4"/><path d="M17 8l-5-5-5 5"/><path d="M12 3v12"/>
              </svg>
            </div>
            <p>拖拽文件到链上空间，或 <span class="link">点击选择</span></p>
            <small>支持图片 / 音频 / 视频，多文件批量存证 · 入链即刻生成 SHA-256 数字指纹</small>
          </div>

          <div v-else class="file-stack">
            <div class="file-stack__head">
              <span>已纳入 {{ files.length }} 个文件</span>
              <button type="button" class="ghost-btn" @click="fileInput?.click()">+ 继续添加</button>
            </div>

            <div
              v-for="(f, idx) in files"
              :key="f.uid"
              class="file-row"
              :class="{ error: f.status === 'error' }"
              :ref="(el) => setFileRowRef(el, idx)"
            >
              <div class="file-row__main">
                <span class="file-row__type">{{ typeBadge(f.file) }}</span>
                <div class="file-row__meta">
                  <div class="file-row__name">{{ f.file.name }}</div>
                  <div class="file-row__size">
                    {{ formatSize(f.file.size) }}
                    <span v-if="f.status === 'done'" class="st done">✓ 已上链</span>
                    <span v-else-if="f.status === 'uploading'" class="st up">上链中…</span>
                    <span v-else-if="f.status === 'error'" class="st err">失败，可重试</span>
                  </div>
                </div>
                <button v-if="f.status !== 'uploading'" type="button" class="file-row__remove" @click.stop="removeFileAt(idx)">
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M18 6L6 18M6 6l12 12"/></svg>
                </button>
              </div>
              <div class="file-row__hash">
                <span class="hash-label">SHA-256</span>
                <code v-if="f.hashState === 'done'" :ref="(el) => setHashElRef(el, idx)">{{ f.hashDisplay }}</code>
                <code v-else-if="f.hashState === 'hashing'" class="hashing" :ref="(el) => setHashElRef(el, idx)">指纹计算中…</code>
                <code v-else-if="f.hashState === 'skipped'" class="skipped">大文件 · 指纹将由服务端计算并上链</code>
              </div>
            </div>
          </div>
        </div>

        <div class="panel-foot">
          <div class="panel-foot__hint">
            <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="#00b894" stroke-width="2" stroke-linecap="round"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>
            仅哈希指纹上链，原文加密存储，不会泄露
          </div>
          <button class="primary-btn" :disabled="files.length === 0" @click="goStep(2)">
            下一步 · 填写信息
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M5 12h14M12 5l7 7-7 7"/></svg>
          </button>
        </div>
      </section>

      <!-- ===== Step 2 · 作品信息 ===== -->
      <section v-show="step === 2" ref="panel2" class="wizard-panel">
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
          <el-form-item label="作品标题" prop="title">
            <el-input v-model="form.title" placeholder="为你的作品取个名字" size="large" />
          </el-form-item>

          <el-form-item label="作品类型" prop="workType">
            <div class="type-selector">
              <div class="type-option" :class="{ active: form.workType === 1 }" @click="form.workType = 1">
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="8.5" cy="8.5" r="1.5"/><path d="M21 15l-5-5L5 21"/></svg>
                <span>图片</span><small>≤ 20MB</small>
              </div>
              <div class="type-option" :class="{ active: form.workType === 2 }" @click="form.workType = 2">
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><path d="M9 18V5l12-2v13"/><circle cx="6" cy="18" r="3"/><circle cx="18" cy="16" r="3"/></svg>
                <span>音频</span><small>≤ 50MB</small>
              </div>
              <div class="type-option" :class="{ active: form.workType === 3 }" @click="form.workType = 3">
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><polygon points="23 7 16 12 23 17 23 7"/><rect x="1" y="5" width="15" height="14" rx="2"/></svg>
                <span>视频</span><small>≤ 200MB</small>
              </div>
            </div>
          </el-form-item>

          <el-form-item label="作品描述">
            <el-input v-model="form.description" type="textarea" :rows="3" placeholder="简单描述你的作品（可选）" />
          </el-form-item>

          <el-form-item label="授权定价">
            <div class="price-group">
              <div class="price-item">
                <div class="price-label-row">
                  <span class="price-icon exclusive">
                    <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>
                  </span>
                  <span class="price-name">独享授权</span>
                  <span class="price-tip">独占使用权，其他人不可获取</span>
                </div>
                <el-input v-model="form.exclusivePrice" type="number" placeholder="留空表示不提供" size="large">
                  <template #prefix>¥</template>
                </el-input>
              </div>
              <div class="price-item">
                <div class="price-label-row">
                  <span class="price-icon shared">
                    <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17 21v-2a4 4 0 00-4-4H5a4 4 0 00-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 00-3-3.87m-4-12a4 4 0 010 7.75"/></svg>
                  </span>
                  <span class="price-name">共享授权</span>
                  <span class="price-tip">非独占许可，可多人同时使用</span>
                </div>
                <el-input v-model="form.sharedPrice" type="number" placeholder="留空或0表示免费" size="large">
                  <template #prefix>¥</template>
                </el-input>
              </div>
            </div>
            <div class="price-hint">两种授权可同时设置，使用者购买时自行选择</div>
          </el-form-item>
        </el-form>

        <div class="panel-foot">
          <button class="ghost-btn lg" @click="goStep(1)">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M19 12H5M12 19l-7-7 7-7"/></svg>
            上一步
          </button>
          <button class="primary-btn" @click="validateToConfirm">
            下一步 · 确认存证
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M5 12h14M12 5l7 7-7 7"/></svg>
          </button>
        </div>
      </section>

      <!-- ===== Step 3 · 确认并提交 ===== -->
      <section v-show="step === 3" ref="panel3" class="wizard-panel">
        <div class="confirm-grid">
          <div class="confirm-card">
            <h3>作品信息</h3>
            <div class="kv"><span>标题</span><b>{{ form.title || '—' }}</b></div>
            <div class="kv"><span>类型</span><b>{{ typeName(form.workType) }}</b></div>
            <div class="kv"><span>描述</span><b class="clamp">{{ form.description || '未填写' }}</b></div>
            <div class="kv">
              <span>授权</span>
              <b>
                <template v-if="form.exclusivePrice && Number(form.exclusivePrice) > 0">独享 ¥{{ form.exclusivePrice }}</template>
                <template v-if="form.exclusivePrice && Number(form.exclusivePrice) > 0 && form.sharedPrice && Number(form.sharedPrice) > 0"> / </template>
                <template v-if="form.sharedPrice && Number(form.sharedPrice) > 0">共享 ¥{{ form.sharedPrice }}</template>
                <template v-if="!(form.exclusivePrice && Number(form.exclusivePrice) > 0) && !(form.sharedPrice && Number(form.sharedPrice) > 0)">暂不出售</template>
              </b>
            </div>
          </div>
          <div class="confirm-card">
            <h3>待上链文件 <em>{{ pendingCount }}</em></h3>
            <div class="confirm-file" v-for="f in files" :key="f.uid">
              <span class="dot" :class="f.status"></span>
              <span class="nm">{{ f.file.name }}</span>
              <code v-if="f.hash" class="hs">{{ f.hash.slice(0, 14) }}…</code>
              <span class="st-txt" v-if="f.status === 'done'">已上链</span>
              <span class="st-txt up" v-else-if="f.status === 'uploading'">上链中</span>
              <span class="st-txt err" v-else-if="f.status === 'error'">失败</span>
            </div>
          </div>
        </div>

        <div class="chain-notice">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#b58a2e" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="10"/><path d="M12 8v4M12 16h.01"/></svg>
          提交后将依次完成：IPFS 加密存储 → 哈希+时间戳写入 FISCO-BCOS 联盟链 → 颁发存证证书，过程不可撤销
        </div>

        <div class="panel-foot">
          <button class="ghost-btn lg" :disabled="loading" @click="goStep(2)">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M19 12H5M12 19l-7-7 7-7"/></svg>
            上一步
          </button>
          <button class="primary-btn submit" :disabled="loading || pendingCount === 0" @click="handleSubmit">
            <span v-if="!loading">
              <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M12 2L3 7v10l9 5 9-5V7l-9-5z"/><path d="M12 22V12M3 7l9 5 9-5"/></svg>
              提交链上存证
            </span>
            <span v-else class="loading-txt"><i class="spin"></i>{{ uploadingLabel }}</span>
          </button>
        </div>
      </section>
    </div>

    <!-- 安全保障条 -->
    <div class="assurance-strip">
      <div><svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#00b894" stroke-width="2" stroke-linecap="round"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>哈希上链，原文不泄露</div>
      <div><svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#00b894" stroke-width="2" stroke-linecap="round"><path d="M22 11.08V12a10 10 0 11-5.93-9.14"/><path d="M22 4L12 14.01l-3-3"/></svg>FISCO-BCOS 联盟链不可篡改</div>
      <div><svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#00b894" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="10"/><path d="M12 6v6l4 2"/></svg>精确到秒的时间戳证明</div>
    </div>

    <!-- ===== 上链成功 · 全屏仪式 ===== -->
    <Teleport to="body">
      <div v-if="ceremony.show" class="ceremony" ref="ceremonyEl">
        <canvas ref="ceremonyCanvas" class="ceremony__canvas"></canvas>

        <div class="ceremony__stage">
          <p class="ceremony__phase" ref="ceremonyPhaseEl">{{ ceremony.phaseText }}</p>

          <div class="cert-card" ref="certEl">
            <div class="cert-card__seal" ref="certSealEl">
              <svg width="64" height="64" viewBox="0 0 64 64" fill="none">
                <rect x="4.5" y="4.5" width="55" height="55" rx="13.5" stroke="#f0c674" stroke-width="3"/>
                <path d="M32 16 L48 32 L32 48 L16 32 Z" fill="rgba(246,198,107,0.16)" stroke="#f0c674" stroke-width="2.4" stroke-linejoin="round"/>
                <text x="32" y="38.5" text-anchor="middle" font-size="17" font-family="'Noto Serif SC','STZhongsong',serif" font-weight="700" fill="#f0c674">證</text>
              </svg>
              <i class="seal-ring"></i>
            </div>

            <div class="cert-card__head">
              <span class="cert-card__badge" :class="{ pending: !ceremony.onChain }">
                {{ ceremony.onChain ? '已确权 · ON CHAIN' : '已受理 · 待确权' }}
              </span>
              <h2>链上存证回执</h2>
            </div>

            <div class="cert-card__rows">
              <div class="crow"><span>作品</span><b>{{ ceremony.title }}</b></div>
              <div class="crow"><span>文件指纹</span><code>{{ shortHash(ceremony.fileHash) }}</code></div>
              <div class="crow" v-if="ceremony.txHash"><span>交易哈希</span><code>{{ shortHash(ceremony.txHash) }}</code></div>
              <div class="crow" v-if="ceremony.blockNumber"><span>区块高度</span><code>#{{ ceremony.blockNumber }}</code></div>
              <div class="crow"><span>存证时间</span><b>{{ ceremony.time }}</b></div>
              <div class="crow" v-if="ceremony.extraCount > 0"><span>同批作品</span><b>等 {{ ceremony.extraCount + 1 }} 件作品已一并上链</b></div>
            </div>

            <div class="cert-card__foot">
              <button class="primary-btn" @click="router.push('/works')">查看我的作品</button>
              <button class="ghost-btn lg light" @click="resetWizard">再传一件</button>
            </div>
          </div>
        </div>
      </div>
    </Teleport>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance } from 'element-plus'
import { gsap } from 'gsap'
import { ScrambleTextPlugin } from 'gsap/ScrambleTextPlugin'
import { uploadWork } from '../../api/work'
import { usePageIntro } from '../../composables/usePageMotion'

gsap.registerPlugin(ScrambleTextPlugin)

const router = useRouter()
const rootEl = ref<HTMLElement | null>(null)
usePageIntro(rootEl, [
  { selector: '.page-banner', y: 14 },
  { selector: '.chain-steps', y: 14, delay: 0.06 },
  { selector: '.wizard-shell, .assurance-strip', y: 16, delay: 0.12, stagger: 0.06 },
])

const reducedMotion =
  typeof window !== 'undefined' && window.matchMedia('(prefers-reduced-motion: reduce)').matches

// ---------------- 向导状态 ----------------
const wizardSteps = [
  { key: 'file', title: '上传文件', sub: '生成数字指纹' },
  { key: 'info', title: '作品信息', sub: '标题 · 类型 · 定价' },
  { key: 'confirm', title: '确认存证', sub: '哈希写入区块链' },
]
const step = ref(1)
const panel1 = ref<HTMLElement>()
const panel2 = ref<HTMLElement>()
const panel3 = ref<HTMLElement>()
const panels = () => [panel1.value, panel2.value, panel3.value]
let switching = false

const formRef = ref<FormInstance>()
const loading = ref(false)

interface FileItem {
  uid: number
  file: File
  status: 'pending' | 'uploading' | 'done' | 'error'
  hash: string | null
  hashDisplay: string
  hashState: 'idle' | 'hashing' | 'done' | 'skipped'
}
let uidSeed = 1
const files = ref<FileItem[]>([])
const fileInput = ref<HTMLInputElement>()
const dragActive = ref(false)

const fileRowEls: (HTMLElement | null)[] = []
function setFileRowRef(el: unknown, i: number) {
  fileRowEls[i] = (el as HTMLElement) ?? null
}
const hashEls: (HTMLElement | null)[] = []
function setHashElRef(el: unknown, i: number) {
  hashEls[i] = (el as HTMLElement) ?? null
}

const form = reactive({
  title: '',
  workType: null as number | null,
  description: '',
  licensePrice: '' as string,
  exclusivePrice: '' as string,
  sharedPrice: '' as string,
})

const rules = {
  title: [{ required: true, message: '请输入作品标题', trigger: 'blur' }],
  workType: [{ required: true, message: '请选择作品类型', trigger: 'change' }],
}

const pendingCount = computed(() => files.value.filter((f) => f.status !== 'done').length)
const uploadingLabel = computed(() => {
  const doneNow = files.value.filter((f) => f.status === 'done').length
  return `上链中 ${doneNow}/${files.value.length}…`
})

// ---------------- 工具 ----------------
function formatSize(bytes: number) {
  if (!bytes) return '0 B'
  const units = ['B', 'KB', 'MB', 'GB']
  let i = 0
  let s = bytes
  while (s >= 1024 && i < units.length - 1) {
    s /= 1024
    i++
  }
  return `${s.toFixed(1)} ${units[i]}`
}

function typeBadge(file: File) {
  if (file.type.startsWith('image/')) return 'IMG'
  if (file.type.startsWith('audio/')) return 'AUD'
  if (file.type.startsWith('video/')) return 'VID'
  return 'FILE'
}

function typeName(t: number | null) {
  return t === 1 ? '图片' : t === 2 ? '音频' : t === 3 ? '视频' : '—'
}

function shortHash(h: string | null) {
  if (!h) return '—'
  return h.length > 26 ? `${h.slice(0, 14)}…${h.slice(-8)}` : h
}

function inferWorkType(file: File): number | null {
  if (file.type.startsWith('image/')) return 1
  if (file.type.startsWith('audio/')) return 2
  if (file.type.startsWith('video/')) return 3
  return null
}

// ---------------- 文件 + 指纹 ----------------
const HASH_LIMIT = 64 * 1024 * 1024

async function sha256Hex(file: File): Promise<string> {
  const buf = await file.arrayBuffer()
  const digest = await crypto.subtle.digest('SHA-256', buf)
  return [...new Uint8Array(digest)].map((b) => b.toString(16).padStart(2, '0')).join('')
}

function addFiles(fileList: FileList | null) {
  if (!fileList || fileList.length === 0) return
  const startIdx = files.value.length
  for (let i = 0; i < fileList.length; i++) {
    files.value.push({
      uid: uidSeed++,
      file: fileList[i],
      status: 'pending',
      hash: null,
      hashDisplay: '',
      hashState: 'idle',
    })
  }
  if (form.workType === null) {
    form.workType = inferWorkType(files.value[0].file)
  }
  nextTick(() => {
    for (let i = startIdx; i < files.value.length; i++) digestFileAt(i)
  })
}

async function digestFileAt(idx: number) {
  const item = files.value[idx]
  if (!item) return
  if (item.file.size > HASH_LIMIT) {
    item.hashState = 'skipped'
    return
  }
  item.hashState = 'hashing'
  playHashParticles(idx)
  try {
    const hex = await sha256Hex(item.file)
    item.hash = hex
    item.hashDisplay = `${hex.slice(0, 18)}…${hex.slice(-10)}`
    item.hashState = 'done'
    if (!reducedMotion) {
      await nextTick()
      const el = hashEls[files.value.indexOf(item)]
      if (el) {
        gsap.to(el, {
          duration: 1.0,
          scrambleText: { text: item.hashDisplay, chars: '0123456789abcdef', speed: 0.5 },
          ease: 'none',
        })
      }
    }
  } catch {
    item.hashState = 'skipped'
  }
}

function handleFileInput(e: Event) {
  addFiles((e.target as HTMLInputElement).files)
  ;(e.target as HTMLInputElement).value = ''
}

function handleDrop(e: DragEvent) {
  dragActive.value = false
  addFiles(e.dataTransfer?.files ?? null)
}

function removeFileAt(idx: number) {
  files.value.splice(idx, 1)
}

// ---------------- 指纹粒子特效（Canvas 2D） ----------------
const fxCanvas = ref<HTMLCanvasElement>()
interface FxParticle { x: number; y: number; vx: number; vy: number; tx: number; ty: number; life: number; max: number; size: number; gold: boolean }
let fxParticles: FxParticle[] = []
let fxRaf = 0

function playHashParticles(idx: number) {
  if (reducedMotion) return
  const canvas = fxCanvas.value
  const stage = canvas?.parentElement
  if (!canvas || !stage) return

  nextTick(() => {
    const row = fileRowEls[idx]
    const stageRect = stage.getBoundingClientRect()
    canvas.width = stageRect.width * (window.devicePixelRatio || 1)
    canvas.height = stageRect.height * (window.devicePixelRatio || 1)

    const rowRect = row?.getBoundingClientRect()
    const sx = rowRect ? rowRect.left - stageRect.left + 34 : stageRect.width / 2
    const sy = rowRect ? rowRect.top - stageRect.top + 22 : stageRect.height / 2
    const tx = rowRect ? rowRect.left - stageRect.left + Math.min(rowRect.width - 60, 360) : stageRect.width * 0.7
    const ty = rowRect ? rowRect.bottom - stageRect.top - 16 : stageRect.height * 0.7

    const dpr = window.devicePixelRatio || 1
    for (let i = 0; i < 90; i++) {
      const a = Math.random() * Math.PI * 2
      const sp = 0.6 + Math.random() * 2.4
      fxParticles.push({
        x: (sx + (Math.random() - 0.5) * 30) * dpr,
        y: (sy + (Math.random() - 0.5) * 14) * dpr,
        vx: Math.cos(a) * sp * dpr,
        vy: (Math.sin(a) * sp - 0.6) * dpr,
        tx: (tx + (Math.random() - 0.5) * 90) * dpr,
        ty: (ty + (Math.random() - 0.5) * 8) * dpr,
        life: 0,
        max: 52 + Math.random() * 26,
        size: (0.9 + Math.random() * 1.7) * dpr,
        gold: Math.random() > 0.86,
      })
    }
    if (!fxRaf) fxTick()
  })
}

function fxTick() {
  fxRaf = requestAnimationFrame(fxTick)
  const canvas = fxCanvas.value
  const ctx = canvas?.getContext('2d')
  if (!canvas || !ctx) return
  ctx.clearRect(0, 0, canvas.width, canvas.height)

  fxParticles = fxParticles.filter((p) => p.life < p.max)
  if (fxParticles.length === 0) {
    cancelAnimationFrame(fxRaf)
    fxRaf = 0
    return
  }

  ctx.globalCompositeOperation = 'lighter'
  fxParticles.forEach((p) => {
    p.life++
    const t = p.life / p.max
    // 前段自由扩散，后段被指纹位置“吸住”
    const pull = t * t * 0.16
    p.vx += (p.tx - p.x) * pull * 0.02
    p.vy += (p.ty - p.y) * pull * 0.02
    p.vx *= 0.92
    p.vy *= 0.92
    p.x += p.vx
    p.y += p.vy
    const alpha = t < 0.18 ? t / 0.18 : 1 - (t - 0.18) / 0.82
    ctx.beginPath()
    ctx.fillStyle = p.gold
      ? `rgba(246, 198, 107, ${alpha * 0.95})`
      : `rgba(46, 232, 181, ${alpha * 0.9})`
    ctx.shadowColor = p.gold ? 'rgba(246,198,107,0.9)' : 'rgba(46,232,181,0.9)'
    ctx.shadowBlur = 7
    ctx.arc(p.x, p.y, p.size, 0, Math.PI * 2)
    ctx.fill()
  })
  ctx.globalCompositeOperation = 'source-over'
}

// ---------------- 步骤切换 ----------------
function goStep(n: number) {
  if (switching || n === step.value) return
  if (n === 2 && files.value.length === 0) {
    ElMessage.warning('请先选择文件')
    return
  }
  const from = panels()[step.value - 1]
  const to = panels()[n - 1]
  const dir = n > step.value ? 1 : -1
  if (reducedMotion || !from || !to) {
    step.value = n
    return
  }
  switching = true
  gsap.to(from, {
    autoAlpha: 0,
    x: -34 * dir,
    duration: 0.26,
    ease: 'power2.in',
    onComplete: () => {
      step.value = n
      gsap.set(from, { clearProps: 'all' })
      nextTick(() => {
        gsap.fromTo(
          to,
          { autoAlpha: 0, x: 46 * dir },
          {
            autoAlpha: 1,
            x: 0,
            duration: 0.4,
            ease: 'power3.out',
            clearProps: 'all',
            onComplete: () => {
              switching = false
            },
          },
        )
      })
    },
  })
}

function goBackTo(n: number) {
  if (n < step.value && !loading.value) goStep(n)
}

async function validateToConfirm() {
  try {
    await formRef.value?.validate()
    goStep(3)
  } catch {
    /* 校验提示由表单呈现 */
  }
}

// ---------------- 提交（保留原有业务逻辑） ----------------
interface ChainReceipt {
  title: string
  fileHash: string | null
  txHash: string | null
  blockNumber: number | null
  status: number | null
}

async function handleSubmit() {
  if (pendingCount.value === 0) return
  loading.value = true
  let successCount = 0
  const receipts: ChainReceipt[] = []
  const total = files.value.filter((f) => f.status !== 'done').length

  for (const item of files.value) {
    if (item.status === 'done') continue
    item.status = 'uploading'
    try {
      const fd = new FormData()
      fd.append('file', item.file)
      // 批量上传时，若只有1个文件用表单标题，否则用文件名
      const title =
        files.value.length === 1
          ? form.title
          : form.title + ' - ' + item.file.name.replace(/\.[^.]+$/, '')
      fd.append('title', title)
      fd.append('workType', String(form.workType))
      if (form.description) fd.append('description', form.description)
      if (form.exclusivePrice && Number(form.exclusivePrice) > 0) fd.append('exclusivePrice', form.exclusivePrice)
      if (form.sharedPrice && Number(form.sharedPrice) > 0) fd.append('sharedPrice', form.sharedPrice)
      const defaultPrice = form.sharedPrice || form.exclusivePrice || form.licensePrice
      if (defaultPrice && Number(defaultPrice) > 0) fd.append('licensePrice', defaultPrice)

      const res: any = await uploadWork(fd)
      const work = res?.data ?? {}
      receipts.push({
        title,
        fileHash: work.fileHash ?? item.hash,
        txHash: work.txHash ?? null,
        blockNumber: work.blockNumber ?? null,
        status: work.status ?? null,
      })
      item.status = 'done'
      successCount++
    } catch {
      item.status = 'error'
    }
  }

  loading.value = false
  if (successCount === 0) {
    ElMessage.error('上链失败，请检查网络后重试')
    return
  }
  if (successCount < total) {
    ElMessage.warning(`成功 ${successCount}/${total}，失败文件可在第一步重试`)
  }
  openCeremony(receipts)
}

// ---------------- 上链仪式 ----------------
const ceremony = reactive({
  show: false,
  phaseText: '',
  title: '',
  fileHash: null as string | null,
  txHash: null as string | null,
  blockNumber: null as number | null,
  onChain: false,
  time: '',
  extraCount: 0,
})
const ceremonyEl = ref<HTMLElement>()
const ceremonyCanvas = ref<HTMLCanvasElement>()
const ceremonyPhaseEl = ref<HTMLElement>()
const certEl = ref<HTMLElement>()
const certSealEl = ref<HTMLElement>()
let ceremonyRaf = 0
let ceremonyTl: gsap.core.Timeline | null = null

function openCeremony(receipts: ChainReceipt[]) {
  const first = receipts[0]
  ceremony.title = first.title
  ceremony.fileHash = first.fileHash
  ceremony.txHash = first.txHash
  ceremony.blockNumber = first.blockNumber
  ceremony.onChain = first.status === 1
  ceremony.time = new Date().toLocaleString('zh-CN', { hour12: false })
  ceremony.extraCount = receipts.length - 1
  ceremony.phaseText = ''
  ceremony.show = true
  nextTick(() => playCeremony())
}

function playCeremony() {
  const wrap = ceremonyEl.value
  const canvas = ceremonyCanvas.value
  const card = certEl.value
  const sealWrap = certSealEl.value
  if (!wrap || !canvas || !card || !sealWrap) return

  gsap.set(wrap, { autoAlpha: 0 })
  gsap.set(card, { autoAlpha: 0, rotateX: -68, y: -46, transformPerspective: 900 })
  const seal = sealWrap.querySelector('svg')
  const ring = sealWrap.querySelector('.seal-ring')
  if (seal) gsap.set(seal, { autoAlpha: 0, scale: 2.4, rotate: -14 })
  if (ring) gsap.set(ring, { autoAlpha: 0, scale: 0.4 })

  if (reducedMotion) {
    gsap.set(wrap, { autoAlpha: 1 })
    gsap.set(card, { autoAlpha: 1, rotateX: 0, y: 0 })
    if (seal) gsap.set(seal, { autoAlpha: 1, scale: 1, rotate: -8 })
    ceremony.phaseText = '区块已确认 · 存证完成'
    return
  }

  // ---- Canvas：区块点亮成链 ----
  const dpr = Math.min(window.devicePixelRatio || 1, 2)
  canvas.width = innerWidth * dpr
  canvas.height = innerHeight * dpr
  const ctx = canvas.getContext('2d')!
  const blocks = 6
  const size = Math.min(64, innerWidth / 12) * dpr
  const gap = size * 1.9
  const totalW = (blocks - 1) * gap
  const cx = (innerWidth * dpr) / 2 - totalW / 2
  const cy = (innerHeight * dpr) * 0.34
  const anim = { lit: 0, pulse: 0, burst: 0 }
  interface BurstP { x: number; y: number; vx: number; vy: number; life: number; max: number; size: number; gold: boolean }
  let burstParts: BurstP[] = []

  const draw = () => {
    ctx.clearRect(0, 0, canvas.width, canvas.height)
    ctx.save()
    ctx.globalCompositeOperation = 'lighter'

    for (let i = 0; i < blocks; i++) {
      const x = cx + i * gap
      const litAmt = Math.max(0, Math.min(1, anim.lit - i))
      const isLast = i === blocks - 1
      const color = isLast ? '246, 198, 107' : '46, 232, 181'

      // 连线
      if (i < blocks - 1) {
        const linkAmt = Math.max(0, Math.min(1, anim.lit - i - 0.5))
        ctx.strokeStyle = `rgba(46, 232, 181, ${0.12 + linkAmt * 0.5})`
        ctx.lineWidth = 1.6 * dpr
        ctx.beginPath()
        ctx.moveTo(x + size / 2, cy)
        ctx.lineTo(x + gap - size / 2, cy)
        ctx.stroke()
      }

      // 区块
      ctx.save()
      ctx.translate(x, cy)
      ctx.rotate(Math.PI / 4)
      const half = size / 2
      ctx.strokeStyle = `rgba(${color}, ${0.25 + litAmt * 0.75})`
      ctx.lineWidth = (1.8 + litAmt * 1.4) * dpr
      ctx.shadowColor = `rgba(${color}, ${litAmt})`
      ctx.shadowBlur = 26 * litAmt
      ctx.strokeRect(-half, -half, size, size)
      if (litAmt > 0.6) {
        ctx.fillStyle = `rgba(${color}, ${(litAmt - 0.6) * (isLast ? 0.5 : 0.16)})`
        ctx.fillRect(-half, -half, size, size)
      }
      ctx.restore()

      // 最后一块的扩散环
      if (isLast && anim.burst > 0) {
        for (let r = 0; r < 2; r++) {
          const t = Math.min(1, anim.burst + r * 0.18)
          ctx.strokeStyle = `rgba(246, 198, 107, ${(1 - t) * 0.55})`
          ctx.lineWidth = 2 * dpr
          ctx.beginPath()
          ctx.arc(x, cy, t * size * 4.2, 0, Math.PI * 2)
          ctx.stroke()
        }
      }
    }

    // 巡链脉冲
    if (anim.lit > 0 && anim.lit < blocks) {
      const px = cx + Math.min(anim.lit, blocks - 1) * gap
      ctx.fillStyle = 'rgba(159, 252, 226, 0.95)'
      ctx.shadowColor = 'rgba(46,232,181,1)'
      ctx.shadowBlur = 22
      ctx.beginPath()
      ctx.arc(px, cy, 4.2 * dpr, 0, Math.PI * 2)
      ctx.fill()
    }

    // 金粒爆发
    burstParts = burstParts.filter((p) => p.life < p.max)
    burstParts.forEach((p) => {
      p.life++
      p.x += p.vx
      p.y += p.vy
      p.vy += 0.05 * dpr
      p.vx *= 0.985
      const a = 1 - p.life / p.max
      ctx.fillStyle = p.gold ? `rgba(246,198,107,${a})` : `rgba(46,232,181,${a * 0.9})`
      ctx.shadowColor = p.gold ? 'rgba(246,198,107,0.9)' : 'rgba(46,232,181,0.9)'
      ctx.shadowBlur = 8
      ctx.beginPath()
      ctx.arc(p.x, p.y, p.size, 0, Math.PI * 2)
      ctx.fill()
    })

    ctx.restore()
  }

  const tick = () => {
    ceremonyRaf = requestAnimationFrame(tick)
    draw()
  }
  tick()

  const spawnBurst = () => {
    const x = cx + (blocks - 1) * gap
    for (let i = 0; i < 130; i++) {
      const a = Math.random() * Math.PI * 2
      const sp = (1 + Math.random() * 4.6) * dpr
      burstParts.push({
        x,
        y: cy,
        vx: Math.cos(a) * sp,
        vy: Math.sin(a) * sp - 1.2 * dpr,
        life: 0,
        max: 60 + Math.random() * 40,
        size: (1 + Math.random() * 1.8) * dpr,
        gold: Math.random() > 0.45,
      })
    }
  }

  // ---- 总时间轴 ----
  ceremonyTl = gsap.timeline()
  ceremonyTl
    .to(wrap, { autoAlpha: 1, duration: 0.45, ease: 'power1.out' })
    .add(() => (ceremony.phaseText = '正在广播交易，区块确认中…'))
    .to(anim, { lit: blocks, duration: 2.2, ease: 'power1.inOut' }, 0.3)
    .add(() => {
      ceremony.phaseText = '区块已确认 · 存证完成'
      spawnBurst()
    }, 2.6)
    .to(anim, { burst: 1, duration: 1.4, ease: 'power2.out' }, 2.6)
    .to(card, { autoAlpha: 1, rotateX: 0, y: 0, duration: 0.85, ease: 'back.out(1.4)' }, 3.0)
  if (seal && ring) {
    ceremonyTl
      .to(seal, { autoAlpha: 1, scale: 1, rotate: -8, duration: 0.3, ease: 'power4.in' }, 3.9)
      .fromTo(
        ring,
        { autoAlpha: 0.9, scale: 0.4 },
        { autoAlpha: 0, scale: 2.6, duration: 0.9, ease: 'power2.out' },
        4.2,
      )
  }
}

function resetWizard() {
  ceremonyTl?.kill()
  ceremonyTl = null
  cancelAnimationFrame(ceremonyRaf)
  ceremonyRaf = 0
  ceremony.show = false
  files.value = []
  form.title = ''
  form.description = ''
  form.exclusivePrice = ''
  form.sharedPrice = ''
  step.value = 1
}

onBeforeUnmount(() => {
  cancelAnimationFrame(fxRaf)
  cancelAnimationFrame(ceremonyRaf)
  ceremonyTl?.kill()
})

if (import.meta.env.DEV) {
  // 开发环境调试钩子：无后端时预览上链仪式
  ;(window as any).__upDbg = { openCeremony }
}
</script>

<style scoped>
.upload-page { max-width: 980px; margin: 0 auto; }

/* ===== Banner（沿用原风格） ===== */
.page-banner {
  position: relative; border-radius: 18px; padding: 34px 32px; margin-bottom: 22px;
  background: linear-gradient(135deg, #1a1f36 0%, #2d3a6e 50%, #1a1f36 100%);
  overflow: hidden;
}
.banner-deco { position: absolute; inset: 0; pointer-events: none; }
.bd-c1 { position: absolute; width: 240px; height: 240px; border-radius: 50%; opacity: 0.07; background: #00b894; top: -60px; right: -40px; }
.bd-c2 { position: absolute; width: 160px; height: 160px; border-radius: 50%; opacity: 0.06; background: #6c5ce7; bottom: -50px; left: -30px; }
.banner-inner { position: relative; z-index: 1; }
.page-banner h1 { font-size: 24px; font-weight: 700; color: #fff; margin-bottom: 6px; letter-spacing: -0.5px; }
.page-banner p { font-size: 14px; color: rgba(255,255,255,0.6); }

/* ===== 链式步骤条 ===== */
.chain-steps {
  display: flex; align-items: center; gap: 10px;
  padding: 18px 22px; margin-bottom: 18px;
  background: #fff; border: 1px solid var(--border-light); border-radius: 14px;
}
.chain-node { display: flex; align-items: center; gap: 11px; cursor: default; }
.chain-node.done { cursor: pointer; }
.chain-node__diamond {
  width: 34px; height: 34px; flex-shrink: 0;
  display: flex; align-items: center; justify-content: center;
  border: 2px solid var(--border-color); border-radius: 9px;
  transform: rotate(45deg); transition: all 0.35s; color: var(--text-tertiary);
  background: #fff;
}
.chain-node__diamond i, .chain-node__diamond svg { transform: rotate(-45deg); font-style: normal; font-size: 13px; font-weight: 700; }
.chain-node.active .chain-node__diamond {
  border-color: #00b894; color: #00b894;
  box-shadow: 0 0 0 4px rgba(0, 184, 148, 0.12), 0 0 18px rgba(0, 184, 148, 0.25);
  animation: diamond-pulse 2.2s ease-in-out infinite;
}
.chain-node.done .chain-node__diamond {
  border-color: #00b894; background: linear-gradient(135deg, #00b894, #26d0a8); color: #fff;
}
@keyframes diamond-pulse {
  0%, 100% { box-shadow: 0 0 0 4px rgba(0,184,148,0.12), 0 0 18px rgba(0,184,148,0.25); }
  50% { box-shadow: 0 0 0 6px rgba(0,184,148,0.08), 0 0 26px rgba(0,184,148,0.4); }
}
.chain-node__text { display: flex; flex-direction: column; line-height: 1.3; }
.chain-node__text b { font-size: 13.5px; color: var(--text-primary); }
.chain-node__text small { font-size: 11px; color: var(--text-tertiary); }
.chain-node.active .chain-node__text b { color: #00956d; }
.chain-link { flex: 1; height: 2px; background: var(--border-light); border-radius: 2px; position: relative; overflow: hidden; }
.chain-link i {
  position: absolute; inset: 0; transform: scaleX(0); transform-origin: left;
  background: linear-gradient(90deg, #00b894, #26d0a8); transition: transform 0.6s var(--ease-out-expo, ease);
}
.chain-link.filled i { transform: scaleX(1); }

/* ===== 向导面板 ===== */
.wizard-shell { position: relative; }
.wizard-panel {
  background: #fff; border: 1px solid var(--border-light);
  border-radius: 16px; padding: 28px;
}

/* —— Step1 链上空间投放区 —— */
.drop-stage {
  position: relative; border-radius: 14px; overflow: hidden;
  background:
    radial-gradient(420px 200px at 80% 0%, rgba(0, 184, 148, 0.12), transparent 70%),
    radial-gradient(380px 220px at 12% 100%, rgba(108, 92, 231, 0.1), transparent 70%),
    linear-gradient(160deg, #0b1322, #101b30);
  border: 1.5px dashed rgba(46, 232, 181, 0.35);
  transition: border-color 0.3s, box-shadow 0.3s;
  min-height: 230px;
}
.drop-stage.dragging { border-color: #2ee8b5; box-shadow: 0 0 0 4px rgba(46, 232, 181, 0.12), inset 0 0 60px rgba(46, 232, 181, 0.06); }
.drop-stage.has-file { border-style: solid; border-color: rgba(46, 232, 181, 0.22); }
.drop-stage__fx { position: absolute; inset: 0; width: 100%; height: 100%; pointer-events: none; z-index: 3; }

.drop-empty { position: relative; z-index: 2; padding: 46px 20px; text-align: center; cursor: pointer; }
.drop-empty__icon {
  display: inline-flex; align-items: center; justify-content: center;
  width: 64px; height: 64px; border-radius: 16px; margin-bottom: 14px;
  background: rgba(46, 232, 181, 0.1); border: 1px solid rgba(46, 232, 181, 0.3);
  color: #2ee8b5; transition: transform 0.3s;
}
.drop-empty:hover .drop-empty__icon { transform: translateY(-3px); }
.drop-empty p { font-size: 14.5px; color: rgba(238, 246, 243, 0.85); margin-bottom: 6px; }
.drop-empty .link { color: #2ee8b5; font-weight: 600; }
.drop-empty small { font-size: 12px; color: rgba(238, 246, 243, 0.42); }

.file-stack { position: relative; z-index: 2; padding: 16px 18px; }
.file-stack__head {
  display: flex; align-items: center; justify-content: space-between;
  font-size: 12.5px; color: rgba(238, 246, 243, 0.6); margin-bottom: 10px;
}
.file-row {
  border: 1px solid rgba(127, 216, 255, 0.12); border-radius: 12px;
  background: rgba(13, 22, 38, 0.66); backdrop-filter: blur(6px);
  padding: 11px 14px; margin-bottom: 8px; transition: border-color 0.3s;
}
.file-row:hover { border-color: rgba(46, 232, 181, 0.3); }
.file-row.error { border-color: rgba(255, 94, 122, 0.45); }
.file-row__main { display: flex; align-items: center; gap: 11px; }
.file-row__type {
  flex-shrink: 0; font-size: 10px; font-weight: 700; letter-spacing: 1px;
  color: #2ee8b5; background: rgba(46, 232, 181, 0.1);
  border: 1px solid rgba(46, 232, 181, 0.3); border-radius: 6px; padding: 4px 7px;
  font-family: ui-monospace, Consolas, monospace;
}
.file-row__meta { flex: 1; min-width: 0; }
.file-row__name {
  font-size: 13px; font-weight: 500; color: rgba(238, 246, 243, 0.92);
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.file-row__size { font-size: 11px; color: rgba(238, 246, 243, 0.42); display: flex; gap: 8px; margin-top: 2px; }
.st { font-weight: 600; }
.st.done { color: #2ee8b5; }
.st.up { color: #7fd8ff; }
.st.err { color: #ff5e7a; }
.file-row__remove {
  width: 26px; height: 26px; flex-shrink: 0; border: none; border-radius: 7px;
  background: rgba(255, 94, 122, 0.12); color: #ff5e7a; cursor: pointer;
  display: flex; align-items: center; justify-content: center; transition: background 0.2s;
}
.file-row__remove:hover { background: rgba(255, 94, 122, 0.25); }
.file-row__hash {
  display: flex; align-items: center; gap: 9px; margin-top: 9px;
  padding-top: 9px; border-top: 1px dashed rgba(127, 216, 255, 0.1);
}
.hash-label {
  flex-shrink: 0; font-size: 9.5px; font-weight: 700; letter-spacing: 1.5px;
  color: rgba(246, 198, 107, 0.85); font-family: ui-monospace, Consolas, monospace;
}
.file-row__hash code {
  font-size: 11.5px; color: rgba(127, 216, 255, 0.85);
  font-family: ui-monospace, Consolas, monospace; letter-spacing: 0.4px;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.file-row__hash code.hashing { color: rgba(238, 246, 243, 0.4); }
.file-row__hash code.skipped { color: rgba(238, 246, 243, 0.38); }

.ghost-btn {
  padding: 5px 13px; background: rgba(46, 232, 181, 0.08); color: #2ee8b5;
  border: 1px solid rgba(46, 232, 181, 0.3); border-radius: 7px;
  font-size: 12px; font-weight: 500; cursor: pointer; transition: all 0.2s;
}
.ghost-btn:hover { background: rgba(46, 232, 181, 0.16); }
.ghost-btn.lg {
  padding: 12px 24px; font-size: 14px; border-radius: 11px;
  background: #fff; color: var(--text-secondary); border: 1.5px solid var(--border-color);
  display: inline-flex; align-items: center; gap: 8px;
}
.ghost-btn.lg:hover { border-color: var(--text-tertiary); background: var(--bg-hover); }
.ghost-btn.lg.light { background: transparent; color: rgba(238,246,243,0.85); border-color: rgba(238,246,243,0.3); }
.ghost-btn.lg.light:hover { border-color: rgba(238,246,243,0.6); background: rgba(255,255,255,0.06); }
.ghost-btn:disabled { opacity: 0.5; cursor: not-allowed; }

/* —— 面板底部 —— */
.panel-foot { display: flex; align-items: center; justify-content: space-between; margin-top: 22px; gap: 14px; }
.panel-foot__hint { display: flex; align-items: center; gap: 8px; font-size: 12.5px; color: var(--text-tertiary); }
.primary-btn {
  display: inline-flex; align-items: center; gap: 9px;
  padding: 13px 28px; border: none; border-radius: 11px;
  background: linear-gradient(135deg, #00b894, #00cec9);
  color: #fff; font-size: 14.5px; font-weight: 600; cursor: pointer;
  box-shadow: 0 4px 16px rgba(0, 184, 148, 0.25);
  transition: transform 0.25s, box-shadow 0.25s;
}
.primary-btn:not(:disabled):hover { transform: translateY(-2px); box-shadow: 0 8px 26px rgba(0, 184, 148, 0.38); }
.primary-btn:disabled { opacity: 0.55; cursor: not-allowed; }
.primary-btn.submit { padding: 14px 34px; }
.primary-btn span { display: inline-flex; align-items: center; gap: 8px; }
.loading-txt .spin {
  width: 14px; height: 14px; border-radius: 50%; display: inline-block;
  border: 2px solid rgba(255,255,255,0.35); border-top-color: #fff;
  animation: spin 0.8s linear infinite;
}
@keyframes spin { to { transform: rotate(360deg); } }

/* —— Step2 表单（沿用原风格） —— */
.type-selector { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; width: 100%; }
.type-option {
  display: flex; flex-direction: column; align-items: center; gap: 6px;
  padding: 18px 12px; border: 1.5px solid var(--border-color); border-radius: 12px;
  cursor: pointer; transition: all 0.25s; background: #fff;
}
.type-option svg { color: var(--text-tertiary); transition: color 0.25s; }
.type-option span { font-size: 13px; font-weight: 600; color: var(--text-primary); }
.type-option small { font-size: 11px; color: var(--text-tertiary); }
.type-option:hover { border-color: var(--text-tertiary); background: #fafbfc; }
.type-option.active {
  border-color: #00b894; background: rgba(0,184,148,0.04);
  box-shadow: 0 0 0 3px rgba(0,184,148,0.1);
}
.type-option.active svg { color: #00b894; }

.price-group { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; width: 100%; }
.price-item {
  padding: 16px; border: 1px solid var(--border-light); border-radius: 12px;
  background: #fafbfc; transition: all 0.25s;
}
.price-item:hover { border-color: rgba(0, 184, 148, 0.3); background: #fff; }
.price-label-row { display: flex; align-items: center; gap: 6px; margin-bottom: 10px; flex-wrap: wrap; }
.price-icon {
  width: 28px; height: 28px; border-radius: 8px;
  display: flex; align-items: center; justify-content: center; flex-shrink: 0;
}
.price-icon.exclusive { background: linear-gradient(135deg, #fef3c7, #fde68a); color: #d97706; }
.price-icon.shared { background: linear-gradient(135deg, #d1fae5, #a7f3d0); color: #059669; }
.price-name { font-size: 13px; font-weight: 600; color: var(--text-primary); }
.price-tip { font-size: 11px; color: var(--text-tertiary); flex-basis: 100%; margin-left: 34px; margin-top: -2px; }
.price-hint { font-size: 12px; color: var(--text-tertiary); margin-top: 6px; }

/* —— Step3 确认 —— */
.confirm-grid { display: grid; grid-template-columns: 1fr 1.2fr; gap: 16px; }
.confirm-card {
  border: 1px solid var(--border-light); border-radius: 13px; padding: 20px;
  background: #fafbfc;
}
.confirm-card h3 { font-size: 14px; font-weight: 600; color: var(--text-primary); margin-bottom: 14px; }
.confirm-card h3 em {
  font-style: normal; font-size: 12px; color: #00956d;
  background: rgba(0, 184, 148, 0.1); border-radius: 6px; padding: 2px 8px; margin-left: 6px;
}
.kv { display: flex; gap: 12px; padding: 7px 0; font-size: 13px; }
.kv span { flex-shrink: 0; width: 42px; color: var(--text-tertiary); }
.kv b { font-weight: 500; color: var(--text-primary); }
.kv .clamp { display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.confirm-file { display: flex; align-items: center; gap: 9px; padding: 7px 0; font-size: 12.5px; border-bottom: 1px dashed var(--border-light); }
.confirm-file:last-child { border-bottom: none; }
.confirm-file .dot { width: 7px; height: 7px; border-radius: 50%; background: var(--text-disabled); flex-shrink: 0; }
.confirm-file .dot.done { background: #00b894; }
.confirm-file .dot.uploading { background: #0284c7; animation: diamond-pulse 1s infinite; }
.confirm-file .dot.error { background: #e11d48; }
.confirm-file .nm { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; color: var(--text-primary); }
.confirm-file .hs { font-size: 11px; color: var(--text-tertiary); font-family: ui-monospace, Consolas, monospace; }
.st-txt { font-size: 11px; font-weight: 600; color: #059669; }
.st-txt.up { color: #0284c7; }
.st-txt.err { color: #dc2626; }

.chain-notice {
  display: flex; align-items: center; gap: 10px;
  margin-top: 16px; padding: 12px 16px; border-radius: 11px;
  background: rgba(245, 158, 11, 0.07); border: 1px solid rgba(245, 158, 11, 0.2);
  font-size: 12.5px; color: #92670f; line-height: 1.7;
}

/* ===== 安全保障条 ===== */
.assurance-strip {
  display: flex; gap: 26px; flex-wrap: wrap;
  margin-top: 16px; padding: 14px 22px;
  background: #fff; border: 1px solid var(--border-light); border-radius: 13px;
}
.assurance-strip div { display: flex; align-items: center; gap: 8px; font-size: 12.5px; color: var(--text-secondary); }

/* ===== 上链仪式 ===== */
.ceremony {
  position: fixed; inset: 0; z-index: 3000;
  background: rgba(4, 8, 15, 0.94);
  backdrop-filter: blur(10px);
}
.ceremony__canvas { position: absolute; inset: 0; width: 100%; height: 100%; }
.ceremony__stage {
  position: relative; height: 100%;
  display: flex; flex-direction: column; align-items: center; justify-content: flex-end;
  padding-bottom: 7vh;
}
.ceremony__phase {
  position: absolute; top: 14vh; left: 0; right: 0; text-align: center;
  font-size: 14px; letter-spacing: 4px; color: rgba(238, 246, 243, 0.65);
  font-family: ui-monospace, Consolas, monospace;
}
.cert-card {
  position: relative; width: min(560px, 92vw);
  border-radius: 18px; padding: 30px 34px;
  background: linear-gradient(165deg, rgba(16, 27, 46, 0.96), rgba(9, 15, 27, 0.96));
  border: 1px solid rgba(246, 198, 107, 0.22);
  box-shadow: 0 30px 90px rgba(0, 0, 0, 0.6), inset 0 1px 0 rgba(255, 255, 255, 0.06);
}
.cert-card__seal { position: absolute; top: -8px; right: 22px; }
.cert-card__seal .seal-ring {
  position: absolute; inset: -12px; border: 2px solid rgba(246, 198, 107, 0.8);
  border-radius: 50%; pointer-events: none;
}
.cert-card__head { margin-bottom: 18px; }
.cert-card__badge {
  display: inline-block; font-size: 11px; font-weight: 700; letter-spacing: 2px;
  color: #04231b; background: linear-gradient(120deg, #00b894, #2ee8b5);
  border-radius: 999px; padding: 5px 14px; margin-bottom: 12px;
}
.cert-card__badge.pending { background: linear-gradient(120deg, #f59e0b, #fbbf24); color: #3d2a02; }
.cert-card__head h2 {
  font-family: 'Noto Serif SC', 'STZhongsong', serif;
  font-size: 24px; letter-spacing: 0.18em; color: #eef6f3; margin: 0;
}
.cert-card__rows { border-top: 1px dashed rgba(127, 216, 255, 0.16); padding-top: 14px; }
.crow { display: flex; gap: 14px; padding: 7px 0; font-size: 13.5px; align-items: baseline; }
.crow span { flex-shrink: 0; width: 70px; color: rgba(238, 246, 243, 0.45); font-size: 12.5px; }
.crow b { color: rgba(238, 246, 243, 0.95); font-weight: 500; }
.crow code { color: #7fd8ff; font-family: ui-monospace, Consolas, monospace; font-size: 12.5px; letter-spacing: 0.4px; }
.cert-card__foot { display: flex; gap: 14px; margin-top: 22px; }

/* ===== 响应式 ===== */
@media (max-width: 860px) {
  .confirm-grid { grid-template-columns: 1fr; }
  .chain-node__text small { display: none; }
}
@media (max-width: 640px) {
  .type-selector { grid-template-columns: 1fr; }
  .price-group { grid-template-columns: 1fr; }
  .chain-steps { flex-wrap: wrap; }
  .chain-link { min-width: 20px; }
  .panel-foot { flex-direction: column-reverse; align-items: stretch; }
  .panel-foot .primary-btn, .panel-foot .ghost-btn.lg { justify-content: center; }
}
</style>
