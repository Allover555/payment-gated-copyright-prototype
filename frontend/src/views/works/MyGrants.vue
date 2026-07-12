<template>
  <div class="grants-page">
    <!-- Banner -->
    <div class="page-banner">
      <div class="banner-deco"><div class="bd1"></div><div class="bd2"></div></div>
      <div class="banner-inner">
        <h1>授权管理</h1>
        <p>查看和管理您的版权授权许可 — 包括发出的授权和获得的授权</p>
      </div>
    </div>

    <!-- 统计概览 -->
    <div class="stats-row">
      <div class="stat-card">
        <div class="stat-icon pending-icon">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="10"/><path d="M12 6v6l4 2"/></svg>
        </div>
        <div class="stat-info"><span class="stat-num">{{ pendingCount }}</span><span class="stat-label">待审批</span></div>
      </div>
      <div class="stat-card">
        <div class="stat-icon active-icon">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>
        </div>
        <div class="stat-info"><span class="stat-num">{{ activeCount }}</span><span class="stat-label">生效中</span></div>
      </div>
      <div class="stat-card">
        <div class="stat-icon out-icon">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M17 1l4 4-4 4"/><path d="M3 11V9a4 4 0 014-4h14"/><path d="M7 23l-4-4 4-4"/><path d="M21 13v2a4 4 0 01-4 4H3"/></svg>
        </div>
        <div class="stat-info"><span class="stat-num">{{ grantedList.length }}</span><span class="stat-label">发出</span></div>
      </div>
      <div class="stat-card">
        <div class="stat-icon in-icon">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8z"/><polyline points="14 2 14 8 20 8"/></svg>
        </div>
        <div class="stat-info"><span class="stat-num">{{ receivedList.length }}</span><span class="stat-label">获得</span></div>
      </div>
    </div>

    <!-- Tab 切换 -->
    <div class="tab-bar">
      <button class="tab-btn" :class="{ active: activeTab === 'granted' }" @click="activeTab = 'granted'">
        <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M17 1l4 4-4 4"/><path d="M3 11V9a4 4 0 014-4h14"/></svg>
        我发出的授权
        <span class="tab-count">{{ grantedList.length }}</span>
      </button>
      <button class="tab-btn" :class="{ active: activeTab === 'received' }" @click="activeTab = 'received'">
        <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M7 23l-4-4 4-4"/><path d="M21 13v2a4 4 0 01-4 4H3"/></svg>
        我获得的授权
        <span class="tab-count">{{ receivedList.length }}</span>
      </button>
    </div>

    <!-- 筛选标签 -->
    <div class="filter-bar">
      <button v-for="f in filters" :key="f.value" class="filter-btn" :class="{ active: activeFilter === f.value }" @click="activeFilter = f.value">
        {{ f.label }}
        <span class="filter-count" v-if="f.count > 0">{{ f.count }}</span>
      </button>
    </div>

    <!-- 列表 -->
    <div class="grants-list" v-loading="loading">
      <div v-if="!loading && filteredList.length === 0" class="empty">
        <svg width="52" height="52" viewBox="0 0 24 24" fill="none" stroke="#d1d5db" stroke-width="1.2" stroke-linecap="round">
          <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/>
        </svg>
        <h3>暂无授权记录</h3>
        <p v-if="activeTab === 'granted'">当使用者申请您的作品授权后，将在此处显示</p>
        <p v-else>前往作品市场申请授权后，将在此处显示</p>
      </div>

      <transition-group name="card-list" tag="div" class="cards-wrap">
        <div class="grant-card" v-for="(item, idx) in filteredList" :key="item.id" :style="{ '--i': idx }">
          <div class="card-stripe" :class="statusClass(item.status)"></div>
          <div class="card-body">
            <div class="card-row-top">
              <div class="card-title-area">
                <router-link :to="'/work/' + item.workId" class="work-title-link">
                  {{ item.workTitle || ('作品 #' + item.workId) }}
                  <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M18 13v6a2 2 0 01-2 2H5a2 2 0 01-2-2V8a2 2 0 012-2h6"/><polyline points="15 3 21 3 21 9"/><line x1="10" y1="14" x2="21" y2="3"/></svg>
                </router-link>
                <span class="type-badge" :class="licenseTypeClass(item.licenseType)">{{ licenseTypeLabel(item.licenseType) }}</span>
              </div>
              <span class="status-pill" :class="statusClass(item.status)">{{ statusLabel(item.status, activeTab) }}</span>
            </div>

            <div class="card-info-row">
              <UserCard v-if="activeTab === 'granted'" :user-id="item.licenseeId">
                <div class="info-chip clickable-chip">
                  <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M20 21v-2a4 4 0 00-4-4H8a4 4 0 00-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>
                  <span>授权给 UID #{{ item.licenseeId }}</span>
                </div>
              </UserCard>
              <UserCard v-else :user-id="item.licensorId">
                <div class="info-chip clickable-chip">
                  <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M20 21v-2a4 4 0 00-4-4H8a4 4 0 00-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>
                  <span>授权方 UID #{{ item.licensorId }}</span>
                </div>
              </UserCard>
              <div class="info-chip price-chip" v-if="item.price">
                <span>¥{{ item.price }}</span>
              </div>
              <div class="info-chip" v-else>
                <span class="free-tag">免费</span>
              </div>
              <div class="info-chip" v-if="item.startDate || item.startTime || item.endDate || item.endTime">
                <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="4" width="18" height="18" rx="2" ry="2"/><line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/></svg>
                <span>{{ item.startDate || item.startTime || '-' }} ~ {{ item.endDate || item.endTime || '-' }}</span>
              </div>
            </div>

            <div class="card-chain" v-if="item.txHash">
              <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <path d="M10 13a5 5 0 007.54.54l3-3a5 5 0 00-7.07-7.07l-1.72 1.71"/>
                <path d="M14 11a5 5 0 00-7.54-.54l-3 3a5 5 0 007.07 7.07l1.71-1.71"/>
              </svg>
              <code class="hash-link" @click.stop="copyHash(item.txHash)" title="点击复制">{{ item.txHash }}</code>
              <button class="btn-copy-hash" @click.stop="copyHash(item.txHash)">
                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><rect x="9" y="9" width="13" height="13" rx="2" ry="2"/><path d="M5 15H4a2 2 0 01-2-2V4a2 2 0 012-2h9a2 2 0 012 2v1"/></svg>
              </button>
            </div>

            <div class="card-actions">
              <button class="btn-action btn-detail" @click.stop="router.push('/work/' + item.workId)">
                <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/></svg>
                查看作品
              </button>
              <template v-if="activeTab === 'granted'">
                <template v-if="item.status === 0">
                  <button class="btn-action btn-approve" @click.stop="handleApprove(item.id)">
                    <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><path d="M20 6L9 17l-5-5"/></svg>
                    审批通过
                  </button>
                  <button class="btn-action btn-deny" @click.stop="handleRevoke(item.id)">拒绝</button>
                </template>
                <template v-else-if="item.status === 1">
                  <button class="btn-action btn-revoke" @click.stop="handleRevoke(item.id)">
                    <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="10"/><line x1="15" y1="9" x2="9" y2="15"/><line x1="9" y1="9" x2="15" y2="15"/></svg>
                    撤销授权
                  </button>
                </template>
              </template>
              <template v-else-if="item.status === 4">
                <button class="btn-action btn-pay" @click.stop="handlePay(item.id)">去支付</button>
                <button class="btn-action btn-manual-pay" @click.stop="handleSandboxPaid(item.id)">确认已支付</button>
              </template>
            </div>
          </div>
        </div>
      </transition-group>
    </div>

    <div class="pagination-wrap" v-if="currentTotal > size">
      <el-pagination background layout="prev, pager, next" :total="currentTotal" v-model:current-page="page" :page-size="size" @current-change="loadCurrentTab" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { confirmLicenseSandboxPaid, getGrantedLicenses, getReceivedLicenses, approveLicense, revokeLicense, payLicense } from '../../api/license'
