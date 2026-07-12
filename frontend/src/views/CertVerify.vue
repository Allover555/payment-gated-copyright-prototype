<template>
  <div class="verify-page">
    <div class="verify-container">
      <!-- 标题区 -->
      <div class="verify-hero">
        <div class="hero-icon">
          <svg width="40" height="40" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round">
            <path d="M9 12l2 2 4-4"/>
            <path d="M12 22c5.523 0 10-4.477 10-10S17.523 2 12 2 2 6.477 2 12s4.477 10 10 10z"/>
          </svg>
        </div>
        <h1>存证证书在线验证</h1>
        <p class="hero-desc">输入证书编号或文件哈希，即可在线核验区块链存证记录的真实性</p>
      </div>

      <!-- 查询表单 -->
      <div class="verify-form-card">
        <div class="form-group">
          <label>证书编号</label>
          <input v-model="certNo" type="text" placeholder="如: CC-000001-20240101" class="form-input" />
        </div>
        <div class="form-divider">
          <span>或</span>
        </div>
        <div class="form-group">
          <label>文件哈希 (SHA-256)</label>
          <input v-model="fileHash" type="text" placeholder="输入文件的SHA-256哈希值" class="form-input mono" />
        </div>
        <button class="btn-verify" :disabled="verifying || (!certNo && !fileHash)" @click="handleVerify">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <circle cx="11" cy="11" r="8"/><path d="M21 21l-4.35-4.35"/>
          </svg>
          {{ verifying ? '验证中...' : '开始验证' }}
        </button>
      </div>

      <!-- 验证结果 -->
      <div class="verify-result" v-if="result">
        <!-- 验证通过 -->
        <div class="result-card success" v-if="result.verified">
          <div class="result-icon success">
            <svg width="32" height="32" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M22 11.08V12a10 10 0 11-5.93-9.14"/>
              <polyline points="22 4 12 14.01 9 11.01"/>
            </svg>
          </div>
          <h2>验证通过</h2>
          <p class="result-msg">{{ result.message }}</p>

          <div class="result-details">
            <div class="detail-row">
              <span class="detail-label">证书编号</span>
              <span class="detail-value highlight">{{ result.certificateNo }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">作品名称</span>
              <span class="detail-value">{{ result.title }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">作品类型</span>
              <span class="detail-value">{{ result.workType }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">版权人</span>
              <span class="detail-value">{{ result.owner }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">文件哈希</span>
              <code class="detail-value mono">{{ result.fileHash || '—' }}</code>
            </div>
            <div class="detail-row">
              <span class="detail-label">IPFS CID</span>
              <code class="detail-value mono">{{ result.ipfsCid || '—' }}</code>
            </div>
            <div class="detail-row">
              <span class="detail-label">交易哈希</span>
              <code class="detail-value mono">{{ result.txHash || '—' }}</code>
            </div>
            <div class="detail-row">
              <span class="detail-label">区块号</span>
              <span class="detail-value">{{ result.blockNumber || '—' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">上链时间</span>
              <span class="detail-value">{{ result.chainTime || '—' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">存证时间</span>
              <span class="detail-value">{{ result.createdAt || '—' }}</span>
            </div>
          </div>

          <div class="trust-badge">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="currentColor"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>
            基于 FISCO-BCOS 联盟链 · 不可篡改 · 可信存证
          </div>
        </div>

        <!-- 验证失败 -->
        <div class="result-card fail" v-else>
          <div class="result-icon fail">
            <svg width="32" height="32" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <circle cx="12" cy="12" r="10"/>
              <line x1="15" y1="9" x2="9" y2="15"/>
              <line x1="9" y1="9" x2="15" y2="15"/>
            </svg>
          </div>
          <h2>验证未通过</h2>
          <p class="result-msg">{{ result.message }}</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { verifyCertificate } from '../api/work'

const certNo = ref('')
const fileHash = ref('')
const verifying = ref(false)
const result = ref<any>(null)

async function handleVerify() {
  verifying.value = true
  result.value = null
  try {
    const res: any = await verifyCertificate({
      certNo: certNo.value || undefined,
      fileHash: fileHash.value || undefined,
    })
    result.value = res.data
  } catch (e: any) {
    result.value = { verified: false, message: '验证服务异常，请稍后重试' }
  } finally {
    verifying.value = false
  }
}
</script>

<style scoped>
.verify-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #f8fafc 0%, #e2e8f0 100%);
  padding: 60px 20px;
}

.verify-container {
  max-width: 640px;
  margin: 0 auto;
}

.verify-hero {
  text-align: center;
  margin-bottom: 32px;
}

.hero-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 72px;
  height: 72px;
  border-radius: 20px;
  background: linear-gradient(135deg, #00b894, #00cec9);
  color: #fff;
  margin-bottom: 16px;
  box-shadow: 0 8px 30px rgba(0, 184, 148, 0.3);
}

.verify-hero h1 {
  font-size: 26px;
  font-weight: 700;
  color: #1a1f36;
  margin-bottom: 8px;
}

.hero-desc {
  font-size: 14px;
  color: #64748b;
  line-height: 1.6;
}

/* Form */
.verify-form-card {
  background: #fff;
  border-radius: 16px;
  padding: 28px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.06);
  border: 1px solid #e2e8f0;
  margin-bottom: 24px;
}

.form-group {
  margin-bottom: 16px;
}

.form-group label {
  display: block;
  font-size: 13px;
  font-weight: 600;
  color: #334155;
  margin-bottom: 8px;
}

.form-input {
  width: 100%;
  padding: 12px 16px;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  font-size: 14px;
  color: #1a1f36;
  background: #f8fafc;
  transition: all 0.2s;
  outline: none;
  box-sizing: border-box;
}

.form-input:focus {
  border-color: #00b894;
  background: #fff;
  box-shadow: 0 0 0 3px rgba(0, 184, 148, 0.1);
}

.form-input.mono {
  font-family: 'SF Mono', 'Consolas', monospace;
  font-size: 12px;
}

.form-divider {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 16px 0;
  color: #94a3b8;
  font-size: 12px;
}

.form-divider::before,
.form-divider::after {
  content: '';
  flex: 1;
  height: 1px;
  background: #e2e8f0;
}

.btn-verify {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  width: 100%;
  padding: 14px;
  background: linear-gradient(135deg, #00b894, #00cec9);
  color: #fff;
  border: none;
  border-radius: 12px;
  font-size: 15px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
  margin-top: 8px;
}

.btn-verify:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 8px 25px rgba(0, 184, 148, 0.4);
}

.btn-verify:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

/* Result */
.result-card {
  background: #fff;
  border-radius: 16px;
  padding: 32px;
  text-align: center;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.06);
  border: 1px solid #e2e8f0;
}

.result-card.success {
  border-top: 4px solid #00b894;
}

.result-card.fail {
  border-top: 4px solid #ef4444;
}

.result-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 64px;
  height: 64px;
  border-radius: 50%;
  margin-bottom: 16px;
}

.result-icon.success {
  background: rgba(0, 184, 148, 0.1);
  color: #00b894;
}

.result-icon.fail {
  background: rgba(239, 68, 68, 0.1);
  color: #ef4444;
}

.result-card h2 {
  font-size: 20px;
  font-weight: 700;
  color: #1a1f36;
  margin-bottom: 6px;
}

.result-msg {
  font-size: 14px;
  color: #64748b;
  margin-bottom: 24px;
}

.result-details {
  text-align: left;
  background: #f8fafc;
  border-radius: 12px;
  padding: 20px;
  margin-bottom: 20px;
}

.detail-row {
  display: flex;
  align-items: baseline;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 1px solid #e2e8f0;
}

.detail-row:last-child {
  border-bottom: none;
}

.detail-label {
  font-size: 12px;
  color: #94a3b8;
  min-width: 72px;
  flex-shrink: 0;
}

.detail-value {
  font-size: 13px;
  color: #1a1f36;
  word-break: break-all;
}

.detail-value.highlight {
  font-weight: 600;
  color: #00b894;
}

.detail-value.mono {
  font-family: 'SF Mono', 'Consolas', monospace;
  font-size: 11px;
  background: #fff;
  padding: 2px 6px;
  border-radius: 4px;
  border: 1px solid #e2e8f0;
}

.trust-badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  background: rgba(0, 184, 148, 0.08);
  color: #059669;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 500;
}
</style>
