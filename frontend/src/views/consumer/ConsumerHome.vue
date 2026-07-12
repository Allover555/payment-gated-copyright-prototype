<template>
  <div class="explore-page" ref="pageRoot">
    <!-- Hero 区域 -->
    <section class="hero">
      <div class="hero-bg"></div>
      <div class="hero-nodes" aria-hidden="true">
        <i v-for="n in 5" :key="n" :class="`hn-${n}`"></i>
      </div>
      <div class="hero-body">
        <div class="hero-badge">
          <span class="badge-dot"></span>
          链上版权 · 正版授权
        </div>
        <h1>发现优质数字创作<br/><span class="hero-gradient">获取正版授权许可</span></h1>
        <p class="hero-desc">浏览来自全球创作者的图片、音频、视频作品，一键申请授权，链上存证保障权益</p>
        <div class="hero-actions">
          <router-link to="/marketplace" class="btn-primary">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <circle cx="11" cy="11" r="8"/><path d="M21 21l-4.35-4.35"/>
            </svg>
            浏览作品广场
          </router-link>
          <router-link to="/my-licenses" class="btn-ghost">
            我的授权 →
          </router-link>
        </div>
      </div>
    </section>

    <!-- 特性标签 -->
    <section class="features-row">
      <div class="feature-chip" v-for="f in features" :key="f.label">
        <span class="feature-icon" v-html="f.icon"></span>
        <div>
          <div class="feature-title">{{ f.label }}</div>
          <div class="feature-sub">{{ f.sub }}</div>
        </div>
      </div>
    </section>

    <!-- 热门作品推荐 -->
    <section class="section">
      <div class="section-head">
        <h2>热门作品</h2>
        <router-link to="/marketplace" class="see-all">查看全部 →</router-link>
      </div>
      <div class="works-grid" v-loading="loading">
        <router-link
          v-for="(w, idx) in works"
          :key="w.id"
          :to="`/work/${w.id}`"
          class="work-card"
          :style="{ '--delay': idx * 0.08 + 's' }"
        >
          <!-- 媒体预览封面 -->
          <div class="card-cover" :class="typeClass(w.workType)">
            <img
              v-if="w.workType === 1 && hasMedia(w)"
              :src="mediaUrl(w)"
              class="cover-img"
              loading="lazy"
              @error="markMediaFailed(w)"
            />
            <video
              v-else-if="w.workType === 3 && hasMedia(w)"
              :src="mediaUrl(w)"
              class="cover-video"
              muted
              preload="metadata"
              @error="markMediaFailed(w)"
            />
            <div v-else-if="w.workType === 2" class="cover-audio">
              <div class="audio-bars">
                <span
                  v-for="(height, n) in audioBars"
                  :key="n"
                  class="bar"
                  :style="{ height: `${height}px`, animationDelay: `${n * 0.05}s` }"
                ></span>
              </div>
              <div class="audio-play-btn">
                <svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor"><polygon points="6,3 20,12 6,21"/></svg>
              </div>
            </div>
            <div v-else class="cover-fallback">
              <svg v-if="w.workType === 1" width="36" height="36" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.2">
                <rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="8.5" cy="8.5" r="1.5"/><path d="M21 15l-5-5L5 21"/>
              </svg>
              <svg v-else-if="w.workType === 3" width="36" height="36" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.2">
                <polygon points="5 3 19 12 5 21 5 3"/>
              </svg>
              <svg v-else width="36" height="36" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.2">
                <path d="M9 18V5l12-2v13"/><circle cx="6" cy="18" r="3"/><circle cx="18" cy="16" r="3"/>
              </svg>
              <span>{{ w.ipfsCid || w.fileUrl ? '预览加载失败' : '暂无预览' }}</span>
            </div>
            <!-- 类型角标 -->
            <span class="type-tag" :class="typeClass(w.workType)">{{ typeLabel(w.workType) }}</span>
            <!-- 已确权标识 -->
            <span class="verified-tag" v-if="w.status === 1">
              <svg width="10" height="10" viewBox="0 0 24 24" fill="currentColor"><path d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z"/></svg>
              已确权
            </span>
          </div>

          <!-- 卡片信息 -->
          <div class="card-info">
            <h3 class="card-title">{{ w.title }}</h3>
            <p class="card-desc">{{ w.description || '暂无描述' }}</p>
            <div class="card-meta">
              <div class="card-price" v-if="w.licensePrice && w.licensePrice > 0">
                <span class="price-amount">¥{{ w.licensePrice }}</span>
                <span class="price-label">授权</span>
              </div>
              <div class="card-price free" v-else>
                <span class="price-amount">免费</span>
                <span class="price-label">开放</span>
              </div>
              <span class="card-arrow">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M5 12h14m-7-7l7 7-7 7"/></svg>
              </span>
            </div>
          </div>
        </router-link>

        <div v-if="!loading && works.length === 0" class="empty-state">
          <p>暂无公开作品</p>
        </div>
      </div>
    </section>

    <!-- 使用流程 -->
    <section class="section flow-section">
      <h2>如何获取授权</h2>
      <div class="flow-grid">
        <div class="flow-step" v-for="(s, i) in steps" :key="i">
          <div class="step-num">{{ String(i + 1).padStart(2, '0') }}</div>
          <h3>{{ s.title }}</h3>
          <p>{{ s.desc }}</p>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getPublicWorks } from '../../api/work'