import UserCard from '../../components/UserCard.vue'
import { useUserStore } from '../../stores/user'

const router = useRouter()
const userStore = useUserStore()

const grantedList = ref<any[]>([])
const receivedList = ref<any[]>([])
const grantedTotal = ref(0)
const receivedTotal = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const activeTab = ref(userStore.role === 1 ? 'received' : 'granted')
const activeFilter = ref('all')

const currentList = computed(() => activeTab.value === 'granted' ? grantedList.value : receivedList.value)
const currentTotal = computed(() => activeTab.value === 'granted' ? grantedTotal.value : receivedTotal.value)

const pendingCount = computed(() => grantedList.value.filter(i => i.status === 0).length)
const activeCount = computed(() => [...grantedList.value, ...receivedList.value].filter(i => i.status === 1).length)

const filters = computed(() => [
  { label: '全部', value: 'all', count: currentList.value.length },
  { label: activeTab.value === 'granted' ? '待审批' : '待支付', value: 'pending', count: currentList.value.filter(i => i.status === 0 || i.status === 4).length },
  { label: '生效中', value: 'active', count: currentList.value.filter(i => i.status === 1).length },
  { label: '已结束', value: 'ended', count: currentList.value.filter(i => i.status >= 2 && i.status !== 4).length },
])

