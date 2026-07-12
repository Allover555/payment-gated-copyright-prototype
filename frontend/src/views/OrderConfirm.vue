<template>
  <div class="order-page">
    <div class="order-card" v-loading="loading">
      <!-- 顶部渐变背景 -->
      <div class="card-header">
        <div class="header-glow"></div>
        <div class="price-display">
          <span class="currency">¥</span>
          <span class="amount">{{ transfer?.price ?? '—' }}</span>
        </div>
        <p class="price-label">版权转让费用</p>
      </div>

      <!-- 订单详情 -->
      <div class="card-body" v-if="transfer">
        <div class="info-list">
          <div class="info-item">
            <span class="info-icon">
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8z"/><polyline points="14 2 14 8 20 8"/></svg>
            </span>
            <span class="info-label">作品编号</span>
            <span class="info-value">{{ transfer.workTitle || ('作品 #' + transfer.workId) }}</span>
          </div>
          <div class="info-item">
            <span class="info-icon">
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M20 21v-2a4 4 0 00-4-4H8a4 4 0 00-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>
            </span>
            <span class="info-label">卖方</span>
            <UserCard :user-id="transfer.sellerId">
              <span class="info-value info-value-link seller-name">
                {{ transfer.sellerName || transfer.fromUserName || '未知用户' }}
                <em v-if="transfer.sellerId">UID {{ transfer.sellerId }}</em>
              </span>
            </UserCard>
          </div>
          <div class="info-item">
            <span class="info-icon">
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M17 1l4 4-4 4M3 11V9a4 4 0 014-4h14"/></svg>
            </span>
            <span class="info-label">转让单号</span>
            <span class="info-value">#{{ transfer.id }}</span>
          </div>
          <div class="info-item">
            <span class="info-icon">
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>
            </span>
            <span class="info-label">创建时间</span>
            <span class="info-value">{{ transfer.createdAt }}</span>
          </div>
        </div>

        <!-- 支付保障 -->
        <div class="guarantee-list">
          <div class="guarantee-item">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="currentColor"><path d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z"/></svg>
            链上存证，不可篡改
          </div>
          <div class="guarantee-item">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="currentColor"><path d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z"/></svg>
            支付宝安全支付
          </div>
          <div class="guarantee-item">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="currentColor"><path d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z"/></svg>
            卖方确认后自动过户
          </div>
        </div>

        <!-- 操作按钮 -->
        <button class="btn-pay" :disabled="paying" @click="handlePay">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/>
          </svg>
          {{ paying ? '正在跳转支付宝...' : '确认支付' }}
        </button>
        <button class="btn-manual-pay" :disabled="manualConfirming" @click="handleSandboxPaid">
          {{ manualConfirming ? '确认中...' : '确认已支付' }}
        </button>
        <button class="btn-back" @click="$router.back()">返回</button>
      </div>

      <!-- 加载失败 -->
      <div class="card-body" v-else-if="!loading">
        <p class="error-text">转让记录不存在或已失效</p>
        <button class="btn-back" @click="$router.back()">返回</button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { confirmSandboxPaid, createAlipay } from '../api/transfer'
import request from '../utils/request'
import UserCard from '../components/UserCard.vue'

const route = useRoute()
const router = useRouter()

const transfer = ref<any>(null)
const loading = ref(true)
const paying = ref(false)
const manualConfirming = ref(false)

onMounted(async () => {
  const id = Number(route.params.id)
  if (!id) { loading.value = false; return }
  try {
    const res: any = await request.get(`/transfer/${id}`)
    transfer.value = res.data
  } catch {
    transfer.value = null
  } finally {
    loading.value = false
  }
})

async function handlePay() {
  if (!transfer.value) return
  paying.value = true
  try {
    const res: any = await createAlipay(transfer.value.id)
    const formHtml = res.data
    const div = document.createElement('div')
    div.innerHTML = formHtml
    document.body.appendChild(div)
    const form = div.querySelector('form')
    if (form) form.submit()
    else ElMessage.error('支付表单解析失败')
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.msg || '支付创建失败')
    paying.value = false
  }
}

