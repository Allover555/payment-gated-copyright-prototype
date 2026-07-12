<template>
  <div class="did-page">
    <!-- Banner -->
    <div class="page-banner animate-in">
      <div class="banner-deco"><div class="bd1"></div><div class="bd2"></div><div class="bd3"></div></div>
      <div class="banner-inner">
        <h1>分布式数字身份 & 可验证凭证</h1>
        <p>基于 WeIdentity 的去中心化身份体系，为版权确权提供可移植、可验证的数字凭证</p>
      </div>
    </div>

    <!-- 流程说明 -->
    <div class="flow-card animate-in" style="--delay: 0.1s">
      <div class="flow-title">
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="10"/><path d="M12 16v-4M12 8h.01"/></svg>
        <span>VC 在版权保护中的作用</span>
      </div>
      <div class="flow-steps">
        <div class="flow-step">
          <div class="step-icon step-1">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M21 15v4a2 2 0 01-2 2H5a2 2 0 01-2-2v-4"/><polyline points="17 8 12 3 7 8"/><line x1="12" y1="3" x2="12" y2="15"/></svg>
          </div>
          <div class="step-text">
            <strong>上传确权</strong>
            <span>作品哈希+DID上链</span>
          </div>
        </div>
        <div class="flow-arrow">
          <svg width="20" height="12" viewBox="0 0 20 12"><path d="M0 6h16M14 2l4 4-4 4" stroke="currentColor" stroke-width="1.5" fill="none" stroke-linecap="round"/></svg>
        </div>
        <div class="flow-step">
          <div class="step-icon step-2">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8z"/><path d="M9 15l2 2 4-4"/></svg>
          </div>
          <div class="step-text">
            <strong>签发 VC</strong>
            <span>生成可验证凭证</span>
          </div>
        </div>
        <div class="flow-arrow">
          <svg width="20" height="12" viewBox="0 0 20 12"><path d="M0 6h16M14 2l4 4-4 4" stroke="currentColor" stroke-width="1.5" fill="none" stroke-linecap="round"/></svg>
        </div>
        <div class="flow-step">
          <div class="step-icon step-3">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M4 12v8a2 2 0 002 2h12a2 2 0 002-2v-8"/><polyline points="16 6 12 2 8 6"/><line x1="12" y1="2" x2="12" y2="15"/></svg>
          </div>
          <div class="step-text">
            <strong>分享凭证</strong>
            <span>发送给第三方验证</span>
          </div>
        </div>
        <div class="flow-arrow">
          <svg width="20" height="12" viewBox="0 0 20 12"><path d="M0 6h16M14 2l4 4-4 4" stroke="currentColor" stroke-width="1.5" fill="none" stroke-linecap="round"/></svg>
        </div>
        <div class="flow-step">
          <div class="step-icon step-4">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M22 11.08V12a10 10 0 11-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>
          </div>
          <div class="step-text">
            <strong>独立验证</strong>
            <span>无需平台即可验真</span>
          </div>
        </div>
      </div>
      <p class="flow-note">VC 是您版权的<strong>便携式数字证明</strong>，可离线分享给合作方、律师或法院，对方无需登录本平台即可验证您的版权所有权。</p>
    </div>

    <!-- DID Document 卡片 -->
    <div class="section-card animate-in" style="--delay: 0.2s">
      <div class="card-header">
        <div class="header-left">
          <el-icon><Key /></el-icon>
          <span>我的数字身份 (DID)</span>
        </div>
        <el-button type="primary" :loading="loadingDid" @click="fetchDidDoc" size="small" round>
          刷新
        </el-button>
      </div>
      <div class="card-body" v-if="didDoc">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="DID 标识符">
            <el-tag type="primary" effect="dark" size="large">{{ didDoc.id }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ didDoc.created }}</el-descriptions-item>
          <el-descriptions-item label="公钥类型">{{ didDoc.publicKey?.[0]?.type || '-' }}</el-descriptions-item>
          <el-descriptions-item label="公钥 ID"><code>{{ didDoc.publicKey?.[0]?.id }}</code></el-descriptions-item>
          <el-descriptions-item label="认证方式">{{ didDoc.authentication?.[0]?.type || '-' }}</el-descriptions-item>
          <el-descriptions-item label="服务端点">{{ didDoc.service?.[0]?.serviceEndpoint || '-' }}</el-descriptions-item>
        </el-descriptions>
        <el-collapse class="json-collapse">
          <el-collapse-item title="查看完整 DID Document (JSON)">
            <pre class="json-block">{{ JSON.stringify(didDoc, null, 2) }}</pre>
          </el-collapse-item>
        </el-collapse>
      </div>
      <el-empty v-else description="点击刷新获取 DID 信息" />
    </div>

    <!-- 凭证签发 -->
    <div class="section-card animate-in" style="--delay: 0.3s">
      <div class="card-header">
        <div class="header-left">
          <el-icon><Document /></el-icon>
          <span>签发版权凭证</span>
        </div>
      </div>
      <div class="card-body">
        <p class="section-hint">选择一个已确权的作品，为其签发 W3C 标准的可验证凭证。凭证内含作品哈希、链上交易、DID 签名等信息，可独立验证。</p>
        <el-form inline class="issue-form">
          <el-form-item label="选择作品">
            <el-select v-model="workIdForIssue" placeholder="请选择已确权作品" style="width: 300px" filterable :loading="loadingWorks">
              <el-option
                v-for="w in confirmedWorks"
                :key="w.id"
                :label="`#${w.id} ${w.title}`"
                :value="w.id"
              >
                <div class="work-opt">
                  <span class="work-opt-title">#{{ w.id }} {{ w.title }}</span>
                  <el-tag size="small" type="success" effect="plain">已确权</el-tag>
                </div>
              </el-option>
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="success" :loading="loadingIssue" :disabled="!workIdForIssue" @click="handleIssue">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" style="margin-right: 4px"><path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8z"/><path d="M9 15l2 2 4-4"/></svg>
              签发凭证
            </el-button>
          </el-form-item>
        </el-form>

        <transition name="vc-fade">
          <div v-if="issuedVc" class="vc-display">
            <div class="vc-success-header">
              <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#059669" stroke-width="2" stroke-linecap="round"><path d="M22 11.08V12a10 10 0 11-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>
              <span>凭证签发成功 — 可复制 JSON 分享给第三方验证</span>
            </div>
            <el-descriptions :column="1" border style="margin-top: 12px">
              <el-descriptions-item label="凭证 ID"><el-tag>{{ issuedVc.id }}</el-tag></el-descriptions-item>
              <el-descriptions-item label="类型">{{ issuedVc.type?.join(', ') }}</el-descriptions-item>
              <el-descriptions-item label="签发者 DID">{{ issuedVc.issuer }}</el-descriptions-item>
              <el-descriptions-item label="签发时间">{{ issuedVc.issuanceDate }}</el-descriptions-item>
              <el-descriptions-item label="持有者 DID">{{ issuedVc.credentialSubject?.id }}</el-descriptions-item>
              <el-descriptions-item label="作品标题">{{ issuedVc.credentialSubject?.title }}</el-descriptions-item>
              <el-descriptions-item label="文件哈希">
                <code class="mono-sm">{{ issuedVc.credentialSubject?.fileHash }}</code>
              </el-descriptions-item>
              <el-descriptions-item label="链上交易">
                <code class="mono-sm">{{ issuedVc.credentialSubject?.txHash || '未上链' }}</code>
              </el-descriptions-item>
              <el-descriptions-item label="签名算法">{{ issuedVc.proof?.type }}</el-descriptions-item>
              <el-descriptions-item label="数字签名">
                <code class="mono-xs">{{ issuedVc.proof?.signature?.substring(0, 80) }}...</code>
              </el-descriptions-item>
            </el-descriptions>
            <div class="vc-actions">
              <el-button size="small" @click="copyVcJson">
                <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 01-2-2V4a2 2 0 012-2h9a2 2 0 012 2v1"/></svg>
                复制凭证 JSON
              </el-button>
              <el-button size="small" @click="fillFromIssued">填入验证区</el-button>
            </div>
            <el-collapse class="json-collapse">
              <el-collapse-item title="查看完整凭证 (JSON)">
                <pre class="json-block">{{ JSON.stringify(issuedVc, null, 2) }}</pre>
              </el-collapse-item>
            </el-collapse>
          </div>
        </transition>
      </div>
    </div>

    <!-- 凭证验证 -->
    <div class="section-card animate-in" style="--delay: 0.4s">
      <div class="card-header">
        <div class="header-left">
          <el-icon><CircleCheck /></el-icon>
          <span>验证凭证真伪</span>
        </div>
      </div>
      <div class="card-body">
        <p class="section-hint">任何人都可以将收到的 VC JSON 粘贴到这里验证其真伪，无需知道签发者的私钥，系统会自动通过 DID 公钥验签。</p>
        <el-form>
          <el-form-item label="粘贴凭证 JSON">
            <el-input v-model="vcJsonInput" type="textarea" :rows="6" placeholder="粘贴完整 VC JSON 进行验证..." />
          </el-form-item>
          <el-form-item>
            <el-button type="warning" :loading="loadingVerify" @click="handleVerify">验证凭证</el-button>
            <el-button @click="fillFromIssued" :disabled="!issuedVc">填入已签发凭证</el-button>
          </el-form-item>
        </el-form>

        <transition name="vc-fade">
          <div v-if="verifyResult">
            <el-alert :title="verifyResult.message" :type="verifyResult.valid ? 'success' : 'error'" show-icon :closable="false" />
            <el-descriptions v-if="verifyResult.valid" :column="2" border style="margin-top: 12px">
              <el-descriptions-item label="签发者 DID">{{ verifyResult.issuer }}</el-descriptions-item>
              <el-descriptions-item label="凭证 ID">{{ verifyResult.credentialId }}</el-descriptions-item>
            </el-descriptions>
          </div>
        </transition>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { Key, Document, CircleCheck } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { getDidDocument, issueCredential, verifyCredential } from '@/api/did'