const filteredList = computed(() => {
  const base = currentList.value
  if (activeFilter.value === 'all') return base
  if (activeFilter.value === 'pending') return base.filter(i => i.status === 0 || i.status === 4)
  if (activeFilter.value === 'active') return base.filter(i => i.status === 1)
  return base.filter(i => i.status >= 2 && i.status !== 4)
})

watch(activeTab, () => {
  page.value = 1
  activeFilter.value = 'all'
  loadCurrentTab()
})

async function loadGranted() {
  try {
    const res: any = await getGrantedLicenses(page.value, size.value)
    grantedList.value = res.data?.records || res.data || []
    grantedTotal.value = res.data?.total || grantedList.value.length
  } catch { grantedList.value = [] }
}

async function loadReceived() {
  try {
    const res: any = await getReceivedLicenses(page.value, size.value)
    receivedList.value = res.data?.records || res.data || []
    receivedTotal.value = res.data?.total || receivedList.value.length
  } catch { receivedList.value = [] }
}

async function loadCurrentTab() {
  loading.value = true
  if (activeTab.value === 'granted') await loadGranted()
  else await loadReceived()
  loading.value = false
}

async function loadAll() {
  loading.value = true
  await Promise.all([loadGranted(), loadReceived()])
  loading.value = false
}

function licenseTypeLabel(t: number) {
  return t === 1 ? '独占授权' : t === 2 ? '共享授权' : '免费授权'
}
function licenseTypeClass(t: number) {
  return t === 1 ? 'type-exclusive' : t === 2 ? 'type-shared' : 'type-free'
}
function statusLabel(s: number, tab: string) {
  if (tab === 'received') {
    return s === 0 ? '待审批' : s === 1 ? '生效中' : s === 2 ? '已到期' : s === 4 ? '待支付' : '已撤销'
  }
  return s === 0 ? '待审批' : s === 1 ? '生效中' : s === 2 ? '已到期' : '已撤销'
}
function statusClass(s: number) {
  return s === 0 ? 'pending' : s === 1 ? 'active' : s === 2 ? 'expired' : s === 4 ? 'paying' : 'revoked'
}

async function handleApprove(id: number) {
  await ElMessageBox.confirm('确认通过该授权申请？', '审批确认', { type: 'info' })
  try {
    await approveLicense(id)
    ElMessage.success('已审批通过')
    loadAll()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.msg || '操作失败')
  }
}

