<template>
  <div class="profile-page" ref="pageRoot" v-loading="loading">
    <section class="identity-band">
      <div class="identity-main">
        <div class="avatar-large">
          <img v-if="profile.avatar" :src="profile.avatar" alt="" />
          <span v-else>{{ avatarLetter }}</span>
        </div>

        <div class="identity-copy">
          <div class="eyebrow">{{ isExternalProfile ? '创作者主页' : '个人主页' }}</div>
          <h1>{{ displayName }}</h1>
          <div class="identity-meta">
            <span>
              <el-icon><User /></el-icon>
              @{{ profile.username || '-' }}
            </span>
            <span :class="['role-pill', roleTone]">
              <el-icon><Medal /></el-icon>
              {{ roleLabel(profile.role) }}
            </span>
            <span>
              <el-icon><Calendar /></el-icon>
              {{ formatDate(profile.createdAt) }}
            </span>
          </div>
        </div>
      </div>

      <div class="identity-status">
        <span :class="['did-status', profile.did ? 'active' : 'pending']">
          <span class="status-dot"></span>
          {{ profile.did ? 'DID 已建立' : 'DID 未生成' }}
        </span>
        <button v-if="profile.did" class="copy-btn" @click="copyDid">
          <el-icon><CopyDocument /></el-icon>
          复制 DID
        </button>
      </div>
    </section>

    <section class="metrics-grid">
      <div class="metric-card" v-for="item in metricCards" :key="item.label">
        <div :class="['metric-icon', item.tone]">
          <el-icon><component :is="item.icon" /></el-icon>
        </div>
        <div class="metric-body">
          <span class="metric-value">{{ item.value }}</span>
          <span class="metric-label">{{ item.label }}</span>
        </div>
      </div>
    </section>

    <div class="profile-grid">
      <section class="info-panel">
        <div class="panel-head">
          <div>
            <h2>账户信息</h2>
            <p>{{ profile.username || '当前账户' }}</p>
          </div>
          <span class="panel-badge">{{ roleLabel(profile.role) }}</span>
        </div>

        <div class="info-list">
          <div class="info-row" v-for="row in infoRows" :key="row.label">
            <span class="row-icon">
              <el-icon><component :is="row.icon" /></el-icon>
            </span>
            <span class="row-label">{{ row.label }}</span>
            <span class="row-value">{{ row.value }}</span>
          </div>
        </div>
      </section>

      <aside class="identity-panel">
        <div class="panel-head compact">
          <div>
            <h2>链上身份</h2>
            <p>{{ profile.did ? 'W3C DID' : '未绑定' }}</p>
          </div>
          <span :class="['chain-chip', profile.did ? 'active' : 'pending']">
            {{ profile.did ? '可验证' : '待生成' }}
          </span>
        </div>

        <div v-if="profile.did" class="did-box">
          <span>DID</span>
          <code>{{ profile.did }}</code>
        </div>
        <div v-else class="did-empty">
          <el-icon><Connection /></el-icon>
          <span>暂无 DID</span>
        </div>

        <div class="chain-list">
          <div class="chain-row">
            <span>确权作品</span>
            <strong>{{ profile.confirmedWorks ?? 0 }}</strong>
          </div>
          <div class="chain-row">
            <span>授权流转</span>
            <strong>{{ (profile.licensesOut ?? 0) + (profile.licensesIn ?? 0) }}</strong>
          </div>
          <div class="chain-row">
            <span>注册日期</span>
            <strong>{{ formatDate(profile.createdAt) }}</strong>
          </div>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  Calendar,
  Cellphone,
  CircleCheck,
  Connection,
  CopyDocument,
  Document,
  Key,
  Link,
  Medal,
  Message,
  User,
  Wallet,
} from '@element-plus/icons-vue'
import { getProfile, getUserCard } from '@/api/user'
import { usePageIntro } from '@/composables/usePageMotion'

const route = useRoute()
const pageRoot = ref<HTMLElement | null>(null)
const profile = ref<any>({})
const loading = ref(false)

usePageIntro(pageRoot, [
  { selector: '.identity-band', y: 14 },
  { selector: '.metric-card', y: 16, stagger: 0.05, delay: 0.06 },
  { selector: '.info-panel, .identity-panel', y: 14, stagger: 0.05, delay: 0.12 },
])

const isExternalProfile = computed(() => Boolean(route.params.id))
const displayName = computed(() => profile.value.nickname || profile.value.username || '加载中...')
const avatarLetter = computed(() => (displayName.value || '?').charAt(0).toUpperCase())
const roleTone = computed(() => {
  if (profile.value.role === 0) return 'creator'
  if (profile.value.role === 1) return 'consumer'
  if (profile.value.role === 2) return 'admin'
  return 'unknown'
})

