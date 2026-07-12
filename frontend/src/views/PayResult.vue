<template>
  <div class="pay-result-page">
    <div class="result-card">
      <div class="result-icon success">
        <svg width="64" height="64" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
          <circle cx="12" cy="12" r="10"/>
          <path d="M8 12l2.5 2.5L16 9"/>
        </svg>
      </div>
      <h1>支付成功</h1>
      <p class="desc">支付宝交易已完成，版权转让流程继续中</p>

      <div class="info-list">
        <div class="info-item" v-if="outTradeNo">
          <span class="label">订单号</span>
          <code>{{ outTradeNo }}</code>
        </div>
        <div class="info-item" v-if="tradeNo">
          <span class="label">支付宝交易号</span>
          <code>{{ tradeNo }}</code>
        </div>
        <div class="info-item" v-if="totalAmount">
          <span class="label">支付金额</span>
          <span class="amount">¥{{ totalAmount }}</span>
        </div>
      </div>

      <div class="actions">
        <button class="btn-primary" @click="goTransfers">查看转让记录</button>
        <button class="btn-secondary" @click="goDashboard">返回工作台</button>
      </div>

      <p class="auto-tip">{{ countdown }}s 后自动跳转到转让记录...</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()

const outTradeNo = ref('')
const tradeNo = ref('')
const totalAmount = ref('')
const countdown = ref(5)
let timer: ReturnType<typeof setInterval> | null = null

onMounted(() => {
  outTradeNo.value = (route.query.out_trade_no as string) || ''
  tradeNo.value = (route.query.trade_no as string) || ''
  totalAmount.value = (route.query.total_amount as string) || ''

  timer = setInterval(() => {
    countdown.value--
    if (countdown.value <= 0) {
      goTransfers()
    }
  }, 1000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})

function goTransfers() {
  if (timer) clearInterval(timer)
  router.push('/transfers')
}

function goDashboard() {
  if (timer) clearInterval(timer)
  router.push('/dashboard')
}
</script>

<style scoped>
.pay-result-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #f5f7fa 0%, #e4e8ee 100%);
  padding: 20px;
}

.result-card {
  background: #fff;
  border-radius: 20px;
  padding: 48px 40px;
  text-align: center;
  max-width: 460px;
  width: 100%;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.08);
}

.result-icon {
  margin-bottom: 20px;
}

.result-icon.success {
  color: #00b894;
}

.result-card h1 {
  font-size: 24px;
  font-weight: 700;
  color: #1a1f36;
  margin-bottom: 8px;
}

.desc {
  font-size: 14px;
  color: #64748b;
  margin-bottom: 28px;
}

.info-list {
  background: #f8fafc;
  border-radius: 12px;
  padding: 16px 20px;
  margin-bottom: 28px;
  text-align: left;
}

.info-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 0;
  border-bottom: 1px solid #f1f5f9;
}

.info-item:last-child {
  border-bottom: none;
}

.info-item .label {
  font-size: 13px;
  color: #64748b;
}

.info-item code {
  font-size: 12px;
  font-family: 'SF Mono', 'Consolas', monospace;
  color: #374151;
  background: #e2e8f0;
  padding: 2px 8px;
  border-radius: 4px;
}

.info-item .amount {
  font-size: 16px;
  font-weight: 700;
  color: #f59e0b;
}

.actions {
  display: flex;
  gap: 12px;
  justify-content: center;
  margin-bottom: 16px;
}

.btn-primary {
  padding: 12px 28px;
  background: linear-gradient(135deg, #00b894, #00cec9);
  color: #fff;
  border: none;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
}

.btn-primary:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(0, 184, 148, 0.4);
}

.btn-secondary {
  padding: 12px 28px;
  background: transparent;
  color: #64748b;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s;
}

.btn-secondary:hover {
  border-color: #94a3b8;
  color: #374151;
}

.auto-tip {
  font-size: 12px;
  color: #94a3b8;
}
</style>
