<template>
  <div class="infringement-page">
    <div class="page-banner">
      <div class="banner-deco"><div class="bd1"></div><div class="bd2"></div></div>
      <div class="banner-inner">
        <h1>侵权取证</h1>
        <p>通过文件哈希比对检测侵权，提交举报并生成链上存证</p>
      </div>
    </div>

    <!-- 举报表单 -->
    <div class="report-card">
      <h3>
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
          <circle cx="11" cy="11" r="8"/><path d="M21 21l-4.35-4.35"/>
        </svg>
        提交侵权举报
      </h3>
      <p class="report-desc">上传可疑文件或输入文件哈希值进行比对检测</p>
      <div class="report-form">
        <div class="form-field">
          <label>上传可疑文件</label>
          <div
            class="drop-zone"
            :class="{ dragging: isDragging, hashing: isHashing }"
            @dragover.prevent="isDragging = true"
            @dragleave="isDragging = false"
            @drop.prevent="handleFileDrop"
            @click="($refs.fileInput as HTMLInputElement)?.click()"
          >
            <input ref="fileInput" type="file" style="display:none" @change="handleFileSelect" />
            <svg v-if="!isHashing && !fileName" width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="#94a3b8" stroke-width="1.5" stroke-linecap="round">
              <path d="M21 15v4a2 2 0 01-2 2H5a2 2 0 01-2-2v-4M17 8l-5-5-5 5M12 3v12"/>
            </svg>
            <svg v-if="isHashing" class="spin" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="#00b894" stroke-width="2"><path d="M12 2v4M12 18v4M4.93 4.93l2.83 2.83M16.24 16.24l2.83 2.83M2 12h4M18 12h4M4.93 19.07l2.83-2.83M16.24 7.76l2.83-2.83"/></svg>
            <span v-if="isHashing">正在计算哈希...</span>
            <span v-else-if="fileName" class="file-name">{{ fileName }}</span>
            <span v-else>拖拽文件到此处，或点击选择文件</span>
            <span class="drop-hint" v-if="!isHashing && !fileName">系统将自动计算 SHA-256 哈希值</span>
          </div>
        </div>
        <div class="form-field">
          <label>可疑文件哈希</label>
          <div class="input-row">
            <input v-model="suspectHash" placeholder="输入 SHA-256 哈希值或上传文件自动生成..." class="hash-input" />
            <button class="btn-submit" :disabled="!suspectHash.trim() || submitting" @click="handleReport">
              {{ submitting ? '提交中...' : '提交举报' }}
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- 图片相似度检测 -->
    <div class="detect-card">
      <h3>
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
          <rect x="3" y="3" width="18" height="18" rx="2"/>
          <circle cx="8.5" cy="8.5" r="1.5"/>
          <polyline points="21 15 16 10 5 21"/>
        </svg>
        图片相似度检测 (pHash)
      </h3>
      <p class="report-desc">上传图片，系统将通过感知哈希算法与已确权作品进行相似度比对，即使图片被裁剪/缩放/压缩也能识别</p>
      <div class="detect-upload">
        <div
          class="drop-zone detect-zone"
          :class="{ dragging: isDetectDragging, hashing: detecting }"
          @dragover.prevent="isDetectDragging = true"
          @dragleave="isDetectDragging = false"
          @drop.prevent="handleDetectDrop"
          @click="($refs.detectInput as HTMLInputElement)?.click()"
        >
          <input ref="detectInput" type="file" accept="image/*" style="display:none" @change="handleDetectSelect" />
          <svg v-if="!detecting && !detectFileName" width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="#3b82f6" stroke-width="1.5" stroke-linecap="round">
            <rect x="3" y="3" width="18" height="18" rx="2"/>
            <circle cx="8.5" cy="8.5" r="1.5"/>
            <polyline points="21 15 16 10 5 21"/>
          </svg>
          <svg v-if="detecting" class="spin" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="#3b82f6" stroke-width="2"><path d="M12 2v4M12 18v4M4.93 4.93l2.83 2.83M16.24 16.24l2.83 2.83M2 12h4M18 12h4M4.93 19.07l2.83-2.83M16.24 7.76l2.83-2.83"/></svg>
          <span v-if="detecting">正在检测相似度...</span>
          <span v-else-if="detectFileName" class="file-name">{{ detectFileName }}</span>
          <span v-else>拖拽图片到此处，或点击选择图片</span>
          <span class="drop-hint" v-if="!detecting && !detectFileName">支持 JPG、PNG、BMP、WebP 等格式</span>
        </div>
      </div>

      <!-- 检测结果 -->
      <div class="detect-results" v-if="detectResults.length > 0">
        <h4>检测结果（找到 {{ detectResults.length }} 个相似作品）</h4>
        <div class="detect-item" v-for="(r, idx) in detectResults" :key="idx">
          <div class="detect-similarity" :class="simClass(r.similarity)">
            {{ r.similarity }}%
          </div>
          <div class="detect-info">
            <div class="detect-title">{{ r.title }}</div>
            <div class="detect-type">
              <span class="match-type-badge">{{ r.matchType }}</span>
              <span class="detect-hash">{{ r.fileHash?.substring(0, 16) }}...</span>
            </div>
          </div>
          <router-link :to="'/work/' + r.workId" class="detect-link">查看 →</router-link>
        </div>
      </div>
      <div class="detect-results empty-detect" v-if="detectDone && detectResults.length === 0">
        <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="#10b981" stroke-width="2" stroke-linecap="round">
          <path d="M22 11.08V12a10 10 0 11-5.93-9.14"/>
          <polyline points="22 4 12 14.01 9 11.01"/>
        </svg>
        <span>未检测到相似作品，该图片可能为原创内容</span>
      </div>
    </div>

    <!-- 音频指纹检测 -->
    <div class="detect-card" style="border-left-color: #8b5cf6;">
      <h3>
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#8b5cf6" stroke-width="2" stroke-linecap="round">
          <path d="M9 18V5l12-2v13"/><circle cx="6" cy="18" r="3"/><circle cx="18" cy="16" r="3"/>
        </svg>
        音频指纹检测
      </h3>
      <p class="report-desc">上传音频文件，系统将通过频谱指纹算法与已确权音频作品进行相似度比对</p>
      <div class="detect-upload">
        <div
          class="drop-zone detect-zone"
          :class="{ dragging: isAudioDragging, hashing: audioDetecting }"
          style="border-color: #c4b5fd;"
          @dragover.prevent="isAudioDragging = true"
          @dragleave="isAudioDragging = false"
          @drop.prevent="handleAudioDrop"
          @click="($refs.audioInput as HTMLInputElement)?.click()"
        >
          <input ref="audioInput" type="file" accept="audio/*" style="display:none" @change="handleAudioSelect" />
          <svg v-if="!audioDetecting && !audioDetectFileName" width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="#8b5cf6" stroke-width="1.5" stroke-linecap="round">
            <path d="M9 18V5l12-2v13"/><circle cx="6" cy="18" r="3"/><circle cx="18" cy="16" r="3"/>
          </svg>
          <svg v-if="audioDetecting" class="spin" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="#8b5cf6" stroke-width="2"><path d="M12 2v4M12 18v4M4.93 4.93l2.83 2.83M16.24 16.24l2.83 2.83M2 12h4M18 12h4M4.93 19.07l2.83-2.83M16.24 7.76l2.83-2.83"/></svg>
          <span v-if="audioDetecting">正在检测音频相似度...</span>
          <span v-else-if="audioDetectFileName" class="file-name">{{ audioDetectFileName }}</span>
          <span v-else>拖拽音频到此处，或点击选择音频文件</span>
          <span class="drop-hint" v-if="!audioDetecting && !audioDetectFileName">支持 WAV、MP3、FLAC 等格式</span>
        </div>
      </div>

      <div class="detect-results" v-if="audioDetectResults.length > 0">
        <h4>检测结果（找到 {{ audioDetectResults.length }} 个相似音频）</h4>
        <div class="detect-item" v-for="(r, idx) in audioDetectResults" :key="idx">
          <div class="detect-similarity" :class="simClass(r.similarity)">
            {{ r.similarity }}%
          </div>
          <div class="detect-info">
            <div class="detect-title">{{ r.title }}</div>
            <div class="detect-type">
              <span class="match-type-badge" style="background: rgba(139,92,246,0.1); color: #7c3aed;">{{ r.matchType }}</span>
              <span class="detect-hash">{{ r.fileHash?.substring(0, 16) }}...</span>
            </div>
          </div>
          <router-link :to="'/work/' + r.workId" class="detect-link">查看 →</router-link>
        </div>
      </div>
      <div class="detect-results empty-detect" v-if="audioDetectDone && audioDetectResults.length === 0">
        <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="#10b981" stroke-width="2" stroke-linecap="round">
          <path d="M22 11.08V12a10 10 0 11-5.93-9.14"/>
          <polyline points="22 4 12 14.01 9 11.01"/>
        </svg>
        <span>未检测到相似音频，该文件可能为原创内容</span>
      </div>
    </div>

    <!-- 举报记录 -->
    <div class="section-head">
      <h2>我的举报记录</h2>
    </div>

    <div class="records-list" v-loading="loading">
      <div v-if="!loading && list.length === 0" class="empty">
        <svg width="40" height="40" viewBox="0 0 24 24" fill="none" stroke="#c1c9d2" stroke-width="1.5" stroke-linecap="round">
          <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/>
          <path d="M9 12l2 2 4-4"/>
        </svg>
        <h3>暂无举报记录</h3>
        <p>您尚未提交过侵权举报</p>
      </div>

      <div class="record-card" v-for="item in list" :key="item.id">
        <div class="card-indicator" :class="infStatusClass(item.status)"></div>
        <div class="card-main">
          <div class="card-top-row">
            <h3>举报 #{{ item.id }}</h3>
            <span class="status-tag" :class="infStatusClass(item.status)">
              {{ infStatusLabel(item.status) }}
            </span>
          </div>
          <div class="card-meta">
            <span>可疑哈希：</span>
            <code class="hash-text hash-clickable" @click="copyHash(item.suspectHash)" title="点击复制">{{ item.suspectHash }}</code>
            <button class="btn-copy-sm" @click="copyHash(item.suspectHash)">
              <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><rect x="9" y="9" width="13" height="13" rx="2" ry="2"/><path d="M5 15H4a2 2 0 01-2-2V4a2 2 0 012-2h9a2 2 0 012 2v1"/></svg>
            </button>
          </div>
          <div class="card-meta match-meta" v-if="item.matchResult === 1">
            <router-link :to="'/work/' + (item.matchedWorkId || item.workId)" class="match-link">匹配作品 #{{ item.matchedWorkId || item.workId }}</router-link>
            <span v-if="item.matchedTitle" class="matched-title">{{ item.matchedTitle }}</span>
            <span class="sep">·</span>
            <span>匹配度 {{ item.similarity ?? 100 }}%</span>
          </div>
          <div class="card-meta no-match" v-else-if="item.matchResult === 2">
            未匹配到已确权作品
          </div>
          <div class="card-time">{{ item.createdAt }}</div>
        </div>
      </div>
    </div>

    <div class="pagination-wrap" v-if="total > size">
      <el-pagination
        background
        layout="prev, pager, next"
        :total="total"
        v-model:current-page="page"
        :page-size="size"
        @current-change="loadData"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { reportInfringement, getMyInfringements, detectByImage, detectByAudio } from '../../api/infringement'