const metricCards = computed(() => [
  { label: '总作品', value: profile.value.totalWorks ?? 0, icon: Document, tone: 'blue' },
  { label: '已确权', value: profile.value.confirmedWorks ?? 0, icon: CircleCheck, tone: 'green' },
  { label: '发出授权', value: profile.value.licensesOut ?? 0, icon: Key, tone: 'amber' },
  { label: '获得授权', value: profile.value.licensesIn ?? 0, icon: Wallet, tone: 'cyan' },
])

const infoRows = computed(() => [
  { label: '用户名', value: profile.value.username || '-', icon: User },
  { label: '昵称', value: profile.value.nickname || '-', icon: Medal },
  { label: '邮箱', value: profile.value.email || '未设置', icon: Message },
  { label: '手机', value: profile.value.phone || '未设置', icon: Cellphone },
  { label: '角色', value: roleLabel(profile.value.role), icon: Link },
  { label: '注册时间', value: formatDate(profile.value.createdAt), icon: Calendar },
])

async function loadProfile() {
  loading.value = true
  try {
    const targetId = route.params.id
    if (targetId) {
      const res: any = await getUserCard(Number(targetId))
      profile.value = res.data || {}
    } else {
      const res: any = await getProfile()
      profile.value = res.data || {}
    }
  } catch {
    profile.value = {}
  } finally {
    loading.value = false
  }
}

function roleLabel(role: number) {
  if (role === 0) return '创作者'
  if (role === 1) return '使用者'
  if (role === 2) return '管理员'
  return '-'
}

function formatDate(value: string) {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value.replace('T', ' ').slice(0, 10)
  return date.toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' })
}

async function copyDid() {
  if (!profile.value.did) return
  await navigator.clipboard.writeText(profile.value.did)
  ElMessage.success('DID 已复制')
}

onMounted(loadProfile)
</script>

<style scoped>
.profile-page {
  max-width: 1120px;
  margin: 0 auto;
}

.identity-band {
  position: relative;
  min-height: 178px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 30px;
  color: #fff;
  overflow: hidden;
  border-radius: 8px;
  background:
    linear-gradient(90deg, rgba(255, 255, 255, 0.05) 1px, transparent 1px),
    linear-gradient(0deg, rgba(255, 255, 255, 0.05) 1px, transparent 1px),
    linear-gradient(135deg, #141c2f 0%, #23385c 58%, #0f5a50 100%);
  background-size: 28px 28px, 28px 28px, auto;
  border: 1px solid rgba(255, 255, 255, 0.12);
  box-shadow: var(--shadow-lg);
}

.identity-main {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 22px;
  min-width: 0;
}

.avatar-large {
  width: 92px;
  height: 92px;
  border-radius: 8px;
  overflow: hidden;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #00b894, #3b82f6);
  border: 1px solid rgba(255, 255, 255, 0.32);
  box-shadow: 0 18px 38px rgba(0, 0, 0, 0.18);
  color: #fff;
  font-size: 34px;
  font-weight: 800;
}

.avatar-large img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.identity-copy {
  min-width: 0;
}

.eyebrow {
  display: inline-flex;
  align-items: center;
  height: 24px;
  padding: 0 10px;
  margin-bottom: 12px;
  border-radius: 6px;
  background: rgba(255, 255, 255, 0.12);
  color: rgba(255, 255, 255, 0.78);
  font-size: 12px;
  font-weight: 600;
}

.identity-copy h1 {
  margin: 0 0 12px;
  color: #fff;
  font-size: 30px;
  line-height: 1.2;
  font-weight: 800;
}

.identity-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.identity-meta span,
.role-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-height: 28px;
  padding: 5px 10px;
  border-radius: 6px;
  background: rgba(255, 255, 255, 0.1);
  color: rgba(255, 255, 255, 0.82);
  font-size: 12px;
  font-weight: 600;
}

