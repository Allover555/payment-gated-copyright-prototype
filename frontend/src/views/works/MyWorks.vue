<template>
  <div class="my-works">
    <!-- 页头 -->
    <div class="page-header">
      <div>
        <h1>我的作品</h1>
        <p>管理你的版权资产，追踪链上确权状态</p>
      </div>
      <div class="header-actions">
        <div class="view-toggle">
          <button :class="{ active: viewMode === 'grid' }" @click="viewMode = 'grid'" title="网格视图">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="7" height="7"/><rect x="14" y="3" width="7" height="7"/><rect x="3" y="14" width="7" height="7"/><rect x="14" y="14" width="7" height="7"/></svg>
          </button>
          <button :class="{ active: viewMode === 'list' }" @click="viewMode = 'list'" title="列表视图">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="8" y1="6" x2="21" y2="6"/><line x1="8" y1="12" x2="21" y2="12"/><line x1="8" y1="18" x2="21" y2="18"/><line x1="3" y1="6" x2="3.01" y2="6"/><line x1="3" y1="12" x2="3.01" y2="12"/><line x1="3" y1="18" x2="3.01" y2="18"/></svg>
          </button>
        </div>
        <button class="btn-primary" @click="$router.push('/works/upload')">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><path d="M12 5v14M5 12h14"/></svg>
          上传作品
        </button>
      </div>
    </div>

    <!-- 统计概览 -->
    <div class="stats-row">
      <div class="stat-card" v-for="s in statCards" :key="s.label">
        <div class="stat-icon" :class="s.cls">
          <svg v-if="s.icon==='doc'" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8z"/><polyline points="14 2 14 8 20 8"/></svg>
          <svg v-else-if="s.icon==='check'" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><path d="M20 6L9 17l-5-5"/></svg>
          <svg v-else width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="10"/><path d="M12 6v6l4 2"/></svg>
        </div>
        <div><span class="stat-num">{{ s.value }}</span><span class="stat-label">{{ s.label }}</span></div>
      </div>
    </div>

    <!-- 筛选栏 -->
    <div class="filter-bar">
      <button v-for="f in filterOptions" :key="f.value" class="filter-btn" :class="{ active: activeFilter === f.value }" @click="activeFilter = f.value">
        {{ f.label }}<span class="fbadge" v-if="f.count">{{ f.count }}</span>
      </button>
    </div>

    <!-- 网格视图 -->
    <div class="works-grid" v-if="viewMode === 'grid'" v-loading="loading">
      <div class="grid-card" v-for="(item, idx) in filteredWorks" :key="item.id"
           :style="{ '--i': idx }" @click="$router.push(`/works/${item.id}`)">
        <div class="grid-thumb">
          <img v-if="item.workType === 1 && hasMedia(item)" :src="mediaUrl(item)" alt="" @error="markMediaFailed(item)" />
          <div class="thumb-placeholder" v-else>
            <svg v-if="item.workType===1" width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="8.5" cy="8.5" r="1.5"/><polyline points="21 15 16 10 5 21"/></svg>
            <svg v-else-if="item.workType===2" width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><path d="M9 18V5l12-2v13"/><circle cx="6" cy="18" r="3"/><circle cx="18" cy="16" r="3"/></svg>
            <svg v-else width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><polygon points="5 3 19 12 5 21 5 3"/></svg>
          </div>
          <span class="grid-type" :class="typeClass(item.workType)">{{ typeLabel(item.workType) }}</span>
          <span class="grid-status" :class="statusClass(item.status)">{{ statusLabel(item.status) }}</span>
        </div>
        <div class="grid-info">
          <h3>{{ item.title }}</h3>
          <div class="grid-meta">
            <span class="hash-chip" :title="item.fileHash">{{ item.fileHash ? item.fileHash.slice(0,10) + '...' : '—' }}</span>
            <span class="time-chip">{{ formatDate(item.createdAt) }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 列表视图 -->
    <div class="works-list" v-else v-loading="loading">
      <div class="work-item" v-for="(item, idx) in filteredWorks" :key="item.id"
           :style="{ '--i': idx }" @click="$router.push(`/works/${item.id}`)">
        <div class="item-thumb-sm">
          <img v-if="item.workType === 1 && hasMedia(item)" :src="mediaUrl(item)" alt="" @error="markMediaFailed(item)" />
          <div class="thumb-placeholder-sm" v-else>
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="8.5" cy="8.5" r="1.5"/><polyline points="21 15 16 10 5 21"/></svg>
          </div>
        </div>
        <div class="item-indicator" :class="statusClass(item.status)"></div>
        <div class="item-main">
          <div class="item-top">
            <h3>{{ item.title }}</h3>
            <span class="item-type" :class="typeClass(item.workType)">{{ typeLabel(item.workType) }}</span>
          </div>
          <div class="item-meta">
            <span class="meta-hash" :title="item.fileHash">
              <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M4 9h16M4 15h16M10 3L8 21M16 3l-2 18"/></svg>
              {{ item.fileHash ? item.fileHash.slice(0, 16) + '...' : '暂无' }}
            </span>
            <span class="meta-time">{{ formatDate(item.createdAt) }}</span>
          </div>
        </div>
        <div class="item-status">
          <span class="status-tag" :class="statusClass(item.status)">{{ statusLabel(item.status) }}</span>
        </div>
        <div class="item-arrow">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M9 18l6-6-6-6"/></svg>
        </div>
      </div>
    </div>

    <!-- 空状态 -->
    <div class="empty-state" v-if="!loading && works.length === 0">
      <div class="empty-icon">
        <svg width="56" height="56" viewBox="0 0 24 24" fill="none" stroke="#d1d5db" stroke-width="1.2" stroke-linecap="round">
          <path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8z"/>
          <path d="M14 2v6h6M12 18v-6M9 15h6"/>
        </svg>
      </div>
      <h3>还没有作品</h3>
      <p>上传你的第一个作品，开始链上确权之旅</p>
      <button class="btn-primary" @click="$router.push('/works/upload')">立即上传</button>
    </div>

    <!-- 分页 -->
    <div class="pagination-wrap" v-if="total > 10">
      <el-pagination v-model:current-page="page" :page-size="10" :total="total"
        layout="prev, pager, next" background @current-change="fetchWorks" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { getMyWorks } from '../../api/work'
import { mediaKey, mediaUrl } from '../../utils/media'

const works = ref<any[]>([])
const loading = ref(false)
const failedMedia = ref<Record<string, boolean>>({})
const page = ref(1)
const total = ref(0)
const viewMode = ref<'grid' | 'list'>('grid')
const activeFilter = ref('all')

const confirmedCount = computed(() => works.value.filter(w => w.status === 1).length)
const pendingCount = computed(() => works.value.filter(w => w.status === 0).length)

const statCards = computed(() => [
  { label: '全部作品', value: works.value.length, icon: 'doc', cls: 'ic-blue' },
  { label: '已确权', value: confirmedCount.value, icon: 'check', cls: 'ic-green' },
  { label: '待确权', value: pendingCount.value, icon: 'clock', cls: 'ic-amber' },
])

const filterOptions = computed(() => [
  { label: '全部', value: 'all', count: works.value.length },
  { label: '已确权', value: 'confirmed', count: confirmedCount.value },
  { label: '待确权', value: 'pending', count: pendingCount.value },
])

const filteredWorks = computed(() => {
  if (activeFilter.value === 'confirmed') return works.value.filter(w => w.status === 1)
  if (activeFilter.value === 'pending') return works.value.filter(w => w.status === 0)
  return works.value
})

function typeLabel(t: number) { return t === 1 ? '图片' : t === 2 ? '音频' : '视频' }
function typeClass(t: number) { return t === 1 ? 'type-image' : t === 2 ? 'type-audio' : 'type-video' }
function statusLabel(s: number) { return s === 0 ? '待确权' : s === 1 ? '已确权' : '已下架' }
function statusClass(s: number) { return s === 0 ? 'pending' : s === 1 ? 'confirmed' : 'removed' }
function formatDate(d: string) { return d ? d.replace('T', ' ').slice(0, 16) : '' }

function hasMedia(work: any) {
  const key = mediaKey(work)
  return Boolean(key && mediaUrl(work) && !failedMedia.value[key])
}

function markMediaFailed(work: any) {
  const key = mediaKey(work)
  if (key) failedMedia.value = { ...failedMedia.value, [key]: true }
}

async function fetchWorks() {
  loading.value = true
  try {
    const res: any = await getMyWorks(page.value)
    works.value = res.data.records || []
    total.value = res.data.total || 0
  } finally { loading.value = false }
}

onMounted(fetchWorks)
</script>

<style scoped>
.my-works { max-width: 1100px; margin: 0 auto; }

/* ===== 页头 ===== */
.page-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 24px; }
.page-header h1 { font-size: 26px; font-weight: 700; color: var(--text-primary); letter-spacing: -0.5px; margin-bottom: 4px; }
.page-header p { font-size: 14px; color: var(--text-secondary); }
.header-actions { display: flex; align-items: center; gap: 12px; }

