<template>
  <div class="transfers-page" ref="pageRoot">
    <!-- 页头 -->
    <div class="page-head">
      <div>
        <h1>版权转让</h1>
        <p>{{ isCreator ? '发起、管理版权所有权的转让交易' : '查看收到的版权转让邀约并完成付款操作' }}</p>
      </div>
    </div>

    <!-- 统计概览 -->
    <div class="stats-row">
      <div class="stat-card" v-for="s in statCards" :key="s.label">
        <div class="stat-ic" :class="s.cls">
          <svg v-if="s.icon==='all'" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M17 1l4 4-4 4M3 11V9a4 4 0 014-4h14M7 23l-4-4 4-4M21 13v2a4 4 0 01-4 4H3"/></svg>
          <svg v-else-if="s.icon==='wait'" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><path d="M12 6v6l4 2"/></svg>
          <svg v-else-if="s.icon==='done'" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><path d="M20 6L9 17l-5-5"/></svg>
          <svg v-else width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="12" y1="1" x2="12" y2="23"/><path d="M17 5H9.5a3.5 3.5 0 000 7h5a3.5 3.5 0 010 7H6"/></svg>
        </div>
        <div><span class="stat-num">{{ s.value }}</span><span class="stat-lbl">{{ s.label }}</span></div>
      </div>
    </div>

    <!-- 发起转让 -->
    <div class="create-card" v-if="isCreator">
      <div class="create-header">
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M17 1l4 4-4 4M3 11V9a4 4 0 014-4h14M7 23l-4-4 4-4M21 13v2a4 4 0 01-4 4H3"/></svg>
        <h3>发起版权转让</h3>
      </div>
      <div class="create-form">
        <div class="form-row">
          <div class="form-field">
            <label>选择作品</label>
            <el-select v-model="newTransfer.workId" filterable placeholder="搜索您的作品" class="field-select" :loading="worksLoading">
              <el-option v-for="w in myWorks" :key="w.id" :label="`#${w.id} ${w.title}`" :value="w.id" />
            </el-select>
          </div>
          <div class="form-field">
            <label>受让人</label>
            <el-select v-model="newTransfer.buyerId" filterable remote :remote-method="searchBuyer" placeholder="输入用户名搜索" class="field-select" :loading="buyerLoading">
              <el-option v-for="u in buyerOptions" :key="u.id" :label="`${u.nickname || u.username} (ID:${u.id})`" :value="u.id" />
            </el-select>
          </div>
          <div class="form-field">
            <label>转让价格 (¥)</label>
            <input v-model.number="newTransfer.price" type="number" placeholder="0.00" class="field-input" />
          </div>
        </div>
        <button class="btn-create" :disabled="!canSubmit || submitting" @click="handleCreate">
          {{ submitting ? '提交中...' : '发起转让' }}
        </button>
      </div>
    </div>

    <!-- 筛选栏 + 转让记录标题 -->
    <div class="section-head">
      <h2>转让记录</h2>
      <div class="filter-bar">
        <button v-for="f in filterOptions" :key="f.value" class="filter-btn" :class="{ active: statusFilter === f.value }" @click="statusFilter = f.value">
          {{ f.label }}<span class="fbadge" v-if="f.count > 0">{{ f.count }}</span>
        </button>
      </div>
    </div>

    <div class="records-list" v-loading="loading">
      <div v-if="!loading && filteredList.length === 0" class="empty">
        <svg width="44" height="44" viewBox="0 0 24 24" fill="none" stroke="#d1d5db" stroke-width="1.5" stroke-linecap="round">
          <path d="M17 1l4 4-4 4M3 11V9a4 4 0 014-4h14M7 23l-4-4 4-4M21 13v2a4 4 0 01-4 4H3"/>
        </svg>
        <h3>暂无转让记录</h3>
        <p>{{ isCreator ? '您尚未发起或参与过版权转让' : '您暂未收到版权转让邀约' }}</p>
      </div>

      <div class="record-card" v-for="(item, idx) in filteredList" :key="item.id" :style="{ '--i': idx }">
        <div class="card-indicator" :class="transferStatusClass(item.status)"></div>
        <div class="card-main">
          <div class="card-top-row">
            <div class="card-title-area">
              <router-link :to="'/work/' + item.workId" class="work-link">
                {{ item.workTitle || ('作品 #' + item.workId) }}
                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M18 13v6a2 2 0 01-2 2H5a2 2 0 01-2-2V8a2 2 0 012-2h6"/><polyline points="15 3 21 3 21 9"/><line x1="10" y1="14" x2="21" y2="3"/></svg>
              </router-link>
              <span class="role-badge" :class="item.sellerId === currentUserId ? 'role-seller' : 'role-buyer'">
                {{ item.sellerId === currentUserId ? '我是卖方' : '我是买方' }}
              </span>
            </div>
            <span class="status-tag" :class="transferStatusClass(item.status)">{{ transferStatusLabel(item.status) }}</span>
          </div>
          <div class="card-meta">
            <span class="price-chip">¥{{ item.price ?? 0 }}</span>
            <span class="meta-sep">·</span>
            <span class="meta-item">
              <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><path d="M12 6v6l4 2"/></svg>
              {{ formatDate(item.createdAt) }}
            </span>
            <span class="meta-sep">·</span>
            <UserCard :user-id="item.sellerId">
              <span class="meta-item clickable-user person-chip">
                <span class="person-role">卖方</span>
                <strong>{{ displayUserName(item, 'seller') }}</strong>
                <em v-if="item.sellerId">UID {{ item.sellerId }}</em>
              </span>
            </UserCard>
            <span class="meta-sep">→</span>
            <UserCard :user-id="item.buyerId">
              <span class="meta-item clickable-user person-chip">
                <span class="person-role">买方</span>
                <strong>{{ displayUserName(item, 'buyer') }}</strong>
                <em v-if="item.buyerId">UID {{ item.buyerId }}</em>
              </span>
            </UserCard>
          </div>
          <div class="card-hash" v-if="item.txHash">
            <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M10 13a5 5 0 007.54.54l3-3a5 5 0 00-7.07-7.07l-1.72 1.71"/>
              <path d="M14 11a5 5 0 00-7.54-.54l-3 3a5 5 0 007.07 7.07l1.71-1.71"/>
            </svg>
            <code class="hash-clickable" @click="copyHash(item.txHash)" title="点击复制">{{ item.txHash }}</code>
            <button class="btn-copy-sm" @click="copyHash(item.txHash)">
              <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><rect x="9" y="9" width="13" height="13" rx="2" ry="2"/><path d="M5 15H4a2 2 0 01-2-2V4a2 2 0 012-2h9a2 2 0 012 2v1"/></svg>
            </button>
          </div>
          <div class="card-actions" v-if="item.status === 0">
            <button class="btn-pay" v-if="item.buyerId === currentUserId" @click="goOrderConfirm(item.id)">去支付</button>
            <button class="btn-manual-pay" v-if="item.buyerId === currentUserId" @click="handleSandboxPaid(item.id)">确认已支付</button>
            <span class="hint-text" v-else>等待买方支付</span>
            <button class="btn-cancel" @click="handleCancel(item.id)">取消转让</button>
          </div>
          <div class="card-actions" v-else-if="item.status === 1">
            <button class="btn-confirm" v-if="item.sellerId === currentUserId" @click="handleConfirm(item.id)">确认转让</button>
            <span class="hint-text" v-else>等待卖方确认</span>
            <button class="btn-cancel" @click="handleCancel(item.id)">取消</button>
          </div>
        </div>
      </div>
    </div>

    <div class="pagination-wrap" v-if="total > size">
      <el-pagination background layout="prev, pager, next" :total="total"
        v-model:current-page="page" :page-size="size" @current-change="loadData" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createTransfer, getMyTransfers, cancelTransfer, confirmTransfer, confirmSandboxPaid, createAlipay } from '../../api/transfer'