import { getMyWorks } from '@/api/work'

const loadingDid = ref(false)
const loadingIssue = ref(false)
const loadingVerify = ref(false)
const loadingWorks = ref(false)

const didDoc = ref<any>(null)
const workIdForIssue = ref<number | null>(null)
const issuedVc = ref<any>(null)
const vcJsonInput = ref('')
const verifyResult = ref<any>(null)
const worksList = ref<any[]>([])

const confirmedWorks = computed(() => worksList.value.filter(w => w.status === 1))

async function loadWorks() {
  loadingWorks.value = true
  try {
    const res: any = await getMyWorks(1, 200)
    worksList.value = res.data?.records || res.data || []
  } catch { /* ignore */ }
  finally { loadingWorks.value = false }
}

function copyVcJson() {
  if (!issuedVc.value) return
  navigator.clipboard.writeText(JSON.stringify(issuedVc.value, null, 2))
  ElMessage.success('凭证 JSON 已复制到剪贴板')
}

async function fetchDidDoc() {
  loadingDid.value = true
  try {
    const res: any = await getDidDocument()
    didDoc.value = res.data
  } catch (e: any) {
    ElMessage.error(e.message || '获取DID失败')
  } finally {
    loadingDid.value = false
  }
}

async function handleIssue() {
  loadingIssue.value = true
  try {
    const res: any = await issueCredential(workIdForIssue.value)
    issuedVc.value = res.data
    ElMessage.success('凭证签发成功')
  } catch (e: any) {
    ElMessage.error(e.response?.data?.message || e.message || '签发失败')
  } finally {
    loadingIssue.value = false
  }
}