.view-toggle { display: flex; border: 1px solid var(--border-color); border-radius: 8px; overflow: hidden; }
.view-toggle button {
  padding: 7px 10px; border: none; background: #fff; color: var(--text-tertiary);
  cursor: pointer; transition: all 0.2s; display: flex; align-items: center;
}
.view-toggle button.active { background: var(--accent-color, #1a1f36); color: #fff; }
.view-toggle button:not(.active):hover { background: var(--bg-hover); }

.btn-primary {
  display: inline-flex; align-items: center; gap: 8px;
  padding: 10px 22px; background: linear-gradient(135deg, #00b894, #00cec9);
  color: #fff; border: none; border-radius: 10px; font-size: 14px; font-weight: 600;
  cursor: pointer; transition: all 0.3s; box-shadow: 0 4px 12px rgba(0,184,148,0.3);
}
.btn-primary:hover { transform: translateY(-2px); box-shadow: 0 8px 20px rgba(0,184,148,0.4); }

/* ===== 统计 ===== */
.stats-row { display: flex; gap: 12px; margin-bottom: 20px; }
.stat-card {
  flex: 1; display: flex; align-items: center; gap: 12px;
  background: #fff; border: 1px solid var(--border-light); border-radius: 12px;
  padding: 16px 18px; transition: box-shadow 0.25s;
}
.stat-card:hover { box-shadow: 0 4px 16px rgba(0,0,0,0.05); }
.stat-icon {
  width: 38px; height: 38px; border-radius: 10px;
  display: flex; align-items: center; justify-content: center;
}
.ic-blue  { background: rgba(59,130,246,0.1); color: #2563eb; }
.ic-green { background: rgba(0,184,148,0.1); color: #059669; }
.ic-amber { background: rgba(245,158,11,0.1); color: #d97706; }
.stat-num { font-size: 20px; font-weight: 700; color: var(--text-primary); display: block; line-height: 1.1; }
.stat-label { font-size: 12px; color: var(--text-secondary); }

/* ===== 筛选栏 ===== */
.filter-bar { display: flex; gap: 8px; margin-bottom: 16px; }
.filter-btn {
  padding: 5px 14px; border-radius: 18px; font-size: 13px; font-weight: 500;
  border: 1px solid var(--border-color); background: #fff; color: var(--text-secondary);
  cursor: pointer; transition: all 0.2s; display: inline-flex; align-items: center; gap: 5px;
}
.filter-btn:hover { border-color: var(--accent-color); color: var(--accent-color); }
.filter-btn.active { background: var(--accent-color, #1a1f36); color: #fff; border-color: transparent; }
.fbadge {
  font-size: 11px; font-weight: 600; min-width: 18px; text-align: center;
  padding: 0 5px; border-radius: 9px; background: rgba(255,255,255,0.25);
}
.filter-btn:not(.active) .fbadge { background: rgba(0,0,0,0.06); }

/* ===== 网格视图 ===== */
.works-grid {
  display: grid; grid-template-columns: repeat(auto-fill, minmax(240px, 1fr)); gap: 16px;
}
.grid-card {
  background: #fff; border: 1px solid var(--border-light); border-radius: 14px;
  overflow: hidden; cursor: pointer; transition: all 0.3s;
  animation: cardUp 0.35s ease both; animation-delay: calc(var(--i,0) * 50ms);
}
.grid-card:hover { transform: translateY(-4px); box-shadow: 0 12px 32px rgba(0,0,0,0.08); }
@keyframes cardUp { from { opacity:0; transform:translateY(16px); } to { opacity:1; transform:translateY(0); } }

.grid-thumb {
  position: relative; height: 160px; background: linear-gradient(135deg, #f1f5f9, #e2e8f0);
  overflow: hidden; display: flex; align-items: center; justify-content: center;
}
.grid-thumb img { width: 100%; height: 100%; object-fit: cover; }
.thumb-placeholder { color: #94a3b8; }
.grid-type {
  position: absolute; top: 10px; left: 10px;
  font-size: 11px; font-weight: 600; padding: 2px 8px; border-radius: 6px;
  backdrop-filter: blur(6px); background: rgba(255,255,255,0.85);
}
.grid-type.type-image { color: #2563eb; }
.grid-type.type-audio { color: #059669; }
.grid-type.type-video { color: #d97706; }
.grid-status {
  position: absolute; top: 10px; right: 10px;
  font-size: 11px; font-weight: 600; padding: 2px 8px; border-radius: 6px;
}
.grid-status.pending { background: rgba(148,163,184,0.85); color: #fff; }
.grid-status.confirmed { background: rgba(0,184,148,0.9); color: #fff; }
.grid-status.removed { background: rgba(225,29,72,0.85); color: #fff; }

.grid-info { padding: 14px 16px; }
.grid-info h3 {
  font-size: 14px; font-weight: 600; color: var(--text-primary);
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap; margin-bottom: 8px;
}
.grid-meta { display: flex; align-items: center; gap: 8px; }
.hash-chip {
  font-size: 11px; font-family: 'SF Mono','Consolas',monospace; color: var(--text-tertiary);
  background: var(--bg-secondary, #f8fafc); padding: 2px 8px; border-radius: 4px;
}
.time-chip { font-size: 11px; color: var(--text-tertiary); }

/* ===== 列表视图 ===== */
.works-list { display: flex; flex-direction: column; gap: 10px; }
.work-item {
  display: flex; align-items: center; gap: 14px;
  padding: 14px 18px; background: #fff; border: 1px solid var(--border-light);
  border-radius: 12px; cursor: pointer; transition: all 0.3s;
  animation: fadeIn 0.3s ease both; animation-delay: calc(var(--i) * 0.04s);
}
@keyframes fadeIn { from { opacity:0; transform:translateX(-8px); } to { opacity:1; transform:translateX(0); } }
.work-item:hover { transform: translateX(4px); box-shadow: 0 6px 20px rgba(0,0,0,0.05); border-color: rgba(0,184,148,0.2); }

.item-thumb-sm {
  width: 44px; height: 44px; border-radius: 8px; overflow: hidden; flex-shrink: 0;
  background: linear-gradient(135deg, #f1f5f9, #e2e8f0);
  display: flex; align-items: center; justify-content: center;
}
.item-thumb-sm img { width: 100%; height: 100%; object-fit: cover; }
.thumb-placeholder-sm { color: #94a3b8; }

.item-indicator { width: 4px; height: 36px; border-radius: 4px; flex-shrink: 0; }
.item-indicator.pending { background: linear-gradient(180deg, #94a3b8, #cbd5e1); }
.item-indicator.confirmed { background: linear-gradient(180deg, #00b894, #00cec9); }
.item-indicator.removed { background: linear-gradient(180deg, #e11d48, #fb7185); }

.item-main { flex: 1; min-width: 0; }
.item-top { display: flex; align-items: center; gap: 10px; margin-bottom: 4px; }
.item-top h3 { font-size: 14px; font-weight: 600; color: var(--text-primary); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.item-type { font-size: 11px; font-weight: 600; padding: 2px 8px; border-radius: 4px; flex-shrink: 0; }
.item-type.type-image { background: rgba(59,130,246,0.1); color: #2563eb; }
.item-type.type-audio { background: rgba(0,184,148,0.1); color: #059669; }
.item-type.type-video { background: rgba(245,158,11,0.1); color: #d97706; }
.item-meta { display: flex; align-items: center; gap: 16px; }
.meta-hash { display: inline-flex; align-items: center; gap: 4px; font-size: 12px; color: var(--text-tertiary); font-family: 'SF Mono','Consolas',monospace; }
.meta-time { font-size: 12px; color: var(--text-tertiary); }
.item-status { flex-shrink: 0; }
.status-tag { font-size: 12px; font-weight: 500; padding: 4px 12px; border-radius: 20px; }
.status-tag.pending { background: rgba(148,163,184,0.1); color: #64748b; }
.status-tag.confirmed { background: rgba(0,184,148,0.1); color: #059669; }
.status-tag.removed { background: rgba(225,29,72,0.1); color: #e11d48; }
.item-arrow { color: var(--text-tertiary); opacity: 0; transition: all 0.3s; transform: translateX(-4px); }
.work-item:hover .item-arrow { opacity: 1; transform: translateX(0); }

/* ===== 空状态 ===== */
.empty-state { text-align: center; padding: 80px 20px; }
.empty-icon { margin-bottom: 16px; opacity: 0.6; }
.empty-state h3 { font-size: 16px; font-weight: 600; color: var(--text-secondary); margin-bottom: 6px; }
.empty-state p { font-size: 13px; color: var(--text-tertiary); margin-bottom: 20px; }

.pagination-wrap { display: flex; justify-content: center; margin-top: 28px; }

@media (max-width: 768px) {
  .works-grid { grid-template-columns: repeat(2, 1fr); }
  .stats-row { flex-direction: column; }
}
</style>