import { getMyWorks } from '../../api/work'
import request from '../../utils/request'
import { useUserStore } from '../../stores/user'
import UserCard from '../../components/UserCard.vue'
import { usePageIntro, useScopedListMotion } from '../../composables/usePageMotion'

const userStore = useUserStore()
const currentUserId = userStore.userId
const isCreator = computed(() => userStore.role === 0)
const pageRoot = ref<HTMLElement | null>(null)
const animateList = useScopedListMotion(pageRoot)

usePageIntro(pageRoot, [
  { selector: '.page-head', y: 12 },
  { selector: '.stat-card', y: 16, stagger: 0.05, delay: 0.04 },
  { selector: '.create-card, .section-head', y: 14, stagger: 0.04, delay: 0.1 },
])

const router = useRouter()
const statusFilter = ref('all')

function goOrderConfirm(id: number) {
  router.push(`/order/${id}`)
}

function formatDate(d: string) { return d ? d.replace('T', ' ').slice(0, 16) : '' }

const pendingCount = computed(() => list.value.filter(i => i.status === 0).length)
const completedCount = computed(() => list.value.filter(i => i.status === 2).length)
const totalIncome = computed(() =>
  list.value.filter(i => i.status === 2 && i.sellerId === currentUserId)
    .reduce((s: number, i: any) => s + (i.price || 0), 0)
)
const totalExpense = computed(() =>
  list.value.filter(i => i.status === 2 && i.buyerId === currentUserId)
    .reduce((s: number, i: any) => s + (i.price || 0), 0)
)

