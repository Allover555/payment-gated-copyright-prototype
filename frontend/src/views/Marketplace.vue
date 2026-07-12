<template>
  <div class="marketplace" ref="pageRoot">
    <!-- Hero 搜索区 -->
    <div class="market-hero">
      <div class="hero-deco"><div class="deco-circle c1"></div><div class="deco-circle c2"></div></div>
      <div class="hero-nodes" aria-hidden="true">
        <i v-for="n in 4" :key="n" :class="`hn-${n}`"></i>
      </div>
      <div class="hero-inner">
        <h1>发现优质创意</h1>
        <p>浏览链上确权作品，获取正版授权许可</p>
        <div class="search-box">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="11" cy="11" r="8"/><path d="M21 21l-4.35-4.35"/></svg>
          <input v-model="keyword" placeholder="搜索作品名称、类型…" @input="onSearchInput" @keyup.enter="fetchWorks" />
          <button class="search-btn" @click="fetchWorks">搜索</button>
        </div>
        <div class="hero-stats">
          <span><strong>{{ displayTotal }}</strong> 件作品</span>
          <span class="sep">·</span>
          <span>链上确权保障</span>
          <span class="sep">·</span>
          <span>正版授权交易</span>
        </div>
      </div>
    </div>

    <!-- 筛选栏 -->
    <div class="filter-bar">
      <button class="filter-tag" :class="{ active: filterType === 0 }" @click="filterType = 0; fetchWorks()">
        全部
      </button>
      <button class="filter-tag" :class="{ active: filterType === 1 }" @click="filterType = 1; fetchWorks()">
        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="8.5" cy="8.5" r="1.5"/><polyline points="21 15 16 10 5 21"/></svg>
        图片
      </button>
      <button class="filter-tag" :class="{ active: filterType === 2 }" @click="filterType = 2; fetchWorks()">
        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M9 18V5l12-2v13"/><circle cx="6" cy="18" r="3"/><circle cx="18" cy="16" r="3"/></svg>
        音频
      </button>
      <button class="filter-tag" :class="{ active: filterType === 3 }" @click="filterType = 3; fetchWorks()">
        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="5 3 19 12 5 21 5 3"/></svg>
        视频
      </button>
    </div>

    <!-- 作品网格 -->
    <div class="works-grid" v-loading="loading">
      <div class="work-card" v-for="(item, idx) in filteredWorks" :key="item.id"
           :style="{ '--i': idx }"
           @click="goDetail(item.id)">
        <!-- 媒体预览区 -->
        <div class="card-preview" :class="typeClass(item.workType)">
          <!-- 图片预览 -->
          <img
            v-if="item.workType === 1 && hasMedia(item)"
            :src="mediaUrl(item)"
            class="preview-img"
            loading="lazy"
            @error="markMediaFailed(item)"
          />
          <!-- 视频预览 -->
          <video
            v-else-if="item.workType === 3 && hasMedia(item)"
            :src="mediaUrl(item)"
            class="preview-video"
            muted
            preload="metadata"
            @error="markMediaFailed(item)"
          ></video>
          <!-- 音频波形图 -->
          <div v-else-if="item.workType === 2" class="preview-audio">
            <svg viewBox="0 0 120 40" class="waveform-svg" preserveAspectRatio="none">
              <rect v-for="n in 30" :key="n" :x="(n-1)*4" :y="20 - Math.random()*16" width="2.5" :height="Math.random()*28 + 4" rx="1.2" fill="currentColor" opacity="0.7"/>
            </svg>
            <svg class="play-icon" width="28" height="28" viewBox="0 0 24 24" fill="currentColor">
              <polygon points="5,3 19,12 5,21"/>
            </svg>
          </div>
          <!-- 无文件时显示类型图标 -->
          <div v-else class="preview-placeholder">
            <svg v-if="item.workType === 1" width="32" height="32" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="8.5" cy="8.5" r="1.5"/><path d="M21 15l-5-5L5 21"/></svg>
            <svg v-else-if="item.workType === 2" width="32" height="32" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><path d="M9 18V5l12-2v13"/><circle cx="6" cy="18" r="3"/><circle cx="18" cy="16" r="3"/></svg>
            <svg v-else width="32" height="32" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><polygon points="5 3 19 12 5 21 5 3"/></svg>
            <span>{{ item.ipfsCid || item.fileUrl ? '预览加载失败' : '暂无预览' }}</span>
          </div>
        </div>

        <!-- 内容区 -->
        <div class="card-content">
          <div class="card-top">
            <span class="type-badge" :class="typeClass(item.workType)">
              {{ typeLabel(item.workType) }}
            </span>
            <span class="verified-badge">
              <svg width="12" height="12" viewBox="0 0 24 24" fill="currentColor">
                <path d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z"/>
              </svg>
              已确权
            </span>
          </div>

          <h3 class="card-title">{{ item.title }}</h3>
          <p class="card-desc">{{ item.description || '暂无描述' }}</p>

          <!-- 授权价格 -->
          <div class="card-prices">
            <div class="price-tag exclusive" v-if="item.exclusivePrice && item.exclusivePrice > 0">
              <span class="price-badge">独享</span>
              <span class="price-value">¥{{ item.exclusivePrice }}</span>
            </div>
            <div class="price-tag shared" v-if="item.sharedPrice && item.sharedPrice > 0">
              <span class="price-badge">共享</span>
              <span class="price-value">¥{{ item.sharedPrice }}</span>
            </div>
            <div class="price-tag free" v-if="(!item.exclusivePrice || item.exclusivePrice <= 0) && (!item.sharedPrice || item.sharedPrice <= 0) && (!item.licensePrice || item.licensePrice <= 0)">
              <span class="price-value">免费</span>
              <span class="price-label">开放授权</span>
            </div>
            <div class="price-tag shared" v-else-if="(!item.exclusivePrice || item.exclusivePrice <= 0) && (!item.sharedPrice || item.sharedPrice <= 0) && item.licensePrice > 0">
              <span class="price-badge">授权</span>
              <span class="price-value">¥{{ item.licensePrice }}</span>
            </div>
          </div>

          <div class="card-footer">
            <span class="card-time">{{ formatTime(item.createdAt) }}</span>
            <button v-if="isConsumer" class="btn-quick-license" @click.stop="quickLicense(item)">
              获取授权
            </button>
            <span v-else class="card-action">查看详情 →</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 空状态 -->
    <div class="empty-state" v-if="!loading && filteredWorks.length === 0">
      <svg width="64" height="64" viewBox="0 0 24 24" fill="none" stroke="#c1c9d2" stroke-width="1.2" stroke-linecap="round">
        <path d="M21 16V8a2 2 0 00-1-1.73l-7-4a2 2 0 00-2 0l-7 4A2 2 0 003 8v8a2 2 0 001 1.73l7 4a2 2 0 002 0l7-4A2 2 0 0021 16z"/>
        <path d="M3.27 6.96L12 12.01l8.73-5.05M12 22.08V12"/>
      </svg>
      <h3>暂无已确权作品</h3>
      <p v-if="isConsumer">请耐心等待创作者上传作品</p>
      <p v-else>成为第一个上传作品的创作者</p>
      <button v-if="!isConsumer" class="btn-upload" @click="$router.push('/works/upload')">上传作品</button>
    </div>

    <!-- 分页 -->
    <div class="pagination-wrap" v-if="total > 12">
      <el-pagination
        v-model:current-page="page"
        :page-size="12"
        :total="total"
        layout="prev, pager, next"
        @current-change="fetchWorks"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { gsap } from 'gsap'
