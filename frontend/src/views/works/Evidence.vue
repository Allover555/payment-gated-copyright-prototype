<template>
  <div class="evidence-page">
    <div class="page-banner">
      <div class="banner-deco"><div class="bd1"></div><div class="bd2"></div></div>
      <div class="banner-inner">
        <h1>网页取证</h1>
        <p>输入目标URL，系统将自动截图、保存源码、哈希上链，生成不可篡改的电子证据</p>
      </div>
    </div>

    <!-- 取证表单 -->
    <div class="capture-card">
      <div class="card-inner">
        <div class="input-row">
          <el-input
            v-model="targetUrl"
            placeholder="请输入目标网页URL，如 https://example.com/infringing-page"
            size="large"
            clearable
            :prefix-icon="Link"
            @keyup.enter="startCapture"
          />
          <el-button
            type="primary"
            size="large"
            :loading="capturing"
            :disabled="!targetUrl.trim()"
            @click="startCapture"
          >
            <el-icon v-if="!capturing"><VideoCameraFilled /></el-icon>
            {{ capturing ? '取证中...' : '开始取证' }}
          </el-button>
        </div>
        <div class="tips">
          <span>💡 取证流程：访问网页 → 全页截图 → 保存源码 → 计算哈希 → IPFS存储 → 区块链上链</span>
        </div>
      </div>
    </div>

    <!-- 取证结果 -->
    <div v-if="currentResult" class="result-card">
      <div class="result-header">
        <el-icon class="success-icon"><CircleCheckFilled /></el-icon>
        <span>取证成功</span>
      </div>
      <div class="result-body">
        <div class="result-item">
          <label>目标URL</label>
          <span class="mono">{{ currentResult.targetUrl }}</span>
        </div>
        <div class="result-item">
          <label>网页标题</label>
          <span>{{ currentResult.pageTitle || '-' }}</span>
        </div>
        <div class="result-item">
          <label>取证时间</label>
          <span>{{ formatTime(currentResult.evidenceTime) }}</span>
        </div>
        <div class="result-item">
          <label>证据哈希</label>
          <span class="mono hash">{{ currentResult.evidenceHash }}</span>
        </div>
        <div class="result-item">
          <label>交易哈希</label>
          <span class="mono hash">{{ currentResult.txHash || '上链中...' }}</span>
        </div>
        <div class="result-item">
          <label>区块号</label>
          <span>{{ currentResult.blockNumber || '-' }}</span>
        </div>
        <div class="result-item">
          <label>IPFS CID</label>
          <span class="mono">{{ currentResult.ipfsCid || '-' }}</span>
        </div>
      </div>
    </div>

    <!-- 历史记录 -->
    <div class="history-section">
      <h3>取证记录</h3>
      <el-table :data="evidenceList" stripe style="width: 100%" v-loading="loading">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="targetUrl" label="目标URL" min-width="200" show-overflow-tooltip />
        <el-table-column prop="pageTitle" label="网页标题" width="150" show-overflow-tooltip />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="证据哈希" width="180">
          <template #default="{ row }">
            <span class="mono small">{{ row.evidenceHash ? row.evidenceHash.slice(0, 16) + '...' : '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="取证时间" width="170">
          <template #default="{ row }">
            {{ formatTime(row.evidenceTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="viewDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" title="取证详情" width="600px">
      <div v-if="detailData" class="detail-content">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="目标URL">{{ detailData.targetUrl }}</el-descriptions-item>
          <el-descriptions-item label="网页标题">{{ detailData.pageTitle || '-' }}</el-descriptions-item>
          <el-descriptions-item label="取证时间">{{ formatTime(detailData.evidenceTime) }}</el-descriptions-item>
          <el-descriptions-item label="截图哈希">
            <span class="mono small">{{ detailData.screenshotHash || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="源码哈希">
            <span class="mono small">{{ detailData.sourceHash || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="证据哈希">
            <span class="mono small">{{ detailData.evidenceHash || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="IPFS CID">{{ detailData.ipfsCid || '-' }}</el-descriptions-item>
          <el-descriptions-item label="交易哈希">
            <span class="mono small">{{ detailData.txHash || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="区块号">{{ detailData.blockNumber || '-' }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="statusType(detailData.status)">{{ statusLabel(detailData.status) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item v-if="detailData.failReason" label="失败原因">
            <span class="fail-reason">{{ detailData.failReason }}</span>
          </el-descriptions-item>
        </el-descriptions>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { Link, VideoCameraFilled, CircleCheckFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { captureWebPage, getMyEvidence, getEvidenceDetail } from '../../api/evidence'

const targetUrl = ref('')
const capturing = ref(false)
const currentResult = ref<any>(null)
const evidenceList = ref<any[]>([])
const loading = ref(false)
const detailVisible = ref(false)
const detailData = ref<any>(null)

onMounted(() => {
  loadHistory()
})

async function startCapture() {
  if (!targetUrl.value.trim()) return
  capturing.value = true
  currentResult.value = null
  try {
    const res: any = await captureWebPage(targetUrl.value.trim())
    if (res.code === 200) {
      currentResult.value = res.data
      ElMessage.success('网页取证成功，证据已上链！')
      // 立即刷新一次
      await loadHistory()
      // 兜底：后端事务/链上回执可能略有延迟，1.2s 后再补刷一次，避免列表落不进新记录（B05 修复）
      setTimeout(() => loadHistory(), 1200)
    } else {
      ElMessage.error(res.msg || '取证失败')
    }
  } catch (e: any) {
    ElMessage.error(e.message || '取证请求失败')
  } finally {
    capturing.value = false
  }
}

async function loadHistory() {
  loading.value = true
  try {
    const res: any = await getMyEvidence()
    if (res.code === 200) {
      evidenceList.value = res.data || []
    }
  } finally {
    loading.value = false
  }
}

async function viewDetail(row: any) {
  try {
    const res: any = await getEvidenceDetail(row.id)
    if (res.code === 200) {
      detailData.value = res.data
      detailVisible.value = true
    }
  } catch (e) {
    ElMessage.error('获取详情失败')
  }
}

function statusType(status: number) {
  if (status === 1) return 'success'
  if (status === 2) return 'danger'
  return 'warning'
}

function statusLabel(status: number) {
  if (status === 1) return '取证成功'
  if (status === 2) return '取证失败'
  return '取证中'
}

function formatTime(time: string) {
  if (!time) return '-'
  return new Date(time).toLocaleString('zh-CN')
}
</script>

<style scoped>
.evidence-page { max-width: 1000px; margin: 0 auto; }

/* ===== 入场动画 ===== */
.page-banner { animation: slideUp 0.5s ease-out both; }
.capture-card { animation: slideUp 0.5s ease-out 0.1s both; }
.result-card { animation: slideUp 0.5s ease-out 0.15s both; }
.history-section { animation: slideUp 0.5s ease-out 0.2s both; }
@keyframes slideUp { from { opacity:0; transform:translateY(16px); } to { opacity:1; transform:translateY(0); } }

/* ===== Banner ===== */
.page-banner {
  position: relative; border-radius: 18px; padding: 36px 32px; margin-bottom: 24px;
  background: linear-gradient(135deg, #1a1f36 0%, #2d3a6e 50%, #1a1f36 100%);
  overflow: hidden;
}
.banner-deco { position: absolute; inset: 0; pointer-events: none; }
.bd1 { position: absolute; width: 220px; height: 220px; border-radius: 50%; opacity: 0.07; background: #6c5ce7; top: -60px; right: -50px; }
.bd2 { position: absolute; width: 140px; height: 140px; border-radius: 50%; opacity: 0.06; background: #00b894; bottom: -40px; left: -30px; }
.banner-inner { position: relative; z-index: 1; }
.page-banner h1 { font-size: 24px; font-weight: 700; color: #fff; margin-bottom: 6px; }
.page-banner p { font-size: 14px; color: rgba(255,255,255,0.6); }

/* ===== 取证卡片 ===== */
.capture-card {
  background: #fff; border: 1px solid var(--border-light);
  border-radius: 14px; padding: 0; margin-bottom: 24px; overflow: hidden;
}
.card-inner { padding: 24px; }
.input-row { display: flex; gap: 12px; }
.input-row .el-input { flex: 1; }
.tips { margin-top: 12px; font-size: 12px; color: var(--text-tertiary); }

/* ===== 结果卡片 ===== */
.result-card {
  background: rgba(0,184,148,0.04); border: 1px solid rgba(0,184,148,0.2);
  border-radius: 14px; padding: 20px 24px; margin-bottom: 24px;
}
.result-header {
  display: flex; align-items: center; gap: 8px;
  font-size: 16px; font-weight: 600; color: #059669; margin-bottom: 16px;
}
.success-icon { font-size: 20px; }
.result-body { display: grid; gap: 10px; }
.result-item { display: flex; align-items: baseline; gap: 12px; }
.result-item label { min-width: 80px; font-size: 13px; color: var(--text-secondary); flex-shrink: 0; font-weight: 500; }
.result-item span { font-size: 13px; color: var(--text-primary); word-break: break-all; }

.mono { font-family: 'SF Mono','Consolas','JetBrains Mono',monospace; }
.hash { font-size: 12px !important; color: #6c5ce7 !important; }
.small { font-size: 12px; }

/* ===== 历史记录 ===== */
.history-section { margin-top: 28px; }
.history-section h3 { font-size: 18px; font-weight: 600; color: var(--text-primary); margin-bottom: 16px; }

.detail-content .mono { font-family: 'SF Mono','Consolas',monospace; word-break: break-all; }
.fail-reason { color: #dc2626; font-size: 13px; }
</style>