const statCards = computed(() => [
  { label: '全部交易', value: list.value.length, icon: 'all', cls: 'ic-blue' },
  { label: '待处理', value: pendingCount.value, icon: 'wait', cls: 'ic-amber' },
  { label: '已完成', value: completedCount.value, icon: 'done', cls: 'ic-green' },
  {
    label: isCreator.value ? '转让收入' : '转让支出',
    value: `¥${isCreator.value ? totalIncome.value : totalExpense.value}`,
    icon: 'income',
    cls: 'ic-purple',
  },
])

const filterOptions = computed(() => [
  { label: '全部', value: 'all', count: list.value.length },
  { label: '待支付', value: 'pending', count: list.value.filter(i => i.status === 0).length },
  { label: '已支付', value: 'paid', count: list.value.filter(i => i.status === 1).length },
  { label: '已完成', value: 'completed', count: completedCount.value },
  { label: '已取消', value: 'cancelled', count: list.value.filter(i => i.status === 3).length },
])

const filteredList = computed(() => {
  if (statusFilter.value === 'pending') return list.value.filter(i => i.status === 0)
  if (statusFilter.value === 'paid') return list.value.filter(i => i.status === 1)
  if (statusFilter.value === 'completed') return list.value.filter(i => i.status === 2)
  if (statusFilter.value === 'cancelled') return list.value.filter(i => i.status === 3)
  return list.value
})

const newTransfer = ref({ workId: null as number | null, buyerId: null as number | null, price: null as number | null })
const submitting = ref(false)
const canSubmit = computed(() => newTransfer.value.workId && newTransfer.value.buyerId && newTransfer.value.price != null)

// 我的作品列表（用于下拉选择）
const myWorks = ref<any[]>([])
const worksLoading = ref(false)

async function loadMyWorks() {
  if (!isCreator.value) {
    myWorks.value = []
    return
  }
  worksLoading.value = true
  try {
    const res: any = await getMyWorks(1, 200)
    myWorks.value = res.data?.records || res.data || []
  } catch { myWorks.value = [] }
  finally { worksLoading.value = false }
}

// 受让人搜索
const buyerOptions = ref<any[]>([])
const buyerLoading = ref(false)

async function searchBuyer(keyword: string) {
  if (!keyword || keyword.length < 1) { buyerOptions.value = []; return }
  buyerLoading.value = true
  try {
    const res: any = await request.get('/auth/search-users', { params: { keyword } })
    buyerOptions.value = res.data || []
  } catch { buyerOptions.value = [] }
  finally { buyerLoading.value = false }
}

const list = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)

async function loadData() {
  loading.value = true
  try {
    const res: any = await getMyTransfers(page.value, size.value)
    list.value = (res.data?.records || res.data || []).map(normalizeTransfer)
    total.value = res.data?.total || list.value.length
    await animateList('.record-card')
  } catch {
    list.value = []
  } finally {
    loading.value = false
  }
}

function normalizeTransfer(item: any) {
  return {
    ...item,
    sellerId: item.sellerId ?? item.fromUserId,
    buyerId: item.buyerId ?? item.toUserId,
    sellerName: item.sellerName ?? item.fromUserName,
    buyerName: item.buyerName ?? item.toUserName,
    createdAt: item.createdAt ?? item.createTime,
  }
}

function displayUserName(item: any, role: 'seller' | 'buyer') {
  const name = role === 'seller'
    ? item.sellerName || item.fromUserName
    : item.buyerName || item.toUserName
  return name || '未知用户'
}