const router = useRouter()

const suspectHash = ref('')
const submitting = ref(false)
const isDragging = ref(false)
const isHashing = ref(false)
const fileName = ref('')
const list = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)

async function computeSHA256(file: File): Promise<string> {
  const buffer = await file.arrayBuffer()
  const hashBuffer = await crypto.subtle.digest('SHA-256', buffer)
  const hashArray = Array.from(new Uint8Array(hashBuffer))
  return hashArray.map(b => b.toString(16).padStart(2, '0')).join('')
}

async function processFile(file: File) {
  fileName.value = file.name
  isHashing.value = true
  try {
    suspectHash.value = await computeSHA256(file)
  } catch {
    ElMessage.error('哈希计算失败')
  } finally {
    isHashing.value = false
  }
}

function handleFileDrop(e: DragEvent) {
  isDragging.value = false
  const file = e.dataTransfer?.files[0]
  if (file) processFile(file)
}

function handleFileSelect(e: Event) {
  const file = (e.target as HTMLInputElement).files?.[0]
  if (file) processFile(file)
}

async function loadData() {
  loading.value = true
  try {
    const res: any = await getMyInfringements(page.value, size.value)
    list.value = res.data?.records || res.data || []
    total.value = res.data?.total || list.value.length
  } catch {
    list.value = []
  } finally {
    loading.value = false
  }
}