.role-pill.creator { color: #fef3c7; }
.role-pill.consumer { color: #ccfbf1; }
.role-pill.admin { color: #bfdbfe; }

.identity-status {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 12px;
  flex-shrink: 0;
}

.did-status {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  border-radius: 6px;
  background: rgba(255, 255, 255, 0.1);
  font-size: 12px;
  font-weight: 700;
}

.did-status.active { color: #a7f3d0; }
.did-status.pending { color: #fde68a; }

.status-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: currentColor;
}

.copy-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  min-height: 36px;
  padding: 0 14px;
  border: 1px solid rgba(255, 255, 255, 0.22);
  border-radius: 6px;
  background: rgba(255, 255, 255, 0.1);
  color: #fff;
  font-size: 13px;
  font-weight: 700;
  cursor: pointer;
  transition: all var(--transition-base);
}

.copy-btn:hover {
  background: rgba(255, 255, 255, 0.18);
  transform: translateY(-1px);
}

.metrics-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
  margin: 18px 0;
}

.metric-card {
  display: flex;
  align-items: center;
  gap: 14px;
  min-height: 94px;
  padding: 18px;
  border-radius: 8px;
  border: 1px solid var(--border-light);
  background: #fff;
  box-shadow: var(--shadow-sm);
}

.metric-icon {
  width: 42px;
  height: 42px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 20px;
}

.metric-icon.blue { background: rgba(59, 130, 246, 0.1); color: #2563eb; }
.metric-icon.green { background: rgba(0, 184, 148, 0.1); color: #059669; }
.metric-icon.amber { background: rgba(245, 158, 11, 0.12); color: #b45309; }
.metric-icon.cyan { background: rgba(6, 182, 212, 0.12); color: #0891b2; }

.metric-body {
  min-width: 0;
}

.metric-value {
  display: block;
  color: var(--text-primary);
  font-size: 24px;
  font-weight: 800;
  line-height: 1.1;
  font-variant-numeric: tabular-nums;
}

.metric-label {
  display: block;
  margin-top: 5px;
  color: var(--text-tertiary);
  font-size: 12px;
  font-weight: 600;
}

.profile-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 360px;
  gap: 18px;
}

.info-panel,
.identity-panel {
  border-radius: 8px;
  border: 1px solid var(--border-light);
  background: #fff;
  box-shadow: var(--shadow-sm);
}

.info-panel {
  padding: 24px;
}

.identity-panel {
  padding: 22px;
}

.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding-bottom: 18px;
  border-bottom: 1px solid var(--border-light);
}

.panel-head.compact {
  padding-bottom: 16px;
}

.panel-head h2 {
  margin: 0;
  color: var(--text-primary);
  font-size: 18px;
  font-weight: 800;
}

.panel-head p {
  margin-top: 4px;
  color: var(--text-tertiary);
  font-size: 12px;
}

.panel-badge,
.chain-chip {
  display: inline-flex;
  align-items: center;
  min-height: 26px;
  padding: 0 10px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 700;
  white-space: nowrap;
}

.panel-badge {
  background: rgba(26, 31, 54, 0.08);
  color: var(--primary-color);
}

.chain-chip.active {
  background: rgba(0, 184, 148, 0.1);
  color: #059669;
}

.chain-chip.pending {
  background: rgba(245, 158, 11, 0.12);
  color: #b45309;
}

.info-list {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
  padding-top: 18px;
}

.info-row {
  display: grid;
  grid-template-columns: 34px minmax(72px, auto) minmax(0, 1fr);
  align-items: center;
  gap: 10px;
  min-height: 52px;
  padding: 12px;
  border-radius: 8px;
  background: var(--bg-hover);
}

.row-icon {
  width: 34px;
  height: 34px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fff;
  color: var(--accent-color);
  border: 1px solid var(--border-light);
  font-size: 16px;
}

.row-label {
  color: var(--text-tertiary);
  font-size: 12px;
  font-weight: 700;
  white-space: nowrap;
}

.row-value {
  min-width: 0;
  color: var(--text-primary);
  font-size: 13px;
  font-weight: 700;
  text-align: right;
  overflow-wrap: anywhere;
}

.did-box {
  margin-top: 18px;
  padding: 14px;
  border-radius: 8px;
  background: #0f172a;
  color: #dbeafe;
}

.did-box span {
  display: block;
  margin-bottom: 8px;
  color: #93c5fd;
  font-size: 11px;
  font-weight: 800;
}

.did-box code {
  display: block;
  color: #ecfeff;
  font-family: 'SF Mono', 'Consolas', monospace;
  font-size: 12px;
  line-height: 1.6;
  word-break: break-all;
}

.did-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  min-height: 128px;
  margin-top: 18px;
  border-radius: 8px;
  background: var(--bg-hover);
  color: var(--text-tertiary);
  font-size: 13px;
  font-weight: 700;
}

.did-empty .el-icon {
  font-size: 28px;
}

.chain-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 16px;
}

.chain-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  min-height: 40px;
  padding: 10px 12px;
  border-radius: 8px;
  background: var(--bg-hover);
  color: var(--text-secondary);
  font-size: 12px;
  font-weight: 700;
}

.chain-row strong {
  color: var(--text-primary);
  font-size: 13px;
  font-variant-numeric: tabular-nums;
  text-align: right;
}

@media (max-width: 1024px) {
  .metrics-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .profile-grid { grid-template-columns: 1fr; }
}

@media (max-width: 720px) {
  .identity-band {
    align-items: flex-start;
    flex-direction: column;
    padding: 22px;
  }

  .identity-main {
    align-items: flex-start;
    flex-direction: column;
  }

  .identity-copy h1 {
    font-size: 24px;
  }

  .identity-status {
    width: 100%;
    align-items: flex-start;
  }

  .metrics-grid,
  .info-list {
    grid-template-columns: 1fr;
  }

  .info-panel,
  .identity-panel {
    padding: 18px;
  }

  .info-row {
    grid-template-columns: 34px minmax(64px, auto) minmax(0, 1fr);
  }
}
</style>