import { mediaKey, mediaUrl } from '../../utils/media'
import { usePageIntro, useScopedListMotion } from '../../composables/usePageMotion'
import '@fontsource/noto-serif-sc/700.css'

const pageRoot = ref<HTMLElement | null>(null)
const works = ref<any[]>([])
const loading = ref(false)
const failedMedia = ref<Record<string, boolean>>({})
const audioBars = [18, 30, 22, 36, 16, 28, 34, 20, 38, 24, 32, 18, 35, 22, 29, 17]
const animateWorks = useScopedListMotion(pageRoot)

usePageIntro(pageRoot, [
  { selector: '.hero-badge, .hero h1, .hero-desc, .hero-actions', y: 18, stagger: 0.06 },
  { selector: '.feature-chip', y: 16, stagger: 0.05, delay: 0.12 },
  { selector: '.section-head, .flow-section h2', y: 12, stagger: 0.04, delay: 0.16 },
  { selector: '.flow-step', y: 16, stagger: 0.05, delay: 0.18 },
])

const features = [
  { label: '链上确权', sub: 'FISCO-BCOS 联盟链', icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M10 13a5 5 0 007.54.54l3-3a5 5 0 00-7.07-7.07l-1.72 1.71"/><path d="M14 11a5 5 0 00-7.54-.54l-3 3a5 5 0 007.07 7.07l1.71-1.71"/></svg>' },
  { label: '正版授权', sub: '智能合约保障', icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>' },
  { label: '安全支付', sub: '支付宝沙盒', icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><rect x="1" y="4" width="22" height="16" rx="2"/><path d="M1 10h22"/></svg>' },
  { label: 'IPFS 存储', sub: '分布式不可篡改', icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M21 16V8a2 2 0 00-1-1.73l-7-4a2 2 0 00-2 0l-7 4A2 2 0 002 8v8a2 2 0 001 1.73l7 4a2 2 0 002 0l7-4A2 2 0 0022 16z"/></svg>' },
]

const steps = [
  { title: '浏览作品', desc: '在作品广场发现你需要的图片、音频、视频创作' },
  { title: '申请授权', desc: '选择授权类型和期限，提交授权申请' },
  { title: '完成支付', desc: '通过支付宝沙盒安全支付授权费用' },
  { title: '链上记录', desc: '授权信息上链存证，获得不可篡改的授权凭证' },
]

function typeLabel(t: number) { return t === 1 ? '图片' : t === 2 ? '音频' : '视频' }
function typeClass(t: number) { return t === 1 ? 'type-image' : t === 2 ? 'type-audio' : 'type-video' }

function hasMedia(work: any) {
  const key = mediaKey(work)
  return Boolean(key && mediaUrl(work) && !failedMedia.value[key])
}

function markMediaFailed(work: any) {
  const key = mediaKey(work)
  if (key) failedMedia.value = { ...failedMedia.value, [key]: true }
}

onMounted(async () => {
  loading.value = true
  try {
    const res: any = await getPublicWorks(1, 6)
    works.value = res.data?.records || res.data || []
    await animateWorks('.work-card')
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
/* ============ Hero ============ */
.hero {
  position: relative;
  border-radius: 20px;
  padding: 56px 48px;
  margin-bottom: 28px;
  overflow: hidden;
  background:
    radial-gradient(52% 80% at 80% 16%, rgba(0, 184, 148, 0.16), transparent 70%),
    radial-gradient(40% 70% at 10% 92%, rgba(108, 92, 231, 0.14), transparent 72%),
    linear-gradient(135deg, #0c1526 0%, #16223c 55%, #0a111f 100%);
  border: 1px solid rgba(127, 216, 255, 0.08);
}

.hero-bg {
  position: absolute;
  inset: 0;
  overflow: hidden;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.045) 1px, transparent 1px);
  background-size: 32px 32px;
}

/* 漂浮链网节点（呼应门户首页） */
.hero-nodes {
  position: absolute;
  inset: 0;
  pointer-events: none;
}
.hero-nodes i {
  position: absolute;
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #2ee8b5;
  box-shadow: 0 0 14px rgba(46, 232, 181, 0.8);
  animation: hero-node-float 8s ease-in-out infinite;
}
.hero-nodes .hn-1 { top: 18%; left: 56%; animation-delay: 0s; }
.hero-nodes .hn-2 { top: 64%; left: 66%; animation-delay: -2s; width: 5px; height: 5px; }
.hero-nodes .hn-3 { top: 30%; left: 80%; animation-delay: -4s; }
.hero-nodes .hn-4 { top: 74%; left: 88%; animation-delay: -1.2s; width: 4px; height: 4px; background: #7fd8ff; box-shadow: 0 0 12px rgba(127, 216, 255, 0.8); }
.hero-nodes .hn-5 { top: 12%; left: 92%; animation-delay: -3s; width: 5px; height: 5px; background: #f6c66b; box-shadow: 0 0 12px rgba(246, 198, 107, 0.8); }

@keyframes hero-node-float {
  0%, 100% { transform: translate(0, 0); opacity: 0.7; }
  25% { transform: translate(14px, -18px); opacity: 1; }
  50% { transform: translate(-8px, -8px); opacity: 0.5; }
  75% { transform: translate(8px, 10px); opacity: 0.85; }
}

.hero-body {
  position: relative;
  z-index: 1;
  max-width: 600px;
}

.hero-badge {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 14px;
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 20px;
  font-size: 12px;
  font-weight: 500;
  color: rgba(255, 255, 255, 0.8);
  margin-bottom: 20px;
}

.badge-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #00b894;
  box-shadow: 0 0 8px rgba(0, 184, 148, 0.6);
}

.hero h1 {
  font-family: 'Noto Serif SC', 'Source Han Serif SC', 'STZhongsong', 'SimSun', serif;
  font-size: 34px;
  font-weight: 700;
  color: #fff;
  line-height: 1.42;
  letter-spacing: 0.08em;
  margin-bottom: 14px;
  text-shadow: 0 0 30px rgba(46, 232, 181, 0.2);
}

.hero-gradient {
  background: linear-gradient(120deg, #2ee8b5, #7fd8ff);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.hero-desc {
  font-size: 15px;
  color: rgba(255, 255, 255, 0.6);
  line-height: 1.7;
  margin-bottom: 28px;
}

.hero-actions {
  display: flex;
  gap: 12px;
}

.btn-primary {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 13px 28px;
  background: linear-gradient(120deg, #00b894, #2ee8b5 70%, #7fd8ff);
  color: #04231b;
  border: none;
  border-radius: 999px;
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 1px;
  cursor: pointer;
  transition: all 0.3s;
  box-shadow: 0 0 24px rgba(46, 232, 181, 0.35);
}

.btn-primary:hover {
  transform: translateY(-2px) scale(1.02);
  box-shadow: 0 0 40px rgba(46, 232, 181, 0.55);
}

.btn-ghost {
  padding: 13px 28px;
  background: rgba(127, 216, 255, 0.06);
  color: #bfe9ff;
  border: 1px solid rgba(127, 216, 255, 0.35);
  border-radius: 999px;
  font-size: 14px;
  font-weight: 500;
  letter-spacing: 1px;
  cursor: pointer;
  transition: all 0.3s;
}

.btn-ghost:hover {
  transform: translateY(-2px);
  border-color: rgba(127, 216, 255, 0.75);
  background: rgba(127, 216, 255, 0.12);
}

/* ============ Features Row ============ */
.features-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
  margin-bottom: 40px;
}

.feature-chip {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px;
  background: #fff;
  border: 1px solid var(--border-light);
  border-radius: 12px;
  transition: all 0.25s;
}

.feature-chip:hover {
  border-color: rgba(0, 184, 148, 0.3);
  box-shadow: 0 6px 20px rgba(0, 184, 148, 0.08);
  transform: translateY(-2px);
}

.feature-icon {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  background: linear-gradient(135deg, #d1fae5, #a7f3d0);
  color: #059669;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  transition: transform 0.35s var(--ease-out-expo, ease);
}

.feature-chip:hover .feature-icon {
  transform: scale(1.08) rotate(-4deg);
}

.feature-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}

.feature-sub {
  font-size: 11px;
  color: var(--text-tertiary);
  margin-top: 2px;
}

/* ============ Section ============ */
.section {
  margin-bottom: 40px;
}

.section-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.section-head h2 {
  font-size: 20px;
  font-weight: 700;
  color: var(--text-primary);
  letter-spacing: -0.3px;
}

.see-all {
  font-size: 13px;
  color: var(--text-secondary);
  font-weight: 500;
  transition: color 0.2s;
}

.see-all:hover {
  color: var(--accent-color);
}

/* ============ Works Grid ============ */
.works-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
}

.work-card {
  background: #fff;
  border: 1px solid var(--border-light);
  border-radius: 16px;
  overflow: hidden;
  transition: all 0.45s cubic-bezier(0.4, 0, 0.2, 1);
  cursor: pointer;
  position: relative;
}

.work-card:hover {
  transform: translateY(-8px);
  box-shadow: 0 20px 50px rgba(0, 0, 0, 0.12), 0 0 0 1px rgba(0, 184, 148, 0.15);
  border-color: transparent;
}

/* -- 封面区 -- */
.card-cover {
  position: relative;
  width: 100%;
  height: 180px;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
}

/* 悬停扫光 */
.card-cover::after {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(105deg, transparent 38%, rgba(255, 255, 255, 0.28) 50%, transparent 62%);
  transform: translateX(-120%);
  pointer-events: none;
  z-index: 2;
}

.work-card:hover .card-cover::after {
  transition: transform 0.7s ease;
  transform: translateX(120%);
}

.card-cover.type-image { background: linear-gradient(135deg, #eef2ff 0%, #dbeafe 100%); }
.card-cover.type-audio { background: linear-gradient(135deg, #ecfdf5 0%, #ccfbf1 100%); }
.card-cover.type-video { background: linear-gradient(135deg, #fefce8 0%, #fef3c7 100%); }

.cover-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.6s cubic-bezier(0.4, 0, 0.2, 1);
}

.work-card:hover .cover-img {
  transform: scale(1.08);
}

.cover-video {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-audio {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  width: 100%;
  height: 100%;
}

.audio-bars {
  display: flex;
  align-items: flex-end;
  gap: 3px;
  height: 40px;
}

.audio-bars .bar {
  width: 4px;
  border-radius: 2px;
  background: linear-gradient(to top, #059669, #34d399);
  animation: barPulse 1.2s ease-in-out infinite alternate;
}

@keyframes barPulse {
  0% { transform: scaleY(0.4); opacity: 0.5; }
  100% { transform: scaleY(1); opacity: 1; }
}

.audio-play-btn {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: rgba(5, 150, 105, 0.1);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #059669;
  transition: all 0.3s;
}

.work-card:hover .audio-play-btn {
  background: #059669;
  color: #fff;
  transform: scale(1.1);
  box-shadow: 0 4px 16px rgba(5, 150, 105, 0.3);
}

.cover-fallback {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  width: 100%;
  height: 100%;
  color: var(--text-tertiary);
  font-size: 12px;
  font-weight: 600;
}

.cover-fallback svg {
  opacity: 0.42;
}

/* -- 封面角标 -- */
.type-tag {
  position: absolute;
  top: 12px;
  left: 12px;
  font-size: 10px;
  font-weight: 700;
  padding: 3px 10px;
  border-radius: 6px;
  letter-spacing: 0.5px;
  backdrop-filter: blur(8px);
}

.type-tag.type-image { background: rgba(59, 130, 246, 0.15); color: #2563eb; }
.type-tag.type-audio { background: rgba(5, 150, 105, 0.15); color: #059669; }
.type-tag.type-video { background: rgba(217, 119, 6, 0.15); color: #d97706; }

.verified-tag {
  position: absolute;
  top: 12px;
  right: 12px;
  display: inline-flex;
  align-items: center;
  gap: 3px;
  font-size: 10px;
  font-weight: 600;
  padding: 3px 8px;
  border-radius: 6px;
  background: rgba(5, 150, 105, 0.12);
  color: #059669;
  backdrop-filter: blur(8px);
}

/* -- 卡片信息 -- */
.card-info {
  padding: 18px 20px 20px;
}

.card-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 4px;
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color 0.3s;
}

.work-card:hover .card-title {
  color: #059669;
}

.card-desc {
  font-size: 12px;
  color: var(--text-tertiary);
  line-height: 1.5;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-bottom: 14px;
}

.card-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-top: 12px;
  border-top: 1px solid var(--border-light);
}

.card-price {
  display: flex;
  align-items: baseline;
  gap: 4px;
}

.price-amount {
  font-size: 17px;
  font-weight: 700;
  color: #dc2626;
  letter-spacing: -0.3px;
}

.card-price.free .price-amount {
  font-size: 13px;
  font-weight: 600;
  color: #059669;
}

.price-label {
  font-size: 10px;
  color: var(--text-tertiary);
}

.card-arrow {
  color: var(--text-tertiary);
  opacity: 0;
  transform: translateX(-6px);
  transition: all 0.35s;
}

.work-card:hover .card-arrow {
  opacity: 1;
  transform: translateX(0);
  color: #059669;
}

.empty-state {
  grid-column: 1 / -1;
  text-align: center;
  padding: 48px;
  color: var(--text-tertiary);
}

/* ============ Flow ============ */
.flow-section {
  background: #fff;
  border: 1px solid var(--border-light);
  border-radius: 16px;
  padding: 32px;
}

.flow-section h2 {
  font-size: 20px;
  font-weight: 700;
  color: var(--text-primary);
  margin-bottom: 24px;
}

.flow-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
}

.flow-step {
  position: relative;
  padding: 20px;
  border-radius: 12px;
  background: var(--bg-hover);
  transition: all 0.3s var(--ease-out-expo, ease);
}

.flow-step:hover {
  background: rgba(0, 184, 148, 0.06);
  transform: translateY(-3px);
  box-shadow: 0 10px 26px rgba(0, 184, 148, 0.1);
}

/* 步骤间链式连线 */
.flow-step:not(:last-child)::after {
  content: '';
  position: absolute;
  top: 34px;
  right: -16px;
  width: 12px;
  height: 2px;
  border-radius: 2px;
  background: linear-gradient(90deg, rgba(0, 184, 148, 0.55), rgba(0, 184, 148, 0.12));
}

.step-num {
  font-size: 24px;
  font-weight: 700;
  color: var(--accent-color);
  font-variant-numeric: tabular-nums;
  margin-bottom: 10px;
  letter-spacing: -0.5px;
  transition: transform 0.3s;
}

.flow-step:hover .step-num {
  transform: translateX(3px) scale(1.06);
}

.flow-step h3 {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 6px;
}

.flow-step p {
  font-size: 12px;
  color: var(--text-secondary);
  line-height: 1.5;
}

/* ============ 响应式 ============ */
@media (max-width: 1024px) {
  .features-row { grid-template-columns: repeat(2, 1fr); }
  .works-grid { grid-template-columns: repeat(2, 1fr); }
  .flow-grid { grid-template-columns: repeat(2, 1fr); }
}

@media (max-width: 640px) {
  .hero { padding: 36px 24px; }
  .hero h1 { font-size: 26px; }
  .features-row { grid-template-columns: 1fr; }
  .works-grid { grid-template-columns: 1fr; }
  .flow-grid { grid-template-columns: 1fr; }
}
</style>