async function handleReport() {
  if (!suspectHash.value.trim()) return
  submitting.value = true
  try {
    await reportInfringement({ suspectHash: suspectHash.value.trim() })
    ElMessage.success('举报已提交，系统将自动进行哈希比对')
    suspectHash.value = ''
    loadData()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.msg || '举报失败')
  } finally {
    submitting.value = false
  }
}

function infStatusLabel(s: number) {
  return s === 0 ? '待受理' : s === 1 ? '处理中' : s === 2 ? '已判定侵权' : s === 3 ? '已驳回' : '未知'
}

function infStatusClass(s: number) {
  return s === 0 ? 'pending' : s === 1 ? 'processing' : s === 2 ? 'confirmed' : 'rejected'
}

// === 图片相似度检测 ===
const isDetectDragging = ref(false)
const detecting = ref(false)
const detectFileName = ref('')
const detectResults = ref<any[]>([])
const detectDone = ref(false)

async function runDetect(file: File) {
  if (!file.type.startsWith('image/')) {
    ElMessage.warning('请上传图片文件')
    return
  }
  detectFileName.value = file.name
  detecting.value = true
  detectDone.value = false
  detectResults.value = []
  try {
    const res: any = await detectByImage(file)
    detectResults.value = res.data || []
    detectDone.value = true
    if (detectResults.value.length > 0) {
      ElMessage.warning(`检测到 ${detectResults.value.length} 个相似作品`)
    } else {
      ElMessage.success('未检测到相似作品')
    }
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.msg || '检测失败')
  } finally {
    detecting.value = false
  }
}