import { getPublicWorks } from '../api/work'
import { applyLicense, payLicense } from '../api/license'
import { useUserStore } from '../stores/user'
import { mediaKey, mediaUrl } from '../utils/media'
import { usePageIntro } from '../composables/usePageMotion'
import '@fontsource/noto-serif-sc/700.css'

const router = useRouter()
const userStore = useUserStore()
const isConsumer = computed(() => userStore.role === 1)
const pageRoot = ref<HTMLElement | null>(null)

usePageIntro(pageRoot, [
  { selector: '.market-hero', y: 16 },
  { selector: '.filter-bar', y: 12, delay: 0.1 },
])

const works = ref<any[]>([])
const loading = ref(false)
const page = ref(1)
const total = ref(0)
const keyword = ref('')
const filterType = ref(0)
const failedMedia = ref<Record<string, boolean>>({})

// 作品总数滚动计数
const reducedMotion =
  typeof window !== 'undefined' && window.matchMedia('(prefers-reduced-motion: reduce)').matches
const animatedTotal = ref(0)
const displayTotal = computed(() => Math.round(animatedTotal.value).toLocaleString('en-US'))
watch(total, (target) => {
  if (reducedMotion) {
    animatedTotal.value = target
    return
  }
  gsap.to(animatedTotal, { value: target, duration: 1.1, ease: 'power2.out' })
})

