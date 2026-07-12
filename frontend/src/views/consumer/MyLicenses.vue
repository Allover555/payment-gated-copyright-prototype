<template>
  <div class="licenses-page" ref="pageRoot">
    <div class="page-head">
      <div>
        <h1>我的授权</h1>
        <p>查看已获得的数字版权授权许可</p>
      </div>
    </div>

    <div class="license-list" v-loading="loading">
      <div v-if="!loading && list.length === 0" class="empty">
        <div class="empty-icon">
          <svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round">
            <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/>
          </svg>
        </div>
        <h3>暂无授权记录</h3>
        <p>前往作品广场发现优质创作，申请正版授权</p>
        <router-link to="/marketplace" class="btn-go">浏览作品广场 →</router-link>
      </div>

      <div class="license-card" v-for="item in list" :key="item.id">
        <div class="card-indicator" :class="statusClass(item.status)"></div>
        <div class="card-main">
          <div class="card-top-row">
            <h3>作品 #{{ item.workId }}</h3>
            <span class="status-tag" :class="statusClass(item.status)">
              {{ statusLabel(item.status) }}
            </span>
          </div>
          <div class="card-meta">
            <span>{{ licenseTypeLabel(item.licenseType) }}</span>
            <span class="sep">·</span>
            <span class="price">¥{{ item.price ?? 0 }}</span>
            <span class="sep">·</span>
            <span>{{ item.startDate || item.startTime || '-' }} ~ {{ item.endDate || item.endTime || '-' }}</span>
          </div>
          <div class="card-hash" v-if="item.txHash">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M10 13a5 5 0 007.54.54l3-3a5 5 0 00-7.07-7.07l-1.72 1.71"/>
              <path d="M14 11a5 5 0 00-7.54-.54l-3 3a5 5 0 007.07 7.07l1.71-1.71"/>
            </svg>
            <code>{{ item.txHash }}</code>
          </div>
          <div class="card-actions" v-if="item.status === 4">
            <button class="btn-pay" @click="handlePay(item.id)">去支付</button>
            <button class="btn-manual-pay" @click="handleSandboxPaid(item.id)">确认已支付</button>
          </div>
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
import { ElMessage, ElMessageBox } from 'element-plus'
import { confirmLicenseSandboxPaid, getReceivedLicenses, payLicense } from '../../api/license'
import { usePageIntro, useScopedListMotion } from '../../composables/usePageMotion'

const pageRoot = ref<HTMLElement | null>(null)
const animateList = useScopedListMotion(pageRoot)

usePageIntro(pageRoot, [{ selector: '.page-head', y: 14 }])

const list = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)

async function loadData() {
  loading.value = true
  try {
    const res: any = await getReceivedLicenses(page.value, size.value)
    list.value = res.data?.records || res.data || []
    total.value = res.data?.total || list.value.length
    await animateList('.license-card')
  } catch {
    list.value = []
  } finally {
    loading.value = false
  }
}

function licenseTypeLabel(t: number) {
  return t === 1 ? '独占授权' : t === 2 ? '共享授权' : '免费授权'
}
function statusLabel(s: number) {
  return s === 0 ? '待审批' : s === 1 ? '生效中' : s === 2 ? '已到期' : s === 4 ? '待支付' : '已撤销'
}
function statusClass(s: number) {
  return s === 0 ? 'pending' : s === 1 ? 'active' : s === 2 ? 'expired' : s === 4 ? 'paying' : 'revoked'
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
    loadData()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.msg || '确认失败')
  }
}

onMounted(loadData)
</script>

<style scoped>
.page-head {
  margin-bottom: 28px;
}

.page-head h1 {
  font-size: 24px;
  font-weight: 700;
  color: var(--text-primary);
  letter-spacing: -0.3px;
  margin-bottom: 4px;
}

.page-head p {
  font-size: 14px;
  color: var(--text-secondary);
}

/* ============ Empty ============ */
.empty {
  text-align: center;
  padding: 64px 20px;
  background: #fff;
  border: 1px solid var(--border-light);
  border-radius: 16px;
}

.empty-icon {
  color: var(--text-tertiary);
  margin-bottom: 16px;
}

.empty h3 {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 6px;
}

.empty p {
  font-size: 13px;
  color: var(--text-secondary);
  margin-bottom: 20px;
}

.btn-go {
  display: inline-block;
  padding: 10px 22px;
  background: linear-gradient(135deg, #00b894, #00cec9);
  color: #fff;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 600;
  transition: all 0.3s;
}

.btn-go:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(0, 184, 148, 0.4);
}

/* ============ License Card ============ */
.license-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.license-card {
  display: flex;
  background: #fff;
  border: 1px solid var(--border-light);
  border-radius: 12px;
  overflow: hidden;
  transition: all 0.25s;
}

.license-card:hover {
  box-shadow: 0 8px 26px rgba(0, 184, 148, 0.08);
  border-color: rgba(0, 184, 148, 0.25);
  transform: translateX(5px);
}

.card-indicator {
  width: 4px;
  flex-shrink: 0;
}

.card-indicator.pending { background: #94a3b8; }
.card-indicator.active {
  background: #00b894;
  animation: indicator-glow 2.4s ease-in-out infinite;
}
.card-indicator.expired { background: #f59e0b; }
.card-indicator.paying {
  background: #6366f1;
  animation: indicator-glow 1.4s ease-in-out infinite;
}
.card-indicator.revoked { background: #e11d48; }

@keyframes indicator-glow {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.45; }
}

.card-main {
  flex: 1;
  padding: 18px 20px;
}

.card-top-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.card-top-row h3 {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
}

.status-tag {
  font-size: 12px;
  font-weight: 600;
  padding: 3px 10px;
  border-radius: 12px;
}

.status-tag.pending { background: rgba(148,163,184,0.12); color: #64748b; }
.status-tag.active { background: rgba(0,184,148,0.12); color: #059669; }
.status-tag.expired { background: rgba(245,158,11,0.12); color: #d97706; }
.status-tag.paying { background: rgba(99,102,241,0.12); color: #6366f1; }
.status-tag.revoked { background: rgba(225,29,72,0.12); color: #e11d48; }

.card-meta {
  font-size: 13px;
  color: var(--text-secondary);
  margin-bottom: 8px;
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.sep { color: var(--border-color); }

.price {
  font-weight: 600;
  color: #f59e0b;
}

.card-hash {
  display: flex;
  align-items: center;
  gap: 6px;
  color: var(--text-tertiary);
}

.card-hash code {
  font-size: 11px;
  font-family: 'SF Mono', 'Consolas', monospace;
  word-break: break-all;
}

.card-actions {
  display: flex;
  gap: 8px;
  margin-top: 12px;
}

.btn-pay,
.btn-manual-pay {
  padding: 7px 14px;
  border-radius: 7px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
}

.btn-pay {
  background: linear-gradient(135deg, #1677ff, #4096ff);
  color: #fff;
  border: none;
}

.btn-pay:hover {
  box-shadow: 0 4px 12px rgba(22,119,255,0.35);
  transform: translateY(-1px);
}

.btn-manual-pay {
  background: rgba(0,184,148,0.1);
  color: #059669;
  border: 1px solid rgba(0,184,148,0.22);
}

.btn-manual-pay:hover {
  background: rgba(0,184,148,0.16);
  transform: translateY(-1px);
}

.pagination-wrap {
  display: flex;
  justify-content: center;
  margin-top: 24px;
}
</style>