function handleDetectDrop(e: DragEvent) {
  isDetectDragging.value = false
  const file = e.dataTransfer?.files[0]
  if (file) runDetect(file)
}

function handleDetectSelect(e: Event) {
  const file = (e.target as HTMLInputElement).files?.[0]
  if (file) runDetect(file)
}

function simClass(sim: number) {
  if (sim >= 90) return 'sim-high'
  if (sim >= 70) return 'sim-mid'
  return 'sim-low'
}

// === 音频指纹检测 ===
const isAudioDragging = ref(false)
const audioDetecting = ref(false)
const audioDetectFileName = ref('')
const audioDetectResults = ref<any[]>([])
const audioDetectDone = ref(false)

async function runAudioDetect(file: File) {
  if (!file.type.startsWith('audio/')) {
    ElMessage.warning('请上传音频文件')
    return
  }
  audioDetectFileName.value = file.name
  audioDetecting.value = true
  audioDetectDone.value = false
  audioDetectResults.value = []
  try {
    const res: any = await detectByAudio(file)
    audioDetectResults.value = res.data || []
    audioDetectDone.value = true
    if (audioDetectResults.value.length > 0) {
      ElMessage.warning(`检测到 ${audioDetectResults.value.length} 个相似音频`)
    } else {
      ElMessage.success('未检测到相似音频')
    }
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.msg || '音频检测失败')
  } finally {
    audioDetecting.value = false
  }
}

function handleAudioDrop(e: DragEvent) {
  isAudioDragging.value = false
  const file = e.dataTransfer?.files[0]
  if (file) runAudioDetect(file)
}

function handleAudioSelect(e: Event) {
  const file = (e.target as HTMLInputElement).files?.[0]
  if (file) runAudioDetect(file)
}

function copyHash(hash: string) {
  navigator.clipboard.writeText(hash)
  ElMessage.success('哈希已复制到剪贴板')
}

onMounted(loadData)
</script>

<style scoped>
.infringement-page { max-width: 1000px; margin: 0 auto; }

/* ===== 入场动画 ===== */
.page-banner { animation: slideUp 0.5s ease-out both; }
.report-card { animation: slideUp 0.5s ease-out 0.1s both; }
.detect-card { animation: slideUp 0.5s ease-out 0.2s both; }
@keyframes slideUp { from { opacity:0; transform:translateY(16px); } to { opacity:1; transform:translateY(0); } }

