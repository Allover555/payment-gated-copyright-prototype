<template>
  <div class="pay-return">
    <div class="result-card">
      <div v-if="loading" class="loading-state">
        <div class="spinner"></div>
        <h2>正在查询支付结果...</h2>
        <p>请稍候，正在与支付宝确认支付状态（第 {{ retryCount + 1 }}/{{ maxRetries }} 次查询）</p>
      </div>

      <div v-else-if="success" class="success-state">
        <div class="icon-circle success">
          <svg width="36" height="36" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round">
            <polyline points="20 6 9 17 4 12"/>
          </svg>
        </div>
        <h2>支付成功</h2>
        <p>{{ successText }}</p>
        <div class="info-row" v-if="tradeNo">
          <span class="label">支付宝交易号</span>
          <code>{{ tradeNo }}</code>
        </div>
        <button class="btn-primary" @click="goTransfers">{{ backLabel }}</button>
      </div>

      <div v-else class="fail-state">
        <div class="icon-circle fail">
          <svg width="36" height="36" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round">
            <line x1="18" y1="6" x2="6" y2="18"/>
            <line x1="6" y1="6" x2="18" y2="18"/>
          </svg>
        </div>
        <h2>支付结果待确认</h2>
        <p>{{ errorMsg || '支付状态暂未同步，如已完成支付请稍后刷新查看' }}</p>
        <button class="btn-primary" @click="goTransfers">{{ backLabel }}</button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import request from '../utils/request'

const route = useRoute()
const router = useRouter()

const loading = ref(true)
const success = ref(false)
const tradeNo = ref('')
const errorMsg = ref('')
const retryCount = ref(0)
const successText = ref('版权转让费用已支付，请等待卖方确认转让')
const backLabel = ref('返回转让列表')
const backPath = ref('/transfers')
const maxRetries = 8
let pollTimer: ReturnType<typeof setTimeout> | null = null

function getReturnParams() {
  const params: Record<string, string> = {}
  Object.entries(route.query).forEach(([key, value]) => {
    if (Array.isArray(value)) {
      if (value[0] != null) params[key] = String(value[0])
    } else if (value != null) {
      params[key] = String(value)
    }
  })
  return params
}

async function confirmReturnPayment(params: Record<string, string>) {
  if (!params.out_trade_no || !params.trade_no || !params.sign) return false

  try {
    const res: any = await request.post('/pay/return', params)
    if (res.data?.paid) {
      success.value = true
      tradeNo.value = params.trade_no || res.data.tradeNo || ''
      loading.value = false
      return true
    }
  } catch {
    // Fall back to active query below.
  }
  return false
}

async function queryPayment(outTradeNo: string, alipayTradeNo: string) {
  try {
    const res: any = await request.get('/pay/query', { params: { outTradeNo } })
    if (res.data?.paid) {
      success.value = true
      tradeNo.value = alipayTradeNo || res.data.tradeNo || ''
      loading.value = false
      return
    }
  } catch {
    // ignore, will retry
  }

  retryCount.value++
  if (retryCount.value < maxRetries) {
    // 前3次间隔1.5s，后续间隔3s，给后端更多时间同步
    const delay = retryCount.value <= 3 ? 1500 : 3000
    pollTimer = setTimeout(() => queryPayment(outTradeNo, alipayTradeNo), delay)
  } else {
    success.value = false
    errorMsg.value = '支付状态同步中，如已完成支付可稍后刷新查看'
    loading.value = false
  }
}

onMounted(async () => {
  const returnParams = getReturnParams()
  const outTradeNo = returnParams.out_trade_no
  const alipayTradeNo = returnParams.trade_no

  if (outTradeNo?.startsWith('LIC')) {
    successText.value = '授权费用已支付，授权已生效'
    backLabel.value = '返回我的授权'
    backPath.value = '/my-licenses'
  }

  if (!outTradeNo) {
    loading.value = false
    errorMsg.value = '缺少订单信息'
    return
  }

  const confirmed = await confirmReturnPayment(returnParams)
  if (confirmed) return

  await queryPayment(outTradeNo, alipayTradeNo)
})

onUnmounted(() => {
  if (pollTimer) clearTimeout(pollTimer)
})

function goTransfers() {
  router.push(backPath.value)
}
</script>

<style scoped>
.pay-return {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #f5f7fa 0%, #e8ecf1 100%);
  padding: 20px;
}

.result-card {
  background: #fff;
  border-radius: 16px;
  padding: 48px 40px;
  text-align: center;
  max-width: 440px;
  width: 100%;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.08);
}

.loading-state h2,
.success-state h2,
.fail-state h2 {
  font-size: 22px;
  font-weight: 700;
  color: #1a1f36;
  margin: 16px 0 8px;
}

.loading-state p,
.success-state p,
.fail-state p {
  font-size: 14px;
  color: #64748b;
  margin-bottom: 24px;
}

.icon-circle {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto;
}

.icon-circle.success {
  background: linear-gradient(135deg, #00b894, #00cec9);
}

.icon-circle.fail {
  background: linear-gradient(135deg, #f59e0b, #f97316);
}

.spinner {
  width: 48px;
  height: 48px;
  border: 4px solid #e2e8f0;
  border-top-color: #00b894;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
  margin: 0 auto;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.info-row {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  margin-bottom: 24px;
  font-size: 13px;
}

.info-row .label {
  color: #94a3b8;
}

.info-row code {
  font-family: 'SF Mono', 'Consolas', monospace;
  color: #1a1f36;
  background: #f1f5f9;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 12px;
}

.btn-primary {
  padding: 12px 32px;
  background: linear-gradient(135deg, #1a1f36, #2d3458);
  color: #fff;
  border: none;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
}

.btn-primary:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(26, 31, 54, 0.3);
}
</style>