async function handleCreate() {
  if (!isCreator.value || !canSubmit.value) return
  submitting.value = true
  try {
    await createTransfer({
      workId: newTransfer.value.workId!,
      buyerId: newTransfer.value.buyerId!,
      price: newTransfer.value.price!,
    })
    ElMessage.success('转让已发起，等待买方支付')
    newTransfer.value = { workId: null, buyerId: null, price: null }
    loadData()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.msg || '发起失败')
  } finally {
    submitting.value = false
  }
}

async function handlePay(id: number) {
  try {
    const res: any = await createAlipay(id)
    const formHtml = res.data
    // 后端返回支付宝表单HTML，打开新窗口提交
    const div = document.createElement('div')
    div.innerHTML = formHtml
    document.body.appendChild(div)
    const form = div.querySelector('form')
    if (form) form.submit()
    else ElMessage.error('支付表单解析失败')
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.msg || '支付创建失败')
  }
}

async function handleConfirm(id: number) {
  await ElMessageBox.confirm('确认完成转让？所有权将转移给买方', '确认转让', { type: 'info' })
  try {
    await confirmTransfer(id)
    ElMessage.success('转让已完成，所有权已变更')
    loadData()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.msg || '操作失败')
  }
}

async function handleSandboxPaid(id: number) {
  await ElMessageBox.confirm(
    '如果支付宝沙箱页面已经显示该订单已付款，确认后系统会将此转让单标记为已支付。',
    '确认已支付',
    {
      type: 'info',
      confirmButtonText: '确认已支付',
      cancelButtonText: '取消',
    }
  )
  try {
    await confirmSandboxPaid(id)
    ElMessage.success('已标记为已支付，等待卖方确认')
    loadData()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.msg || '确认失败')
  }
}

async function handleCancel(id: number) {
  await ElMessageBox.confirm('确认取消该转让？', '取消确认', { type: 'warning' })
  try {
    await cancelTransfer(id)
    ElMessage.success('已取消')
    loadData()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.msg || '操作失败')
  }
}

function transferStatusLabel(s: number) {
  return s === 0 ? '待支付' : s === 1 ? '已支付' : s === 2 ? '已完成' : s === 3 ? '已取消' : '未知'
}

function transferStatusClass(s: number) {
  return s === 0 ? 'pending' : s === 1 ? 'paid' : s === 2 ? 'completed' : 'cancelled'
}

function copyHash(hash: string) {
  navigator.clipboard.writeText(hash)
  ElMessage.success('交易哈希已复制到剪贴板')
}

onMounted(() => {
  loadData()
  if (isCreator.value) loadMyWorks()
})

watch(statusFilter, () => {
  animateList('.record-card')
})
</script>

<style scoped>
.transfers-page { max-width: 1000px; margin: 0 auto; }

.page-head { margin-bottom: 20px; }
.page-head h1 { font-size: 24px; font-weight: 700; color: var(--text-primary); margin-bottom: 4px; }
.page-head p { font-size: 14px; color: var(--text-secondary); }