function goDetail(id: number) {
  router.push(isConsumer.value ? `/work/${id}` : `/works/${id}`)
}

const filteredWorks = computed(() => {
  if (filterType.value === 0) return works.value
  return works.value.filter(w => w.workType === filterType.value)
})

function typeLabel(t: number) {
  return t === 1 ? '图片' : t === 2 ? '音频' : '视频'
}

function typeClass(t: number) {
  return t === 1 ? 'type-image' : t === 2 ? 'type-audio' : 'type-video'
}

function hasMedia(work: any) {
  const key = mediaKey(work)
  return Boolean(key && mediaUrl(work) && !failedMedia.value[key])
}

function markMediaFailed(work: any) {
  const key = mediaKey(work)
  if (key) failedMedia.value = { ...failedMedia.value, [key]: true }
}

function formatTime(t: string) {
  if (!t) return ''
  return t.split(' ')[0] || t
}

async function fetchWorks() {
  loading.value = true
  try {
    const kw = keyword.value.trim() || undefined
    const wt = filterType.value > 0 ? filterType.value : undefined
    const res: any = await getPublicWorks(page.value, 12, kw, wt)
    works.value = res.data.records || []
    total.value = res.data.total || 0
  } finally {
    loading.value = false
  }
}

// 搜索框 debounce：输入停止 400ms 后自动触发搜索（B06 体验增强）
let searchTimer: number | null = null
function onSearchInput() {
  if (searchTimer) window.clearTimeout(searchTimer)
  searchTimer = window.setTimeout(() => {
    page.value = 1
    fetchWorks()
  }, 400)
}