async function handleSandboxPaid() {
  if (!transfer.value) return
  await ElMessageBox.confirm(
    '如果支付宝沙箱页面已经显示该订单已付款，确认后系统会将此转让单标记为已支付。',
    '确认已支付',
    {
      type: 'info',
      confirmButtonText: '确认已支付',
      cancelButtonText: '取消',
    }
  )
  manualConfirming.value = true
  try {
    await confirmSandboxPaid(transfer.value.id)
    ElMessage.success('已标记为已支付，等待卖方确认')
    router.push('/transfers')
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.msg || '确认失败')
  } finally {
    manualConfirming.value = false
  }
}
</script>

<style scoped>
.order-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #f8fafc 0%, #e2e8f0 100%);
  padding: 40px 20px;
}

.order-card {
  width: 100%;
  max-width: 420px;
  background: #fff;
  border-radius: 24px;
  overflow: hidden;
  box-shadow: 0 25px 60px rgba(0, 0, 0, 0.12);
}

.card-header {
  position: relative;
  padding: 48px 32px 36px;
  background: linear-gradient(135deg, #1a1f36, #2d3458);
  text-align: center;
  overflow: hidden;
}

.header-glow {
  position: absolute;
  top: -50%;
  left: 50%;
  transform: translateX(-50%);
  width: 300px;
  height: 300px;
  background: radial-gradient(circle, rgba(0, 184, 148, 0.3), transparent 70%);
  pointer-events: none;
}

.price-display {
  position: relative;
  display: flex;
  align-items: flex-start;
  justify-content: center;
  gap: 4px;
}

.currency {
  font-size: 24px;
  font-weight: 600;
  color: rgba(255, 255, 255, 0.8);
  margin-top: 8px;
}

.amount {
  font-size: 56px;
  font-weight: 800;
  color: #fff;
  letter-spacing: -2px;
  line-height: 1;
}

.price-label {
  position: relative;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.6);
  margin-top: 12px;
}

.card-body {
  padding: 32px;
}

.info-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
  margin-bottom: 24px;
}

.info-item {
  display: flex;
  align-items: center;
  gap: 12px;
}

.info-icon {
  width: 32px;
  height: 32px;
  border-radius: 8px;
  background: var(--bg-hover, #f8f9fa);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--text-secondary, #64748b);
  flex-shrink: 0;
}

.info-label {
  font-size: 13px;
  color: var(--text-secondary, #64748b);
  flex: 1;
}

.info-value {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary, #1e293b);
}
.info-value:not(.seller-name) { font-family: 'SF Mono', 'Consolas', monospace; }
.info-value-link {
  cursor: pointer;
  transition: color 0.2s;
  border-bottom: 1px dashed transparent;
}
.info-value-link:hover {
  color: #6366f1;
  border-bottom-color: #6366f1;
}
.seller-name {
  display: inline-flex;
  align-items: baseline;
  gap: 6px;
}
.seller-name em {
  color: var(--text-tertiary, #94a3b8);
  font-size: 11px;
  font-style: normal;
  font-weight: 500;
}

.guarantee-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 16px;
  background: linear-gradient(135deg, #ecfdf5, #f0fdf4);
  border-radius: 12px;
  margin-bottom: 28px;
}

.guarantee-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: #059669;
  font-weight: 500;
}

.btn-pay {
  width: 100%;
  padding: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  background: linear-gradient(135deg, #1a1f36, #2d3458);
  color: #fff;
  border: none;
  border-radius: 14px;
  font-size: 15px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
  margin-bottom: 12px;
}

.btn-pay:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 8px 24px rgba(26, 31, 54, 0.35);
}

.btn-pay:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.btn-manual-pay {
  width: 100%;
  padding: 14px;
  background: rgba(0, 184, 148, 0.1);
  color: #059669;
  border: 1px solid rgba(0, 184, 148, 0.22);
  border-radius: 12px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
  margin-bottom: 12px;
}

.btn-manual-pay:hover:not(:disabled) {
  background: rgba(0, 184, 148, 0.16);
  transform: translateY(-1px);
}

.btn-manual-pay:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.btn-back {
  width: 100%;
  padding: 12px;
  background: transparent;
  color: var(--text-secondary, #64748b);
  border: 1px solid var(--border-color, #e2e8f0);
  border-radius: 12px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s;
}

.btn-back:hover {
  border-color: var(--text-tertiary, #94a3b8);
  color: var(--text-primary, #1e293b);
}

.error-text {
  text-align: center;
  color: var(--text-secondary, #64748b);
  margin-bottom: 20px;
}
</style>