async function handleVerify() {
  if (!vcJsonInput.value.trim()) {
    ElMessage.warning('请粘贴凭证 JSON')
    return
  }
  loadingVerify.value = true
  try {
    const vc = JSON.parse(vcJsonInput.value)
    const res: any = await verifyCredential(vc)
    verifyResult.value = res.data
  } catch (e: any) {
    if (e instanceof SyntaxError) {
      ElMessage.error('JSON 格式错误')
    } else {
      ElMessage.error(e.message || '验证失败')
    }
  } finally {
    loadingVerify.value = false
  }
}

function fillFromIssued() {
  if (issuedVc.value) {
    vcJsonInput.value = JSON.stringify(issuedVc.value, null, 2)
  }
}

onMounted(() => {
  fetchDidDoc()
  loadWorks()
})
</script>

<style scoped>
.did-page { max-width: 960px; margin: 0 auto; }

/* ===== 入场动画 ===== */
.animate-in {
  opacity: 0; transform: translateY(20px);
  animation: slideUp 0.5s ease-out forwards;
  animation-delay: var(--delay, 0s);
}
@keyframes slideUp {
  to { opacity: 1; transform: translateY(0); }
}

/* ===== Banner ===== */
.page-banner {
  position: relative; border-radius: 18px; padding: 36px 32px; margin-bottom: 24px;
  background: linear-gradient(135deg, #1a1f36 0%, #2d3a6e 50%, #1a1f36 100%);
  overflow: hidden;
}
.banner-deco { position: absolute; inset: 0; pointer-events: none; }
.bd1 { position: absolute; width: 200px; height: 200px; border-radius: 50%; opacity: 0.07; background: #6c5ce7; top: -50px; right: -40px; animation: float 6s ease-in-out infinite; }
.bd2 { position: absolute; width: 140px; height: 140px; border-radius: 50%; opacity: 0.06; background: #00b894; bottom: -40px; left: -30px; animation: float 8s ease-in-out infinite reverse; }
.bd3 { position: absolute; width: 100px; height: 100px; border-radius: 50%; opacity: 0.05; background: #fdcb6e; top: 20%; left: 50%; animation: float 7s ease-in-out infinite 1s; }
@keyframes float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-12px); }
}
.banner-inner { position: relative; z-index: 1; }
.page-banner h1 { font-size: 24px; font-weight: 700; color: #fff; margin-bottom: 6px; }
.page-banner p { font-size: 14px; color: rgba(255,255,255,0.6); }

/* ===== 流程卡片 ===== */
.flow-card {
  background: #fff; border: 1px solid var(--border-light);
  border-radius: 14px; padding: 22px 28px; margin-bottom: 18px;
}
.flow-title {
  display: flex; align-items: center; gap: 8px;
  font-size: 15px; font-weight: 600; color: var(--text-primary); margin-bottom: 18px;
}
.flow-title svg { color: #6366f1; }
.flow-steps {
  display: flex; align-items: center; justify-content: center; gap: 8px;
  padding: 16px 0; flex-wrap: wrap;
}
.flow-step {
  display: flex; flex-direction: column; align-items: center; gap: 8px;
  min-width: 90px;
}
.step-icon {
  width: 44px; height: 44px; border-radius: 12px;
  display: flex; align-items: center; justify-content: center;
  transition: transform 0.3s, box-shadow 0.3s;
}
.step-icon:hover { transform: scale(1.1); }
.step-1 { background: rgba(99,102,241,0.12); color: #6366f1; }
.step-2 { background: rgba(0,184,148,0.12); color: #059669; }
.step-3 { background: rgba(245,158,11,0.12); color: #d97706; }
.step-4 { background: rgba(225,29,72,0.12); color: #e11d48; }
.step-text { text-align: center; }
.step-text strong { display: block; font-size: 13px; color: var(--text-primary); }
.step-text span { font-size: 11px; color: var(--text-tertiary); }
.flow-arrow { color: var(--text-tertiary); flex-shrink: 0; }
.flow-note {
  font-size: 13px; color: var(--text-secondary); line-height: 1.7;
  margin-top: 14px; padding: 12px 16px; border-radius: 8px;
  background: linear-gradient(135deg, rgba(99,102,241,0.04), rgba(0,184,148,0.04));
  border-left: 3px solid #6366f1;
}
.flow-note strong { color: #6366f1; }

/* ===== Section Card ===== */
.section-card {
  background: #fff; border: 1px solid var(--border-light);
  border-radius: 14px; margin-bottom: 18px; overflow: hidden;
  transition: box-shadow 0.3s, transform 0.3s;
}
.section-card:hover { box-shadow: 0 6px 20px rgba(0,0,0,0.05); transform: translateY(-1px); }

.card-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 18px 24px; border-bottom: 1px solid var(--border-light);
  background: #fafbfc;
}
.header-left { display: flex; align-items: center; gap: 8px; font-weight: 600; font-size: 15px; color: var(--text-primary); }
.header-left .el-icon { font-size: 18px; color: #6c5ce7; }

.card-body { padding: 22px 24px; }

.section-hint {
  font-size: 13px; color: var(--text-secondary); margin-bottom: 16px; line-height: 1.6;
}

.issue-form { margin-top: 4px; }

.work-opt { display: flex; justify-content: space-between; align-items: center; width: 100%; }
.work-opt-title { font-size: 13px; }

.json-collapse { margin-top: 16px; }
.json-block {
  background: #f1f3f5; padding: 14px; border-radius: 8px;
  font-size: 12px; line-height: 1.6; font-family: 'SF Mono','Consolas',monospace;
  overflow-x: auto; max-height: 360px; overflow-y: auto;
}

.vc-display { margin-top: 16px; }
.vc-success-header {
  display: flex; align-items: center; gap: 8px;
  padding: 12px 16px; border-radius: 10px;
  background: rgba(0,184,148,0.06); border: 1px solid rgba(0,184,148,0.15);
  font-size: 13px; font-weight: 500; color: #059669;
}
.vc-actions {
  display: flex; gap: 8px; margin-top: 14px;
}

.mono-sm { font-family: 'SF Mono','Consolas',monospace; font-size: 12px; word-break: break-all; }
.mono-xs { font-family: 'SF Mono','Consolas',monospace; font-size: 11px; word-break: break-all; }

/* ===== VC 显示/隐藏过渡 ===== */
.vc-fade-enter-active { transition: all 0.4s ease-out; }
.vc-fade-leave-active { transition: all 0.25s ease-in; }
.vc-fade-enter-from { opacity: 0; transform: translateY(12px); }
.vc-fade-leave-to { opacity: 0; transform: translateY(-8px); }

@media (max-width: 640px) {
  .flow-steps { flex-direction: column; gap: 12px; }
  .flow-arrow { transform: rotate(90deg); }
}
</style>