async function quickLicense(item: any) {
  if (!userStore.userId) {
    ElMessage.warning('请先登录')
    return
  }
  const priceText = item.licensePrice && item.licensePrice > 0
    ? `授权费用：¥${item.licensePrice}`
    : '免费授权'
  await ElMessageBox.confirm(
    `确认获取「${item.title}」的授权许可？\n${priceText}`,
    '获取授权',
    { confirmButtonText: '确认', cancelButtonText: '取消', type: 'info' }
  )
  try {
    const res: any = await applyLicense({ workId: item.id, licenseType: 2 })
    const license = res.data
    if (license.status === 1) {
      // 免费授权，直接生效
      ElMessage.success('授权已生效！可在「我的授权」中查看')
    } else if (license.status === 4) {
      // 需要支付，跳转支付宝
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
    if (e !== 'cancel') {
      ElMessage.error(e?.response?.data?.msg || '申请失败')
    }
  }
}

onMounted(fetchWorks)
</script>

<style scoped>
.marketplace { max-width: 1200px; margin: 0 auto; }

/* ===== Hero ===== */
.market-hero {
  position: relative; border-radius: 20px; padding: 48px 40px; margin-bottom: 28px;
  background:
    radial-gradient(52% 80% at 78% 18%, rgba(0, 184, 148, 0.16), transparent 70%),
    radial-gradient(40% 70% at 12% 90%, rgba(108, 92, 231, 0.14), transparent 72%),
    linear-gradient(135deg, #0c1526 0%, #16223c 55%, #0a111f 100%);
  border: 1px solid rgba(127, 216, 255, 0.08);
  overflow: hidden; text-align: center;
}
.hero-deco { position: absolute; inset: 0; pointer-events: none; }
.deco-circle { position: absolute; border-radius: 50%; opacity: 0.08; background: #00b894; }
.deco-circle.c1 { width: 300px; height: 300px; top: -80px; right: -60px; }
.deco-circle.c2 { width: 200px; height: 200px; bottom: -60px; left: -40px; background: #6c5ce7; }
.hero-inner { position: relative; z-index: 1; }
.market-hero h1 {
  font-family: 'Noto Serif SC', 'Source Han Serif SC', 'STZhongsong', 'SimSun', serif;
  font-size: 30px; font-weight: 700; color: #fff;
  margin-bottom: 8px; letter-spacing: 0.12em;
  text-shadow: 0 0 30px rgba(46, 232, 181, 0.22);
}
.market-hero p { font-size: 14px; color: rgba(255,255,255,0.65); margin-bottom: 24px; letter-spacing: 0.06em; }

/* 漂浮链网节点 */
.hero-nodes { position: absolute; inset: 0; pointer-events: none; }
.hero-nodes i {
  position: absolute; width: 6px; height: 6px; border-radius: 50%;
  background: #2ee8b5; box-shadow: 0 0 14px rgba(46, 232, 181, 0.8);
  animation: market-node-float 8s ease-in-out infinite;
}
.hero-nodes .hn-1 { top: 22%; left: 12%; }
.hero-nodes .hn-2 { top: 66%; left: 20%; animation-delay: -2.4s; width: 4px; height: 4px; background: #7fd8ff; box-shadow: 0 0 12px rgba(127,216,255,0.8); }
.hero-nodes .hn-3 { top: 26%; left: 84%; animation-delay: -4s; }
.hero-nodes .hn-4 { top: 70%; left: 90%; animation-delay: -1.4s; width: 5px; height: 5px; background: #f6c66b; box-shadow: 0 0 12px rgba(246,198,107,0.8); }
@keyframes market-node-float {
  0%, 100% { transform: translate(0, 0); opacity: 0.7; }
  25% { transform: translate(12px, -16px); opacity: 1; }
  50% { transform: translate(-8px, -6px); opacity: 0.5; }
  75% { transform: translate(7px, 9px); opacity: 0.85; }
}

.search-box {
  display: flex; align-items: center; gap: 10px;
  max-width: 520px; margin: 0 auto; padding: 6px 6px 6px 16px;
  background: rgba(255,255,255,0.12); backdrop-filter: blur(12px);
  border: 1px solid rgba(255,255,255,0.18); border-radius: 14px; transition: all 0.3s;
}
.search-box:focus-within {
  border-color: rgba(46, 232, 181, 0.65);
  background: rgba(255, 255, 255, 0.16);
  box-shadow: 0 0 0 3px rgba(46, 232, 181, 0.12), 0 8px 30px rgba(0, 184, 148, 0.16);
  transform: translateY(-1px);
}
.search-box svg { color: rgba(255,255,255,0.5); flex-shrink: 0; }
.search-box input {
  flex: 1; border: none; outline: none; font-size: 14px;
  color: #fff; background: transparent;
}
.search-box input::placeholder { color: rgba(255,255,255,0.4); }
.search-btn {
  padding: 8px 20px; background: linear-gradient(135deg, #00b894, #00cec9);
  color: #fff; border: none; border-radius: 10px; font-size: 13px; font-weight: 600;
  cursor: pointer; transition: all 0.25s; white-space: nowrap;
}
.search-btn:hover { box-shadow: 0 4px 14px rgba(0,184,148,0.4); }
.hero-stats {
  margin-top: 18px; font-size: 13px; color: rgba(255,255,255,0.5);
  display: flex; align-items: center; justify-content: center; gap: 6px;
}
.hero-stats strong { color: #00b894; font-weight: 700; }
.hero-stats .sep { opacity: 0.3; }

/* ===== Filter ===== */
.filter-bar { display: flex; gap: 8px; margin-bottom: 24px; }
.filter-tag {
  display: inline-flex; align-items: center; gap: 6px;
  padding: 7px 16px; border: 1px solid var(--border-color); border-radius: 20px;
  background: #fff; font-size: 13px; font-weight: 500; color: var(--text-secondary);
  cursor: pointer; transition: all 0.25s;
}
.filter-tag:hover { border-color: #00b894; color: #00b894; transform: translateY(-1px); }
.filter-tag:active { transform: scale(0.96); }
.filter-tag.active {
  background: linear-gradient(135deg, #00b894, #00cec9);
  border-color: transparent; color: #fff;
  box-shadow: 0 4px 14px rgba(0, 184, 148, 0.3);
}

/* ===== Grid ===== */
.works-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 20px; min-height: 200px; }
.work-card {
  background: #fff; border-radius: 16px; border: 1px solid var(--border-light);
  overflow: hidden; cursor: pointer; transition: all 0.35s cubic-bezier(0.4,0,0.2,1);
  animation: cardUp 0.4s ease both; animation-delay: calc(var(--i) * 0.05s);
}
@keyframes cardUp { from { opacity:0; transform:translateY(14px); } to { opacity:1; transform:translateY(0); } }
.work-card:hover { transform: translateY(-6px); box-shadow: 0 20px 40px rgba(0,0,0,0.08); border-color: transparent; }

/* 预览区 */
.card-preview {
  width: 100%; height: 160px; overflow: hidden; position: relative;
  display: flex; align-items: center; justify-content: center;
}
/* 悬停扫光 */
.card-preview::after {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(105deg, transparent 38%, rgba(255, 255, 255, 0.28) 50%, transparent 62%);
  transform: translateX(-120%);
  pointer-events: none;
  z-index: 2;
}
.work-card:hover .card-preview::after {
  transition: transform 0.7s ease;
  transform: translateX(120%);
}
.card-preview.type-image { background: linear-gradient(135deg, #eff6ff, #dbeafe); }
.card-preview.type-audio { background: linear-gradient(135deg, #ecfdf5, #d1fae5); }
.card-preview.type-video { background: linear-gradient(135deg, #fffbeb, #fef3c7); }
.preview-img { width: 100%; height: 100%; object-fit: cover; transition: transform 0.4s; }
.work-card:hover .preview-img { transform: scale(1.06); }
.preview-video { width: 100%; height: 100%; object-fit: cover; }
.preview-audio { width: 100%; height: 100%; display: flex; align-items: center; justify-content: center; position: relative; color: #059669; }
.waveform-svg { width: 80%; height: 40px; }
.play-icon { position: absolute; color: #059669; opacity: 0.5; transition: opacity 0.3s; }
.work-card:hover .play-icon { opacity: 1; }
.preview-placeholder {
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  gap: 8px; width: 100%; height: 100%; color: var(--text-tertiary);
  font-size: 12px; font-weight: 600;
}
.preview-placeholder svg { opacity: 0.42; }

/* 内容区 */
.card-content { padding: 18px 20px; }
.card-top { display: flex; align-items: center; justify-content: space-between; margin-bottom: 10px; }
.type-badge { font-size: 11px; font-weight: 600; padding: 3px 10px; border-radius: 6px; letter-spacing: 0.3px; }
.type-badge.type-image { background: rgba(59,130,246,0.1); color: #2563eb; }
.type-badge.type-audio { background: rgba(0,184,148,0.1); color: #059669; }
.type-badge.type-video { background: rgba(245,158,11,0.1); color: #d97706; }
.verified-badge { display: inline-flex; align-items: center; gap: 4px; font-size: 11px; color: #059669; font-weight: 500; }
.card-title { font-size: 15px; font-weight: 600; color: var(--text-primary); margin-bottom: 6px; line-height: 1.4; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.card-desc { font-size: 13px; color: var(--text-tertiary); line-height: 1.5; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; margin-bottom: 14px; }

/* 价格标签 */
.card-prices { display: flex; align-items: center; gap: 8px; margin-bottom: 14px; flex-wrap: wrap; }
.price-tag { display: inline-flex; align-items: center; gap: 4px; padding: 4px 10px; border-radius: 8px; font-size: 13px; }
.price-tag.exclusive { background: rgba(217,119,6,0.08); }
.price-tag.exclusive .price-badge { font-size: 10px; font-weight: 700; color: #d97706; }
.price-tag.exclusive .price-value { font-size: 16px; font-weight: 700; color: #d97706; }
.price-tag.shared { background: rgba(5,150,105,0.08); }
.price-tag.shared .price-badge { font-size: 10px; font-weight: 700; color: #059669; }
.price-tag.shared .price-value { font-size: 16px; font-weight: 700; color: #059669; }
.price-tag.free { background: rgba(5,150,105,0.06); }
.price-tag.free .price-value { font-size: 13px; font-weight: 600; color: #059669; }
.price-tag .price-label { font-size: 10px; color: var(--text-tertiary); }

/* 底栏 */
.card-footer { display: flex; align-items: center; justify-content: space-between; padding-top: 12px; border-top: 1px solid var(--border-light); }
.card-time { font-size: 12px; color: var(--text-tertiary); }
.btn-quick-license {
  padding: 6px 14px; background: linear-gradient(135deg, #00b894, #00cec9);
  color: #fff; border: none; border-radius: 8px; font-size: 12px; font-weight: 600;
  cursor: pointer; transition: all 0.25s; opacity: 0; transform: translateY(4px);
}
.work-card:hover .btn-quick-license { opacity: 1; transform: translateY(0); }
.btn-quick-license:hover { box-shadow: 0 4px 12px rgba(0,184,148,0.35); transform: translateY(-1px) !important; }
.card-action { font-size: 12px; font-weight: 500; color: #00b894; opacity: 0; transform: translateX(-4px); transition: all 0.3s; }
.work-card:hover .card-action { opacity: 1; transform: translateX(0); }

/* ===== Empty ===== */
.empty-state { text-align: center; padding: 80px 20px; }
.empty-state svg { margin-bottom: 16px; opacity: 0.5; }
.empty-state h3 { font-size: 16px; font-weight: 600; color: var(--text-secondary); margin-bottom: 6px; }
.empty-state p { font-size: 13px; color: var(--text-tertiary); margin-bottom: 20px; }
.btn-upload {
  padding: 10px 24px; background: linear-gradient(135deg, #00b894, #00cec9);
  color: #fff; border: none; border-radius: 10px; font-size: 14px; font-weight: 500;
  cursor: pointer; transition: all 0.3s;
}
.btn-upload:hover { transform: translateY(-2px); box-shadow: 0 6px 20px rgba(0,184,148,0.3); }

.pagination-wrap { display: flex; justify-content: center; margin-top: 32px; }

@media (max-width: 1024px) { .works-grid { grid-template-columns: repeat(2, 1fr); } }
@media (max-width: 640px) {
  .works-grid { grid-template-columns: 1fr; }
  .market-hero { padding: 32px 20px; }
  .search-box { max-width: 100%; }
}
</style>