async function handleRevoke(id: number) {
  await ElMessageBox.confirm('确认撤销该授权？', '撤销确认', { type: 'warning' })
  try {
    await revokeLicense(id)
    ElMessage.success('已撤销')
    loadAll()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.msg || '操作失败')
  }
}

async function handlePay(id: number) {
  try {
    ElMessage.info('正在跳转支付宝...')
    const res: any = await payLicense(id)
    const div = document.createElement('div')
    div.innerHTML = res.data
    document.body.appendChild(div)
    const form = div.querySelector('form')
    if (form) form.submit()
    else ElMessage.error('支付表单解析失败')
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.msg || '支付创建失败')
  }
}

async function handleSandboxPaid(id: number) {
  await ElMessageBox.confirm(
    '如果支付宝沙箱页面已经显示该授权订单已付款，确认后系统会将该授权标记为生效。',
    '确认已支付',
    {
      type: 'info',
      confirmButtonText: '确认已支付',
      cancelButtonText: '取消',
    }
  )
  try {
    await confirmLicenseSandboxPaid(id)
    ElMessage.success('授权已生效')
    loadAll()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.msg || '确认失败')
  }
}

function copyHash(hash: string) {
  navigator.clipboard.writeText(hash)
  ElMessage.success('交易哈希已复制到剪贴板')
}

onMounted(loadAll)
</script>

<style scoped>
.grants-page { max-width: 1000px; margin: 0 auto; }