/* ===== 统计 ===== */
.stats-row { display: flex; gap: 12px; margin-bottom: 20px; }
.stat-card {
  flex: 1; display: flex; align-items: center; gap: 12px;
  background: #fff; border: 1px solid var(--border-light); border-radius: 12px;
  padding: 16px 18px; transition: box-shadow 0.25s;
}
.stat-card:hover { box-shadow: 0 4px 16px rgba(0,0,0,0.05); }
.stat-ic {
  width: 38px; height: 38px; border-radius: 10px;
  display: flex; align-items: center; justify-content: center;
}
.ic-blue { background: rgba(59,130,246,0.1); color: #2563eb; }
.ic-amber { background: rgba(245,158,11,0.1); color: #d97706; }
.ic-green { background: rgba(0,184,148,0.1); color: #059669; }
.ic-purple { background: rgba(108,92,231,0.1); color: #6c5ce7; }
.stat-num { font-size: 20px; font-weight: 700; color: var(--text-primary); display: block; line-height: 1.1; }
.stat-lbl { font-size: 12px; color: var(--text-secondary); }

/* ===== 发起转让 ===== */
.create-card {
  background: #fff; border: 1px solid var(--border-light);
  border-radius: 14px; padding: 24px 28px; margin-bottom: 28px;
}
.create-header {
  display: flex; align-items: center; gap: 8px; margin-bottom: 18px;
  color: var(--text-primary);
}
.create-header h3 { font-size: 16px; font-weight: 600; }
.form-row { display: grid; grid-template-columns: 1fr 1fr 1fr; gap: 14px; margin-bottom: 16px; }
.form-field label { display: block; font-size: 13px; font-weight: 500; color: var(--text-secondary); margin-bottom: 6px; }
.field-input, .field-select { width: 100%; }
.field-input {
  width: 100%; padding: 10px 14px; border: 1px solid var(--border-color);
  border-radius: 8px; font-size: 13px; color: var(--text-primary);
  transition: border-color 0.2s; outline: none; box-sizing: border-box;
}
:deep(.field-select .el-input__wrapper) { border-radius: 8px; box-shadow: 0 0 0 1px var(--border-color); padding: 4px 12px; }
:deep(.field-select .el-input__wrapper:hover),
:deep(.field-select .el-input__wrapper.is-focus) { box-shadow: 0 0 0 1px #00b894; }
.field-input:focus { border-color: #00b894; box-shadow: 0 0 0 3px rgba(0,184,148,0.1); }
.btn-create {
  padding: 10px 24px; background: linear-gradient(135deg, #1a1f36, #2d3458);
  color: #fff; border: none; border-radius: 8px; font-size: 13px; font-weight: 600;
  cursor: pointer; transition: all 0.2s;
}
.btn-create:hover:not(:disabled) { transform: translateY(-1px); box-shadow: 0 4px 12px rgba(26,31,54,0.3); }
.btn-create:disabled { opacity: 0.5; cursor: not-allowed; }

/* ===== 筛选栏 ===== */
.section-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 16px; }
.section-head h2 { font-size: 18px; font-weight: 600; color: var(--text-primary); }
.filter-bar { display: flex; gap: 6px; }
.filter-btn {
  padding: 4px 12px; border-radius: 16px; font-size: 12px; font-weight: 500;
  border: 1px solid var(--border-color); background: #fff; color: var(--text-secondary);
  cursor: pointer; transition: all 0.2s; display: inline-flex; align-items: center; gap: 4px;
}
.filter-btn:hover { border-color: #00b894; color: #00b894; }
.filter-btn.active { background: var(--accent-color, #1a1f36); color: #fff; border-color: transparent; }
.fbadge {
  font-size: 10px; font-weight: 600; min-width: 16px; text-align: center;
  padding: 0 4px; border-radius: 8px; background: rgba(255,255,255,0.25);
}
.filter-btn:not(.active) .fbadge { background: rgba(0,0,0,0.06); }

/* ===== 记录列表 ===== */
.records-list { display: flex; flex-direction: column; gap: 10px; }
.empty {
  text-align: center; padding: 56px 20px;
  background: #fff; border: 1px solid var(--border-light); border-radius: 14px;
}
.empty svg { margin-bottom: 12px; }
.empty h3 { font-size: 15px; font-weight: 600; margin-bottom: 4px; color: var(--text-secondary); }
.empty p { font-size: 13px; color: var(--text-tertiary); }

.record-card {
  display: flex; background: #fff; border: 1px solid var(--border-light);
  border-radius: 12px; overflow: hidden; transition: all 0.3s;
}
.record-card:hover { box-shadow: 0 6px 20px rgba(0,0,0,0.05); transform: translateX(3px); }

.card-indicator { width: 4px; flex-shrink: 0; }
.card-indicator.pending { background: linear-gradient(180deg, #94a3b8, #cbd5e1); }
.card-indicator.paid { background: linear-gradient(180deg, #1677ff, #4096ff); }
.card-indicator.completed { background: linear-gradient(180deg, #00b894, #00cec9); }
.card-indicator.cancelled { background: linear-gradient(180deg, #9ca3af, #d1d5db); }

.card-main { flex: 1; padding: 16px 20px; }
.card-top-row { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; }
.card-title-area { display: flex; align-items: center; gap: 8px; }
.work-link {
  font-size: 15px; font-weight: 600; color: var(--text-primary);
  text-decoration: none; display: inline-flex; align-items: center; gap: 4px;
  transition: color 0.2s;
}
.work-link svg { opacity: 0; transition: opacity 0.2s, transform 0.2s; }
.work-link:hover { color: #6366f1; }
.work-link:hover svg { opacity: 1; transform: translateX(2px); }

.role-badge { font-size: 11px; font-weight: 600; padding: 2px 8px; border-radius: 4px; }
.role-seller { background: rgba(245,158,11,0.1); color: #d97706; }
.role-buyer { background: rgba(59,130,246,0.1); color: #2563eb; }

.status-tag { font-size: 12px; font-weight: 600; padding: 3px 10px; border-radius: 12px; }
.status-tag.pending { background: rgba(148,163,184,0.12); color: #64748b; }
.status-tag.paid { background: rgba(22,119,255,0.12); color: #1677ff; }
.status-tag.completed { background: rgba(0,184,148,0.12); color: #059669; }
.status-tag.cancelled { background: rgba(107,114,128,0.12); color: #6b7280; }

.card-meta { font-size: 13px; color: var(--text-secondary); margin-bottom: 6px; display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
.price-chip { font-weight: 700; color: #f59e0b; background: rgba(245,158,11,0.08); padding: 1px 8px; border-radius: 4px; }
.meta-sep { color: var(--border-color); }
.meta-item { display: inline-flex; align-items: center; gap: 3px; color: var(--text-tertiary); font-size: 12px; }
.clickable-user { cursor: pointer; transition: color 0.2s; border-radius: 4px; padding: 1px 4px; }
.clickable-user:hover { color: #6366f1; background: rgba(99,102,241,0.06); }
.person-chip {
  gap: 5px;
  color: var(--text-secondary);
}
.person-chip strong {
  color: var(--text-primary);
  font-size: 12px;
  font-weight: 700;
}
.person-chip em {
  color: var(--text-tertiary);
  font-size: 11px;
  font-style: normal;
}
.person-role {
  color: var(--text-tertiary);
}

.card-hash { display: flex; align-items: center; gap: 6px; color: var(--text-tertiary); margin-bottom: 8px; }
.card-hash code { font-size: 11px; font-family: 'SF Mono','Consolas',monospace; word-break: break-all; }
.hash-clickable { cursor: pointer; transition: color 0.2s; }
.hash-clickable:hover { color: #6366f1; }
.btn-copy-sm {
  display: inline-flex; align-items: center; justify-content: center;
  width: 22px; height: 22px; border-radius: 4px; border: none;
  background: transparent; color: var(--text-tertiary); cursor: pointer;
  transition: all 0.2s; flex-shrink: 0;
}
.btn-copy-sm:hover { background: rgba(99,102,241,0.1); color: #6366f1; }

.card-actions { display: flex; gap: 8px; margin-top: 4px; }
.btn-pay {
  padding: 6px 14px; background: linear-gradient(135deg, #1677ff, #4096ff);
  color: #fff; border: none; border-radius: 6px; font-size: 12px; font-weight: 600;
  cursor: pointer; transition: all 0.2s;
}
.btn-pay:hover { box-shadow: 0 4px 12px rgba(22,119,255,0.35); transform: translateY(-1px); }
.btn-manual-pay {
  padding: 6px 14px; background: rgba(0,184,148,0.1); color: #059669;
  border: 1px solid rgba(0,184,148,0.22); border-radius: 6px; font-size: 12px; font-weight: 600;
  cursor: pointer; transition: all 0.2s;
}
.btn-manual-pay:hover { background: rgba(0,184,148,0.16); transform: translateY(-1px); }
.btn-cancel {
  padding: 6px 14px; background: transparent; color: var(--text-secondary);
  border: 1px solid var(--border-color); border-radius: 6px; font-size: 12px;
  cursor: pointer; transition: all 0.2s;
}
.btn-cancel:hover { border-color: #e11d48; color: #e11d48; }
.btn-confirm {
  padding: 6px 14px; background: linear-gradient(135deg, #00b894, #00cec9);
  color: #fff; border: none; border-radius: 6px; font-size: 12px; font-weight: 600;
  cursor: pointer; transition: all 0.2s;
}
.btn-confirm:hover { box-shadow: 0 4px 12px rgba(0,184,148,0.35); transform: translateY(-1px); }
.hint-text { font-size: 12px; color: var(--text-tertiary); display: inline-flex; align-items: center; }

.pagination-wrap { display: flex; justify-content: center; margin-top: 24px; }

@media (max-width: 768px) {
  .stats-row { flex-direction: column; }
  .form-row { grid-template-columns: 1fr; }
  .filter-bar { flex-wrap: wrap; }
}
</style>
