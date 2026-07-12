<template>
  <div class="detail-page" ref="pageRoot" v-loading="loading">
    <!-- 返回按钮 -->
    <button class="btn-back" @click="$router.back()">
      <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
        <path d="M19 12H5M12 19l-7-7 7-7"/>
      </svg>
      返回
    </button>

    <div class="detail-layout" v-if="work">
      <!-- 主信息卡片 -->
      <div class="main-card">
        <!-- 媒体预览 -->
        <div class="media-preview" :class="typeClass(work.workType)">
          <img
            v-if="work.workType === 1 && hasMedia(work)"
            :src="mediaUrl(work)"
            class="media-img"
            @error="markMediaFailed(work)"
          />
          <video
            v-else-if="work.workType === 3 && hasMedia(work)"
            :src="mediaUrl(work)"
            class="media-video"
            controls
            preload="metadata"
            @error="markMediaFailed(work)"
          />
          <div v-else-if="work.workType === 2 && hasMedia(work)" class="media-audio">
            <div class="audio-vis">
              <span v-for="n in 24" :key="n" class="vis-bar" :style="{ height: (8 + Math.random() * 32) + 'px', animationDelay: (n * 0.06) + 's' }"></span>
            </div>
            <audio :src="mediaUrl(work)" controls class="audio-player" @error="markMediaFailed(work)"></audio>
          </div>
          <div v-else class="media-fallback">
            <svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1" opacity="0.3">
              <rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="8.5" cy="8.5" r="1.5"/><path d="M21 15l-5-5L5 21"/>
            </svg>
            <span>{{ work.ipfsCid || work.fileUrl ? '文件预览加载失败' : '暂无文件预览' }}</span>
          </div>
        </div>
        <div class="card-body">
          <div class="title-row">
            <h1>{{ work.title }}</h1>
            <span class="status-pill" :class="statusClass(work.status)">
              {{ statusLabel(work.status) }}
            </span>
          </div>
          <p class="description">{{ work.description || '暂无描述' }}</p>

          <div class="info-grid">
            <div class="info-item">
              <span class="info-label">作品类型</span>
              <span class="info-value">
                <span class="type-dot" :class="typeClass(work.workType)"></span>
                {{ typeLabel(work.workType) }}
              </span>
            </div>
            <div class="info-item">
              <span class="info-label">文件大小</span>
              <span class="info-value">{{ formatSize(work.fileSize) }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">创建时间</span>
              <span class="info-value">{{ work.createdAt || '-' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">上链时间</span>
              <span class="info-value">{{ work.chainTime || '待确权' }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 使用者操作区 - 申请授权 -->
      <div class="license-action-card" v-if="isConsumer && !isOwner && !hasLicense && work.status === 1">
        <div class="lac-header">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/>
          </svg>
          <h3>申请授权许可</h3>
        </div>
        <p class="lac-desc">该作品已完成链上确权，您可以申请正版授权许可</p>
        <div class="lac-options">
          <div class="lac-option" :class="{ selected: selectedLicense === 'exclusive', disabled: !hasExclusivePrice }"
               @click="hasExclusivePrice && (selectedLicense = 'exclusive')">
            <div class="opt-header">
              <span class="opt-icon exclusive">
                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>
              </span>
              <div class="opt-name">独享授权</div>
            </div>
            <div class="opt-desc">独占使用权，其他人不可获取</div>
            <div class="opt-price" v-if="hasExclusivePrice">¥{{ work.exclusivePrice }}</div>
            <div class="opt-price unavailable" v-else>未提供</div>
          </div>
          <div class="lac-option" :class="{ selected: selectedLicense === 'normal' }" @click="selectedLicense = 'normal'">
            <div class="opt-header">
              <span class="opt-icon shared">
                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M17 21v-2a4 4 0 00-4-4H5a4 4 0 00-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 00-3-3.87"/></svg>
              </span>
              <div class="opt-name">共享授权</div>
            </div>
            <div class="opt-desc">非独占许可，可多人同时使用</div>
            <div class="opt-price" v-if="hasSharedPrice">¥{{ work.sharedPrice }}</div>
            <div class="opt-price" v-else-if="work.licensePrice && work.licensePrice > 0">¥{{ work.licensePrice }}</div>
            <div class="opt-price free" v-else>免费</div>
          </div>
        </div>
        <button class="btn-apply" :disabled="applyLoading" @click="handleApplyLicense">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>
          {{ currentPrice > 0 ? `¥${currentPrice} · 立即购买` : '免费获取授权' }}
        </button>
      </div>

      <div class="license-status-card" v-if="isConsumer && !isOwner && work.status !== 1">
        <p class="status-notice">该作品当前状态为「{{ statusLabel(work.status) }}」，暂不可申请授权</p>
      </div>

      <!-- 链上信息卡片 -->
      <div class="chain-card">
        <div class="chain-header">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <path d="M10 13a5 5 0 007.54.54l3-3a5 5 0 00-7.07-7.07l-1.72 1.71"/>
            <path d="M14 11a5 5 0 00-7.54-.54l-3 3a5 5 0 007.07 7.07l1.71-1.71"/>
          </svg>
          <h3>链上信息</h3>
        </div>

        <div class="chain-item">
          <span class="chain-label">文件哈希</span>
          <code class="chain-value hash">{{ work.fileHash || '-' }}</code>
        </div>
        <div class="chain-item">
          <span class="chain-label">IPFS CID</span>
          <code class="chain-value">{{ work.ipfsCid || '暂无' }}</code>
        </div>
        <div class="chain-item">
          <span class="chain-label">交易哈希</span>
          <code class="chain-value">{{ work.txHash || '暂无' }}</code>
        </div>
        <div class="chain-item">
          <span class="chain-label">区块号</span>
          <span class="chain-value mono">{{ work.blockNumber || '暂无' }}</span>
        </div>
      </div>

      <!-- 版本演进卡片：展示插件端（PS/Word/PR）一键存证产生的所有版本，
           每个版本独立上链并保留 txHash / blockNumber，与首次确权区分 -->
      <div class="version-card" v-if="versions.length > 0">
        <div class="version-header">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 00.33 1.82l.06.06a2 2 0 11-2.83 2.83l-.06-.06a1.65 1.65 0 00-1.82-.33 1.65 1.65 0 00-1 1.51V21a2 2 0 11-4 0v-.09A1.65 1.65 0 009 19.4a1.65 1.65 0 00-1.82.33l-.06.06a2 2 0 11-2.83-2.83l.06-.06a1.65 1.65 0 00.33-1.82 1.65 1.65 0 00-1.51-1H3a2 2 0 110-4h.09A1.65 1.65 0 004.6 9a1.65 1.65 0 00-.33-1.82l-.06-.06a2 2 0 112.83-2.83l.06.06a1.65 1.65 0 001.82.33H9a1.65 1.65 0 001-1.51V3a2 2 0 114 0v.09a1.65 1.65 0 001 1.51 1.65 1.65 0 001.82-.33l.06-.06a2 2 0 112.83 2.83l-.06.06a1.65 1.65 0 00-.33 1.82V9a1.65 1.65 0 001.51 1H21a2 2 0 110 4h-.09a1.65 1.65 0 00-1.51 1z"/>
          </svg>
          <h3>版本演进</h3>
          <span class="version-count">{{ versions.length }} 个版本</span>
        </div>
        <p class="version-desc">通过创作工具插件（Photoshop / Word / Premiere）累计完成的链上版本演进，每个版本独立上链，构成完整修订证据。</p>

        <div class="version-list">
          <div v-for="v in versions" :key="v.id" class="version-item">
            <div class="version-side">
              <div class="version-no">V{{ v.versionNo }}</div>
              <span class="source-badge" :class="`src-${v.source || 'web'}`">{{ sourceLabel(v.source) }}</span>
            </div>
            <div class="version-main">
              <div class="vr-row">
                <span class="vr-label">文件哈希</span>
                <code class="vr-val hash-pill">{{ v.fileHash }}</code>
              </div>
              <div class="vr-row" v-if="v.txHash">
                <span class="vr-label">交易哈希</span>
                <code class="vr-val hash-pill">{{ v.txHash }}</code>
              </div>
              <div class="vr-row" v-else>
                <span class="vr-label">交易哈希</span>
                <span class="vr-pending">⚠️ 未上链（链不可用时降级）</span>
              </div>
              <div class="vr-row">
                <span class="vr-label">区块号</span>
                <span class="vr-val mono">{{ v.blockNumber || '—' }}</span>
                <span class="vr-time">{{ v.createdAt }}</span>
              </div>
              <div class="vr-row" v-if="v.description">
                <span class="vr-label">备注</span>
                <span class="vr-val text">{{ v.description }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 签发版权凭证 (VC) - 仅已确权的作品拥有者 -->
      <div class="vc-card" v-if="work.status === 1 && isOwner">
        <div class="vc-card-header">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8z"/>
            <path d="M9 15l2 2 4-4"/>
          </svg>
          <h3>版权凭证 (VC)</h3>
        </div>
        <p class="vc-card-desc">为该作品签发一份 W3C 标准可验证凭证，可离线分享给第三方验证您的版权所有权</p>
        <button class="btn-vc" :disabled="vcLoading" @click="handleIssueVc">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8z"/>
            <path d="M9 15l2 2 4-4"/>
          </svg>
          {{ vcLoading ? '签发中...' : '签发版权凭证' }}
        </button>
        <div v-if="vcResult" class="vc-result">
          <div class="vc-result-header">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#059669" stroke-width="2" stroke-linecap="round"><path d="M22 11.08V12a10 10 0 11-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>
            <span>凭证已签发</span>
            <button class="btn-copy-vc" @click="copyVc">复制 JSON</button>
          </div>
          <pre class="vc-json">{{ JSON.stringify(vcResult, null, 2) }}</pre>
        </div>
      </div>

      <!-- 受保护材料下载 -->
      <div class="cert-card" v-if="work.status === 1 && canDownloadArtifacts">
        <div class="cert-header">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8z"/>
            <polyline points="14 2 14 8 20 8"/>
            <path d="M9 15l2 2 4-4"/>
          </svg>
          <h3>受保护材料</h3>
        </div>
        <p class="cert-desc">仅作品所有者、已生效授权使用者或完成转让接收方可下载源文件、存证证书和证据包。</p>
        <div class="cert-btn-group">
          <button class="btn-cert btn-source" :disabled="sourceLoading" @click="handleDownloadSource">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M21 15v4a2 2 0 01-2 2H5a2 2 0 01-2-2v-4M7 10l5 5 5-5M12 15V3"/>
            </svg>
            {{ sourceLoading ? '下载中...' : '下载源文件' }}
          </button>
          <button class="btn-cert" :disabled="certLoading" @click="handleDownloadCert">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M21 15v4a2 2 0 01-2 2H5a2 2 0 01-2-2v-4M7 10l5 5 5-5M12 15V3"/>
            </svg>
            {{ certLoading ? '生成中...' : '下载存证证书' }}
          </button>
          <button class="btn-cert btn-package" :disabled="packageLoading" @click="handleDownloadPackage">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M21 8v13H3V8M1 3h22v5H1zM10 12h4"/>
            </svg>
            {{ packageLoading ? '打包中...' : '下载证据包' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getWorkDetail, downloadSourceFile, downloadCertificate, downloadEvidencePackage, getVersionHistory } from '../../api/work'
import { applyLicense, payLicense, getReceivedLicenses } from '../../api/license'
import { issueCredential } from '../../api/did'
import { useUserStore } from '../../stores/user'
import { mediaKey, mediaUrl } from '../../utils/media'
import { useScopedListMotion } from '../../composables/usePageMotion'

const route = useRoute()
const userStore = useUserStore()
const pageRoot = ref<HTMLElement | null>(null)
const animateSections = useScopedListMotion(pageRoot)
const work = ref<any>(null)
const loading = ref(false)
const selectedLicense = ref('normal')
const failedMedia = ref<Record<string, boolean>>({})

const isConsumer = computed(() => userStore.role === 1)
const isOwner = computed(() => work.value && work.value.userId === userStore.userId)
const hasLicense = ref(false)
const canDownloadArtifacts = computed(() =>
  Boolean(work.value?.canDownloadArtifacts || work.value?.canDownloadSource || isOwner.value || hasLicense.value)
)

// 版本演进列表（来自 /api/version/history/{workId}）
const versions = ref<any[]>([])

// 来源标签中文化：web=网页 / ps=Photoshop / word=Word / pr=Premiere
function sourceLabel(s: string) {
  switch (s) {
    case 'ps': return 'Photoshop'
    case 'word': return 'Word'
    case 'pr': return 'Premiere'
    default: return 'Web'
  }
}

async function loadVersions(workId: number) {
  try {
    const res: any = await getVersionHistory(workId)
    versions.value = res.data || []
  } catch {
    versions.value = []
  }
}

function formatSize(bytes: number) {
  if (!bytes) return '0 B'
  const units = ['B', 'KB', 'MB', 'GB']
  let i = 0; let size = bytes
  while (size >= 1024 && i < units.length - 1) { size /= 1024; i++ }
  return `${size.toFixed(2)} ${units[i]}`
}

function typeLabel(t: number) { return t === 1 ? '图片' : t === 2 ? '音频' : '视频' }
function typeClass(t: number) { return t === 1 ? 'type-image' : t === 2 ? 'type-audio' : 'type-video' }
function statusLabel(s: number) { return s === 0 ? '待确权' : s === 1 ? '已确权' : '已下架' }
function statusClass(s: number) { return s === 0 ? 'pending' : s === 1 ? 'confirmed' : 'removed' }

function hasMedia(item: any) {
  const key = mediaKey(item)
  return Boolean(key && mediaUrl(item) && !failedMedia.value[key])
}

function markMediaFailed(item: any) {
  const key = mediaKey(item)
  if (key) failedMedia.value = { ...failedMedia.value, [key]: true }
}

const hasExclusivePrice = computed(() => work.value?.exclusivePrice && work.value.exclusivePrice > 0)
const hasSharedPrice = computed(() => work.value?.sharedPrice && work.value.sharedPrice > 0)

const currentPrice = computed(() => {
  if (!work.value) return 0
  if (selectedLicense.value === 'exclusive' && hasExclusivePrice.value) return work.value.exclusivePrice
  if (hasSharedPrice.value) return work.value.sharedPrice
  return work.value.licensePrice || 0
})

const applyLoading = ref(false)

async function handleApplyLicense() {
  if (!work.value) return
  applyLoading.value = true
  try {
    const licenseType = selectedLicense.value === 'exclusive' ? 1 : 2
    const res: any = await applyLicense({ workId: work.value.id, licenseType })
    const license = res.data
    if (license.status === 1) {
      ElMessage.success('授权已生效！')
      hasLicense.value = true
    } else if (license.status === 4) {
      ElMessage.info('正在跳转支付宝...')
      const payRes: any = await payLicense(license.id)
      const formHtml = payRes.data
      const div = document.createElement('div')
      div.innerHTML = formHtml
      document.body.appendChild(div)
      const form = div.querySelector('form')
      if (form) form.submit()
      else ElMessage.error('支付表单解析失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.msg || '申请失败，请稍后重试')
  } finally {
    applyLoading.value = false
  }
}

const vcLoading = ref(false)
const vcResult = ref<any>(null)

async function handleIssueVc() {
  if (!work.value) return
  vcLoading.value = true
  try {
    const res: any = await issueCredential(work.value.id)
    vcResult.value = res.data
    ElMessage.success('版权凭证签发成功')
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || e?.message || '凭证签发失败')
  } finally {
    vcLoading.value = false
  }
}

function copyVc() {
  if (!vcResult.value) return
  navigator.clipboard.writeText(JSON.stringify(vcResult.value, null, 2))
  ElMessage.success('凭证 JSON 已复制到剪贴板')
}

const certLoading = ref(false)
const packageLoading = ref(false)
const sourceLoading = ref(false)

async function handleDownloadSource() {
  if (!work.value) return
  sourceLoading.value = true
  try {
    const res: any = await downloadSourceFile(work.value.id)
    const blob = new Blob([res], { type: 'application/octet-stream' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `work-source-${work.value.id}`
    a.click()
    URL.revokeObjectURL(url)
    ElMessage.success('源文件下载成功')
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.msg || '源文件下载失败')
  } finally {
    sourceLoading.value = false
  }
}

async function handleDownloadPackage() {
  if (!work.value) return
  packageLoading.value = true
  try {
    const res: any = await downloadEvidencePackage(work.value.id)
    const blob = new Blob([res], { type: 'application/zip' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `evidence-package-${work.value.id}.zip`
    a.click()
    URL.revokeObjectURL(url)
    ElMessage.success('证据包下载成功')
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.msg || '证据包生成失败')
  } finally {
    packageLoading.value = false
  }
}

async function handleDownloadCert() {
  if (!work.value) return
  certLoading.value = true
  try {
    const res: any = await downloadCertificate(work.value.id)
    const blob = new Blob([res], { type: 'application/pdf' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `copyright-cert-${work.value.id}.pdf`
    a.click()
    URL.revokeObjectURL(url)
    ElMessage.success('证书下载成功')
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.msg || '证书生成失败')
  } finally {
    certLoading.value = false
  }
}

onMounted(async () => {
  loading.value = true
  try {
    const res: any = await getWorkDetail(Number(route.params.id))
    work.value = res.data
    // 详情各区块错峰入场
    animateSections('.detail-layout > *')
    // 拉取版本演进（仅在作品存在时调）
    if (work.value && work.value.id) {
      await loadVersions(work.value.id)
    }
    // 使用者查询是否已获得该作品授权
    if (isConsumer.value && userStore.userId) {
      try {
        const licRes: any = await getReceivedLicenses(1, 100)
        const list = licRes.data?.records || licRes.data || []
        hasLicense.value = list.some((l: any) => l.workId === work.value.id && l.status === 1)
      } catch { /* ignore */ }
    }
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.detail-page {
  max-width: 900px;
  margin: 0 auto;
}

.btn-back {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 14px;
  background: #fff;
  border: 1px solid var(--border-color);
  border-radius: 8px;
  font-size: 13px;
  font-weight: 500;
  color: var(--text-secondary);
  cursor: pointer;
  transition: all 0.2s;
  margin-bottom: 20px;
}

.btn-back:hover {
  border-color: var(--text-tertiary);
  color: var(--text-primary);
}

.detail-layout {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

/* ============ Main Card ============ */
.main-card {
  background: #fff;
  border: 1px solid var(--border-light);
  border-radius: 18px;
  overflow: hidden;
}

/* -- 媒体预览 -- */
.media-preview {
  width: 100%;
  height: 280px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  position: relative;
}

.media-preview.type-image { background: linear-gradient(135deg, #eef2ff, #dbeafe); }
.media-preview.type-audio { background: linear-gradient(135deg, #ecfdf5, #ccfbf1); }
.media-preview.type-video { background: linear-gradient(135deg, #fefce8, #fef3c7); }

.media-img {
  width: 100%;
  height: 100%;
  object-fit: contain;
  background: rgba(0, 0, 0, 0.02);
}

.media-video {
  width: 100%;
  height: 100%;
  object-fit: contain;
  background: #000;
}

.media-audio {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 20px;
  width: 100%;
  height: 100%;
  padding: 20px;
}

.audio-vis {
  display: flex;
  align-items: flex-end;
  gap: 4px;
  height: 50px;
}

.vis-bar {
  width: 5px;
  border-radius: 3px;
  background: linear-gradient(to top, #059669, #34d399);
  animation: visPulse 1.4s ease-in-out infinite alternate;
}

@keyframes visPulse {
  0% { transform: scaleY(0.3); opacity: 0.4; }
  100% { transform: scaleY(1); opacity: 1; }
}

.audio-player {
  width: 80%;
  max-width: 400px;
  height: 40px;
  border-radius: 20px;
}

.media-fallback {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  color: var(--text-tertiary);
  font-size: 13px;
}

.card-body {
  padding: 28px;
}

.title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 10px;
}

.title-row h1 {
  font-size: 22px;
  font-weight: 700;
  color: var(--text-primary);
  letter-spacing: -0.3px;
}

.status-pill {
  font-size: 12px;
  font-weight: 600;
  padding: 5px 14px;
  border-radius: 20px;
  flex-shrink: 0;
}

.status-pill.pending { background: rgba(148, 163, 184, 0.12); color: #64748b; }
.status-pill.confirmed { background: rgba(0, 184, 148, 0.12); color: #059669; }
.status-pill.removed { background: rgba(225, 29, 72, 0.12); color: #e11d48; }

.description {
  font-size: 14px;
  color: var(--text-secondary);
  line-height: 1.6;
  margin-bottom: 24px;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
}

.info-item {
  padding: 14px 16px;
  background: var(--bg-hover);
  border-radius: 10px;
}

.info-label {
  display: block;
  font-size: 12px;
  color: var(--text-tertiary);
  margin-bottom: 4px;
}

.info-value {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  font-weight: 500;
  color: var(--text-primary);
}

.type-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}

.type-dot.type-image { background: #3b82f6; }
.type-dot.type-audio { background: #00b894; }
.type-dot.type-video { background: #f59e0b; }

/* ============ Chain Card ============ */
.chain-card {
  background: #fff;
  border: 1px solid var(--border-light);
  border-radius: 16px;
  padding: 24px;
}

.chain-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 20px;
  color: var(--text-primary);
}

.chain-header svg { color: var(--accent-color); }

.chain-header h3 {
  font-size: 16px;
  font-weight: 600;
}

.chain-item {
  display: flex;
  align-items: baseline;
  gap: 16px;
  padding: 12px 0;
  border-bottom: 1px solid var(--border-light);
}

.chain-item:last-child { border-bottom: none; }

.chain-label {
  font-size: 13px;
  color: var(--text-tertiary);
  min-width: 80px;
  flex-shrink: 0;
}

.chain-value {
  font-size: 13px;
  color: var(--text-primary);
  font-family: 'SF Mono', 'Consolas', monospace;
  word-break: break-all;
  line-height: 1.5;
}

.chain-value.hash {
  font-size: 12px;
  background: var(--bg-hover);
  padding: 4px 8px;
  border-radius: 4px;
}

.chain-value.mono {
  font-variant-numeric: tabular-nums;
}

/* ============ License Action ============ */
.license-action-card {
  background: #fff;
  border: 1px solid var(--border-light);
  border-radius: 16px;
  padding: 24px;
  border-left: 4px solid var(--accent-color);
}

.lac-header {
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--text-primary);
  margin-bottom: 8px;
}

.lac-header svg { color: var(--accent-color); }

.lac-header h3 {
  font-size: 16px;
  font-weight: 600;
}

.lac-desc {
  font-size: 13px;
  color: var(--text-secondary);
  margin-bottom: 16px;
}

.lac-options {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
  margin-bottom: 20px;
}

.lac-option {
  padding: 18px 16px;
  border: 1.5px solid var(--border-color);
  border-radius: 14px;
  cursor: pointer;
  transition: all 0.25s;
  position: relative;
}

.lac-option:hover:not(.disabled) {
  border-color: var(--text-tertiary);
}

.lac-option.selected {
  border-color: var(--accent-color);
  background: rgba(0, 184, 148, 0.04);
  box-shadow: 0 0 0 3px rgba(0, 184, 148, 0.1);
}

.lac-option.disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.opt-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.opt-icon {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.opt-icon.exclusive {
  background: linear-gradient(135deg, #fef3c7, #fde68a);
  color: #d97706;
}

.opt-icon.shared {
  background: linear-gradient(135deg, #d1fae5, #a7f3d0);
  color: #059669;
}

.opt-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
}

.opt-desc {
  font-size: 12px;
  color: var(--text-tertiary);
  margin-bottom: 10px;
}

.opt-price {
  font-size: 20px;
  font-weight: 800;
  color: #dc2626;
  letter-spacing: -0.5px;
}

.opt-price.free {
  color: #059669;
  font-size: 16px;
}

.opt-price.unavailable {
  color: var(--text-tertiary);
  font-size: 13px;
  font-weight: 500;
}

.btn-apply {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 11px 24px;
  background: linear-gradient(135deg, #00b894, #00cec9);
  color: #fff;
  border: none;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
  box-shadow: 0 4px 15px rgba(0, 184, 148, 0.35);
}

.btn-apply:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 25px rgba(0, 184, 148, 0.45);
}

.license-status-card {
  background: #fff;
  border: 1px solid var(--border-light);
  border-radius: 12px;
  padding: 20px 24px;
}

.status-notice {
  font-size: 13px;
  color: var(--text-secondary);
}

/* ============ 证书卡片 ============ */
.cert-card {
  background: #fff;
  border: 1px solid var(--border-light);
  border-radius: 14px;
  padding: 22px 24px;
}

.cert-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  color: var(--text-primary);
}

.cert-header h3 {
  font-size: 16px;
  font-weight: 600;
}

.cert-desc {
  font-size: 13px;
  color: var(--text-secondary);
  margin-bottom: 16px;
  line-height: 1.5;
}

.btn-cert {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 10px 22px;
  background: linear-gradient(135deg, #1a1f36, #2d3458);
  color: #fff;
  border: none;
  border-radius: 10px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
}

.btn-cert:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(26, 31, 54, 0.3);
}

.cert-btn-group {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.btn-source {
  background: linear-gradient(135deg, #00b894, #00cec9);
}

.btn-source:hover:not(:disabled) {
  box-shadow: 0 6px 20px rgba(0, 184, 148, 0.35);
}

.btn-package {
  background: linear-gradient(135deg, #3b82f6, #2563eb);
}

.btn-package:hover:not(:disabled) {
  box-shadow: 0 6px 20px rgba(59, 130, 246, 0.35);
}

.btn-cert:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.cert-card.licensed {
  border-left: 4px solid var(--accent-color);
}

.btn-cert.licensed {
  background: linear-gradient(135deg, #00b894, #00cec9);
}

/* ============ 版本演进卡片 ============ */
.version-card {
  background: #fff;
  border: 1px solid var(--border-light);
  border-radius: 16px;
  padding: 24px;
}

.version-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
  color: var(--text-primary);
}

.version-header svg { color: #3b82f6; }

.version-header h3 {
  font-size: 16px;
  font-weight: 600;
}

.version-count {
  margin-left: auto;
  font-size: 12px;
  font-weight: 600;
  color: #3b82f6;
  background: rgba(59, 130, 246, 0.1);
  padding: 4px 10px;
  border-radius: 12px;
}

.version-desc {
  font-size: 13px;
  color: var(--text-secondary);
  line-height: 1.55;
  margin-bottom: 20px;
}

.version-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.version-item {
  display: flex;
  gap: 16px;
  padding: 16px;
  background: linear-gradient(135deg, rgba(59, 130, 246, 0.03), rgba(59, 130, 246, 0.06));
  border: 1px solid rgba(59, 130, 246, 0.12);
  border-radius: 12px;
  transition: all 0.2s;
}

.version-item:hover {
  border-color: rgba(59, 130, 246, 0.3);
  transform: translateY(-1px);
}

.version-side {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  min-width: 70px;
  flex-shrink: 0;
}

.version-no {
  font-size: 18px;
  font-weight: 800;
  color: #1e40af;
  letter-spacing: -0.5px;
}

.source-badge {
  font-size: 11px;
  font-weight: 600;
  padding: 3px 10px;
  border-radius: 10px;
  white-space: nowrap;
}

.source-badge.src-web { background: rgba(100, 116, 139, 0.15); color: #475569; }
.source-badge.src-ps { background: rgba(56, 189, 248, 0.15); color: #0284c7; }
.source-badge.src-word { background: rgba(37, 99, 235, 0.15); color: #2563eb; }
.source-badge.src-pr { background: rgba(139, 92, 246, 0.15); color: #7c3aed; }

.version-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.vr-row {
  display: flex;
  align-items: baseline;
  gap: 10px;
  flex-wrap: wrap;
}

.vr-label {
  font-size: 12px;
  color: var(--text-tertiary);
  min-width: 56px;
  flex-shrink: 0;
}

.vr-val {
  font-size: 12px;
  color: var(--text-primary);
  word-break: break-all;
  flex: 1;
  min-width: 0;
}

.vr-val.text { font-family: inherit; }
.vr-val.mono { font-family: 'SF Mono', 'Consolas', monospace; font-variant-numeric: tabular-nums; }

.vr-val.hash-pill {
  font-family: 'SF Mono', 'Consolas', monospace;
  background: rgba(255, 255, 255, 0.7);
  padding: 3px 8px;
  border-radius: 6px;
  font-size: 11.5px;
  line-height: 1.5;
}

.vr-pending {
  font-size: 12px;
  color: #d97706;
  background: rgba(245, 158, 11, 0.12);
  padding: 3px 10px;
  border-radius: 8px;
}

.vr-time {
  margin-left: auto;
  font-size: 11px;
  color: var(--text-tertiary);
  flex-shrink: 0;
}

/* ============ VC 凭证卡片 ============ */
.vc-card {
  background: #fff;
  border: 1px solid var(--border-light);
  border-radius: 16px;
  padding: 22px 26px;
  margin-bottom: 16px;
  transition: box-shadow 0.3s, transform 0.3s;
}
.vc-card:hover { box-shadow: 0 6px 20px rgba(99,102,241,0.08); transform: translateY(-1px); }

.vc-card-header {
  display: flex; align-items: center; gap: 8px; margin-bottom: 8px;
}
.vc-card-header svg { color: #6366f1; }
.vc-card-header h3 { font-size: 15px; font-weight: 600; color: var(--text-primary); margin: 0; }

.vc-card-desc {
  font-size: 13px; color: var(--text-secondary); margin-bottom: 16px; line-height: 1.5;
}

.btn-vc {
  display: inline-flex; align-items: center; gap: 6px;
  padding: 10px 20px; border-radius: 10px; border: none;
  background: linear-gradient(135deg, #6366f1, #8b5cf6); color: #fff;
  font-size: 13px; font-weight: 600; cursor: pointer;
  transition: all 0.3s;
}
.btn-vc:hover:not(:disabled) { transform: translateY(-1px); box-shadow: 0 4px 16px rgba(99,102,241,0.35); }
.btn-vc:disabled { opacity: 0.6; cursor: not-allowed; }

.vc-result {
  margin-top: 16px; padding: 14px 18px; border-radius: 12px;
  background: rgba(0,184,148,0.04); border: 1px solid rgba(0,184,148,0.12);
}
.vc-result-header {
  display: flex; align-items: center; gap: 8px;
  font-size: 13px; font-weight: 500; color: #059669; margin-bottom: 10px;
}
.btn-copy-vc {
  margin-left: auto; padding: 4px 12px; border-radius: 6px;
  border: 1px solid rgba(0,184,148,0.3); background: transparent;
  font-size: 12px; color: #059669; cursor: pointer;
  transition: all 0.2s;
}
.btn-copy-vc:hover { background: rgba(0,184,148,0.08); }

.vc-json {
  font-size: 11px; line-height: 1.6; font-family: 'SF Mono','Consolas',monospace;
  background: #f1f3f5; padding: 12px; border-radius: 8px;
  max-height: 200px; overflow: auto; word-break: break-all; margin: 0;
}

/* ============ 响应式 ============ */
@media (max-width: 640px) {
  .info-grid { grid-template-columns: 1fr; }
  .chain-item { flex-direction: column; gap: 4px; }
  .lac-options { grid-template-columns: 1fr; }
  .version-item { flex-direction: column; }
  .version-side { flex-direction: row; min-width: 0; }
  .vr-time { margin-left: 0; }
}
</style>