/* ===== Banner ===== */
.page-banner {
  position: relative; border-radius: 18px; padding: 36px 32px; margin-bottom: 24px;
  background: linear-gradient(135deg, #1a1f36 0%, #2d3a6e 50%, #1a1f36 100%);
  overflow: hidden;
}
.banner-deco { position: absolute; inset: 0; pointer-events: none; }
.bd1 { position: absolute; width: 200px; height: 200px; border-radius: 50%; opacity: 0.07; background: #e11d48; top: -50px; right: -40px; }
.bd2 { position: absolute; width: 140px; height: 140px; border-radius: 50%; opacity: 0.06; background: #00b894; bottom: -40px; left: -30px; }
.banner-inner { position: relative; z-index: 1; }
.page-banner h1 { font-size: 24px; font-weight: 700; color: #fff; margin-bottom: 6px; }
.page-banner p { font-size: 14px; color: rgba(255,255,255,0.6); }

/* ===== Report Card ===== */
.report-card {
  background: #fff; border: 1px solid var(--border-light);
  border-radius: 14px; padding: 24px 28px; margin-bottom: 24px;
}
.report-card h3 {
  display: flex; align-items: center; gap: 8px;
  font-size: 16px; font-weight: 600; color: var(--text-primary); margin-bottom: 6px;
}
.report-desc { font-size: 13px; color: var(--text-secondary); margin-bottom: 18px; }
.form-field label { display: block; font-size: 13px; font-weight: 500; color: var(--text-secondary); margin-bottom: 8px; }
.form-field + .form-field { margin-top: 16px; }

.drop-zone {
  display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 6px;
  padding: 28px; border: 2px dashed var(--border-color); border-radius: 12px;
  background: rgba(248,250,252,0.8); cursor: pointer; transition: all 0.25s;
  color: var(--text-tertiary); font-size: 13px;
}
.drop-zone:hover { border-color: #94a3b8; background: #f1f5f9; }
.drop-zone.dragging { border-color: #00b894; background: rgba(0,184,148,0.04); }
.drop-zone.hashing { border-color: #00b894; cursor: wait; }
.drop-hint { font-size: 11px; color: #94a3b8; }
.file-name { font-weight: 600; color: var(--text-primary); }

@keyframes spinAnim { from { transform: rotate(0deg); } to { transform: rotate(360deg); } }
.spin { animation: spinAnim 1s linear infinite; }

.input-row { display: flex; gap: 10px; }
.hash-input {
  flex: 1; padding: 10px 14px; border: 1px solid var(--border-color);
  border-radius: 8px; font-size: 13px; font-family: 'SF Mono','Consolas',monospace;
  color: var(--text-primary); transition: border-color 0.2s; outline: none;
}
.hash-input:focus { border-color: #00b894; box-shadow: 0 0 0 3px rgba(0,184,148,0.1); }
.btn-submit {
  padding: 10px 20px; background: linear-gradient(135deg, #1a1f36, #2d3458);
  color: #fff; border: none; border-radius: 8px; font-size: 13px; font-weight: 600;
  cursor: pointer; white-space: nowrap; transition: all 0.2s;
}
.btn-submit:hover:not(:disabled) { transform: translateY(-1px); box-shadow: 0 4px 12px rgba(26,31,54,0.3); }
.btn-submit:disabled { opacity: 0.5; cursor: not-allowed; }

/* ===== Section ===== */
.section-head { margin-bottom: 16px; }
.section-head h2 { font-size: 18px; font-weight: 600; color: var(--text-primary); }

/* ===== Records ===== */
.records-list { display: flex; flex-direction: column; gap: 10px; }
.empty {
  text-align: center; padding: 48px 20px;
  background: #fff; border: 1px solid var(--border-light); border-radius: 14px;
}
.empty svg { margin-bottom: 12px; }
.empty h3 { font-size: 15px; font-weight: 600; margin-bottom: 4px; color: var(--text-secondary); }
.empty p { font-size: 13px; color: var(--text-tertiary); }

.record-card {
  display: flex; background: #fff; border: 1px solid var(--border-light);
  border-radius: 12px; overflow: hidden; transition: all 0.25s;
}
.record-card:hover { box-shadow: 0 6px 20px rgba(0,0,0,0.05); transform: translateX(3px); }

.card-indicator { width: 4px; flex-shrink: 0; }
.card-indicator.pending { background: linear-gradient(180deg, #94a3b8, #cbd5e1); }
.card-indicator.processing { background: linear-gradient(180deg, #0984e3, #74b9ff); }
.card-indicator.confirmed { background: linear-gradient(180deg, #e11d48, #fb7185); }
.card-indicator.rejected { background: linear-gradient(180deg, #9ca3af, #d1d5db); }

.card-main { flex: 1; padding: 16px 20px; }
.card-top-row { display: flex; justify-content: space-between; align-items: center; margin-bottom: 6px; }
.card-top-row h3 { font-size: 15px; font-weight: 600; color: var(--text-primary); }

.status-tag { font-size: 12px; font-weight: 600; padding: 3px 10px; border-radius: 12px; }
.status-tag.pending { background: rgba(148,163,184,0.12); color: #64748b; }
.status-tag.processing { background: rgba(9,132,227,0.12); color: #0984e3; }
.status-tag.confirmed { background: rgba(225,29,72,0.12); color: #e11d48; }
.status-tag.rejected { background: rgba(107,114,128,0.12); color: #6b7280; }

.card-meta { font-size: 13px; color: var(--text-secondary); margin-bottom: 4px; display: flex; align-items: center; gap: 4px; flex-wrap: wrap; }
.match-meta { color: #059669; }
.no-match { color: #64748b; }
.matched-title { max-width: 220px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; color: var(--text-primary); }
.hash-text { font-family: 'SF Mono','Consolas',monospace; font-size: 11px; word-break: break-all; }
.hash-clickable { cursor: pointer; transition: color 0.2s; }
.hash-clickable:hover { color: #6366f1; }
.btn-copy-sm {
  display: inline-flex; align-items: center; justify-content: center;
  width: 22px; height: 22px; border-radius: 4px; border: none;
  background: transparent; color: var(--text-tertiary); cursor: pointer;
  transition: all 0.2s; flex-shrink: 0;
}
.btn-copy-sm:hover { background: rgba(99,102,241,0.1); color: #6366f1; }
.match-link { color: #059669; text-decoration: none; font-weight: 500; transition: color 0.2s; }
.match-link:hover { color: #047857; text-decoration: underline; }
.sep { color: var(--border-color); }
.card-time { font-size: 12px; color: var(--text-tertiary); margin-top: 4px; }

/* ===== Detect Card ===== */
.detect-card {
  background: #fff; border: 1px solid var(--border-light);
  border-radius: 14px; padding: 24px 28px; margin-bottom: 24px; border-left: 4px solid #3b82f6;
}
.detect-card h3 {
  display: flex; align-items: center; gap: 8px;
  font-size: 16px; font-weight: 600; color: var(--text-primary); margin-bottom: 6px;
}
.detect-card h3 svg { color: #3b82f6; }
.detect-zone { border-color: #93c5fd !important; }
.detect-zone:hover { border-color: #3b82f6 !important; background: rgba(59,130,246,0.04) !important; }

.detect-results { margin-top: 20px; }
.detect-results h4 { font-size: 14px; font-weight: 600; color: var(--text-primary); margin-bottom: 12px; }
.detect-item {
  display: flex; align-items: center; gap: 14px;
  padding: 14px 16px; background: #f8fafc; border: 1px solid var(--border-light);
  border-radius: 10px; margin-bottom: 8px; transition: all 0.2s;
}
.detect-item:hover { background: #fff; box-shadow: 0 4px 12px rgba(0,0,0,0.06); }

.detect-similarity {
  width: 52px; height: 52px; border-radius: 12px;
  display: flex; align-items: center; justify-content: center;
  font-size: 15px; font-weight: 700; flex-shrink: 0;
}
.sim-high { background: rgba(239,68,68,0.1); color: #dc2626; }
.sim-mid { background: rgba(245,158,11,0.1); color: #d97706; }
.sim-low { background: rgba(34,197,94,0.1); color: #16a34a; }

.detect-info { flex: 1; min-width: 0; }
.detect-title {
  font-size: 14px; font-weight: 600; color: var(--text-primary); margin-bottom: 4px;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.detect-type { display: flex; align-items: center; gap: 8px; font-size: 12px; color: var(--text-tertiary); }
.match-type-badge { padding: 2px 8px; background: rgba(59,130,246,0.1); color: #2563eb; border-radius: 8px; font-size: 11px; font-weight: 500; }
.detect-hash { font-family: 'SF Mono','Consolas',monospace; font-size: 11px; }
.detect-link { font-size: 13px; font-weight: 500; color: #3b82f6; text-decoration: none; white-space: nowrap; transition: color 0.2s; }
.detect-link:hover { color: #1d4ed8; }

.empty-detect {
  display: flex; align-items: center; gap: 10px;
  padding: 16px 20px; background: rgba(16,185,129,0.06);
  border-radius: 10px; color: #059669; font-size: 13px; font-weight: 500;
}

.pagination-wrap { display: flex; justify-content: center; margin-top: 24px; }
</style>