/* ===== Banner ===== */
.page-banner {
  position: relative; border-radius: 18px; padding: 36px 32px; margin-bottom: 24px;
  background: linear-gradient(135deg, #1a1f36 0%, #2d3a6e 50%, #1a1f36 100%);
  overflow: hidden;
}
.banner-deco { position: absolute; inset: 0; pointer-events: none; }
.bd1 { position: absolute; width: 200px; height: 200px; border-radius: 50%; opacity: 0.07; background: #6c5ce7; top: -50px; right: -40px; }
.bd2 { position: absolute; width: 140px; height: 140px; border-radius: 50%; opacity: 0.06; background: #00b894; bottom: -40px; left: -30px; }
.banner-inner { position: relative; z-index: 1; }
.page-banner h1 { font-size: 24px; font-weight: 700; color: #fff; margin-bottom: 6px; }
.page-banner p { font-size: 14px; color: rgba(255,255,255,0.6); }

/* ===== 统计概览 ===== */
.stats-row { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; margin-bottom: 20px; }
.stat-card {
  display: flex; align-items: center; gap: 14px;
  background: #fff; border: 1px solid var(--border-light);
  border-radius: 14px; padding: 18px 20px;
  transition: box-shadow 0.25s;
}
.stat-card:hover { box-shadow: 0 4px 16px rgba(0,0,0,0.05); }
.stat-icon {
  width: 40px; height: 40px; border-radius: 12px;
  display: flex; align-items: center; justify-content: center;
}
.pending-icon { background: rgba(148,163,184,0.12); color: #64748b; }
.active-icon  { background: rgba(0,184,148,0.12); color: #059669; }
.out-icon     { background: rgba(99,102,241,0.12); color: #6366f1; }
.in-icon      { background: rgba(245,158,11,0.12); color: #d97706; }
.stat-num { font-size: 22px; font-weight: 700; color: var(--text-primary); display: block; line-height: 1.1; }
.stat-label { font-size: 12px; color: var(--text-secondary); }

/* ===== Tab 切换 ===== */
.tab-bar { display: flex; gap: 6px; margin-bottom: 16px; background: #f1f5f9; padding: 4px; border-radius: 12px; }
.tab-btn {
  flex: 1; display: flex; align-items: center; justify-content: center; gap: 8px;
  padding: 10px 16px; border-radius: 10px; border: none;
  font-size: 14px; font-weight: 500; color: var(--text-secondary);
  background: transparent; cursor: pointer; transition: all 0.25s;
}
.tab-btn:hover { color: var(--text-primary); }
.tab-btn.active {
  background: #fff; color: var(--text-primary); font-weight: 600;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
}
.tab-count {
  font-size: 11px; font-weight: 700; min-width: 20px; text-align: center;
  padding: 1px 6px; border-radius: 10px; background: rgba(0,0,0,0.06);
}
.tab-btn.active .tab-count { background: rgba(0,184,148,0.12); color: #059669; }

/* ===== 筛选栏 ===== */
.filter-bar { display: flex; gap: 8px; margin-bottom: 18px; }
.filter-btn {
  padding: 6px 16px; border-radius: 20px; font-size: 13px; font-weight: 500;
  border: 1px solid var(--border-color); background: #fff; color: var(--text-secondary);
  cursor: pointer; transition: all 0.2s; display: inline-flex; align-items: center; gap: 6px;
}
.filter-btn:hover { border-color: var(--accent-color); color: var(--accent-color); }
.filter-btn.active { background: var(--accent-color, #1a1f36); color: #fff; border-color: transparent; }
.filter-count {
  font-size: 11px; font-weight: 600; min-width: 18px; text-align: center;
  padding: 0 5px; border-radius: 9px; background: rgba(255,255,255,0.25);
}
.filter-btn:not(.active) .filter-count { background: rgba(0,0,0,0.06); }

/* ===== 空状态 ===== */
.empty {
  text-align: center; padding: 64px 20px; background: #fff;
  border: 1px solid var(--border-light); border-radius: 16px;
}
.empty svg { color: var(--text-tertiary); margin-bottom: 16px; }
.empty h3 { font-size: 16px; font-weight: 600; margin-bottom: 6px; color: var(--text-secondary); }
.empty p { font-size: 13px; color: var(--text-tertiary); }

/* ===== 卡片列表 ===== */
.cards-wrap { display: flex; flex-direction: column; gap: 10px; }

.grant-card {
  display: flex; background: #fff; border: 1px solid var(--border-light);
  border-radius: 14px; overflow: hidden; transition: all 0.3s;
  animation: cardIn 0.35s ease-out both;
  animation-delay: calc(var(--i, 0) * 60ms);
}
.grant-card:hover { box-shadow: 0 8px 24px rgba(0,0,0,0.06); transform: translateY(-2px); }

@keyframes cardIn { from { opacity: 0; transform: translateY(12px); } to { opacity: 1; transform: translateY(0); } }

.card-stripe { width: 4px; flex-shrink: 0; }
.card-stripe.pending { background: linear-gradient(180deg, #94a3b8, #cbd5e1); }
.card-stripe.active  { background: linear-gradient(180deg, #00b894, #55efc4); }
.card-stripe.expired { background: linear-gradient(180deg, #f59e0b, #fbbf24); }
.card-stripe.revoked { background: linear-gradient(180deg, #e11d48, #f472b6); }
.card-stripe.paying  { background: linear-gradient(180deg, #6366f1, #a78bfa); }

.card-body { flex: 1; padding: 18px 22px; }

.card-row-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
.card-title-area { display: flex; align-items: center; gap: 10px; }
/* 可点击作品标题 */
.work-title-link {
  font-size: 15px; font-weight: 600; color: var(--text-primary);
  text-decoration: none; display: inline-flex; align-items: center; gap: 4px;
  transition: color 0.2s;
}
.work-title-link svg { opacity: 0; transition: opacity 0.2s, transform 0.2s; }
.work-title-link:hover { color: #6366f1; }
.work-title-link:hover svg { opacity: 1; transform: translateX(2px); }

.type-badge { font-size: 11px; font-weight: 600; padding: 2px 10px; border-radius: 10px; }
.type-exclusive { background: rgba(225,29,72,0.08); color: #e11d48; }
.type-shared    { background: rgba(99,102,241,0.08); color: #6366f1; }
.type-free      { background: rgba(0,184,148,0.08); color: #059669; }

.status-pill { font-size: 12px; font-weight: 600; padding: 4px 12px; border-radius: 14px; }
.status-pill.pending { background: rgba(148,163,184,0.12); color: #64748b; }
.status-pill.active  { background: rgba(0,184,148,0.12); color: #059669; }
.status-pill.expired { background: rgba(245,158,11,0.12); color: #d97706; }
.status-pill.revoked { background: rgba(225,29,72,0.12); color: #e11d48; }
.status-pill.paying  { background: rgba(99,102,241,0.12); color: #6366f1; }

/* info chips */
.card-info-row { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 10px; }
.info-chip {
  display: inline-flex; align-items: center; gap: 5px;
  font-size: 12px; color: var(--text-secondary);
  background: var(--bg-secondary, #f8fafc); padding: 4px 10px; border-radius: 8px;
}
.price-chip { font-weight: 600; color: #f59e0b; }
.free-tag { color: #059669; font-weight: 500; }

/* 可点击 chip */
.clickable-chip { cursor: pointer; transition: all 0.2s; }
.clickable-chip:hover { background: rgba(99,102,241,0.08); color: #6366f1; }

/* chain hash */
.card-chain { display: flex; align-items: center; gap: 6px; color: var(--text-tertiary); margin-bottom: 10px; }
.card-chain code { font-size: 11px; font-family: 'SF Mono','Consolas',monospace; word-break: break-all; }
.hash-link { cursor: pointer; transition: color 0.2s; }
.hash-link:hover { color: #6366f1; }
.btn-copy-hash {
  display: inline-flex; align-items: center; justify-content: center;
  width: 22px; height: 22px; border-radius: 4px; border: none;
  background: transparent; color: var(--text-tertiary); cursor: pointer;
  transition: all 0.2s; flex-shrink: 0;
}
.btn-copy-hash:hover { background: rgba(99,102,241,0.1); color: #6366f1; }

/* actions */
.card-actions { display: flex; gap: 8px; padding-top: 4px; }
.btn-action {
  display: inline-flex; align-items: center; gap: 5px;
  padding: 7px 16px; border-radius: 8px; font-size: 12px; font-weight: 600;
  cursor: pointer; transition: all 0.2s; border: none;
}
.btn-approve { background: linear-gradient(135deg, #00b894, #00cec9); color: #fff; }
.btn-approve:hover { transform: translateY(-1px); box-shadow: 0 4px 14px rgba(0,184,148,0.4); }
.btn-deny { background: transparent; color: var(--text-secondary); border: 1px solid var(--border-color); }
.btn-deny:hover { border-color: #e11d48; color: #e11d48; }
.btn-detail { background: rgba(99,102,241,0.08); color: #6366f1; }
.btn-detail:hover { background: rgba(99,102,241,0.15); transform: translateY(-1px); }
.btn-pay { background: linear-gradient(135deg, #1677ff, #4096ff); color: #fff; }
.btn-pay:hover { box-shadow: 0 4px 12px rgba(22,119,255,0.35); transform: translateY(-1px); }
.btn-manual-pay {
  background: rgba(0,184,148,0.1);
  color: #059669;
  border: 1px solid rgba(0,184,148,0.22);
}
.btn-manual-pay:hover { background: rgba(0,184,148,0.16); transform: translateY(-1px); }
.btn-revoke { background: transparent; color: var(--text-secondary); border: 1px solid var(--border-color); }
.btn-revoke:hover { border-color: #e11d48; color: #e11d48; }

/* transition group */
.card-list-enter-active { transition: all 0.3s ease-out; }
.card-list-leave-active { transition: all 0.2s ease-in; }
.card-list-enter-from { opacity: 0; transform: translateY(16px); }
.card-list-leave-to { opacity: 0; transform: translateX(-20px); }

.pagination-wrap { display: flex; justify-content: center; margin-top: 24px; }

@media (max-width: 768px) {
  .stats-row { grid-template-columns: repeat(2, 1fr); }
  .tab-bar { flex-direction: column; }
}
</style>
