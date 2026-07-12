<template>
  <div class="page-shell">
    <div class="page-head">
      <div>
        <div class="page-kicker">Governance</div>
        <div class="page-title-row">
          <h1 class="page-title">侵权处理</h1>
          <span class="status-pill warn" v-if="pendingCount > 0">
            <span class="status-dot"></span>
            {{ pendingCount }} 条待处理
          </span>
        </div>
        <p class="page-desc">集中审查侵权举报、相似度比对结果与处理结论，形成清晰的版权治理记录。</p>
      </div>
      <div class="page-actions">
        <el-button :loading="loading" @click="loadData">
          <el-icon><Refresh /></el-icon>
          刷新
        </el-button>
      </div>
    </div>

    <div class="metric-grid">
      <div class="metric-card" v-for="item in metrics" :key="item.label">
        <div>
          <div class="metric-label">{{ item.label }}</div>
          <div class="metric-value">{{ item.value }}</div>
          <div class="metric-note">{{ item.note }}</div>
        </div>
        <div class="metric-icon" :class="item.color">
          <el-icon><component :is="item.icon" /></el-icon>
        </div>
      </div>
    </div>

    <div class="table-card">
      <div class="table-toolbar">
        <div>
          <div class="toolbar-title">举报列表</div>
          <div class="toolbar-sub">按状态、作品 ID、举报人或疑似哈希快速定位记录</div>
        </div>
        <div class="toolbar-controls">
          <el-input
            v-model="keyword"
            clearable
            placeholder="搜索作品/举报人/哈希"
            style="width: 240px"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-select v-model="statusFilter" placeholder="处理状态" style="width: 136px">
            <el-option label="全部状态" value="all" />
            <el-option label="待处理" :value="0" />
            <el-option label="已受理" :value="1" />
            <el-option label="侵权成立" :value="2" />
            <el-option label="已驳回" :value="3" />
          </el-select>
        </div>
      </div>

      <div class="table-wrap">
        <el-table :data="filteredList" v-loading="loading" stripe row-key="id" empty-text="暂无侵权举报">
          <el-table-column prop="id" label="ID" width="72" />
          <el-table-column label="举报对象" min-width="168">
            <template #default="{ row }">
              <div class="subject-stack">
                <el-popover
                  v-if="row.workId"
                  trigger="hover"
                  :visible="activePopover === workPopoverKey(row.id, row.workId)"
                  placement="right-start"
                  :width="320"
                  :teleported="true"
                  :popper-options="popoverOptions"
                  popper-class="info-card-popover"
                >
                  <template #reference>
                    <button
                      class="subject-link"
                      type="button"
                      @mouseenter="showWorkPopover(row.id, row.workId)"
                      @mouseleave="scheduleClosePopover"
                      @click.stop="showWorkPopover(row.id, row.workId)"
                    >
                      作品 #{{ row.workId }}
                    </button>
                  </template>
                  <div class="mini-card" @mouseenter="cancelClosePopover" @mouseleave="scheduleClosePopover">
                    <div class="mini-head">
                      <div class="mini-avatar work">作</div>
                      <div class="mini-title-wrap">
                        <div class="mini-title">{{ workCards[row.workId]?.title || `作品 #${row.workId}` }}</div>
                        <div class="mini-sub">原始被举报作品</div>
                      </div>
                    </div>
                    <div v-if="workLoading[row.workId]" class="mini-loading">正在加载作品信息...</div>
                    <template v-else>
                      <div v-if="workErrors[row.workId]" class="mini-error">{{ workErrors[row.workId] }}</div>
                      <div class="mini-grid" v-else>
                        <div class="mini-field">
                          <span>作品类型</span>
                          <strong>{{ typeMeta(workCards[row.workId]?.workType).label }}</strong>
                        </div>
                        <div class="mini-field">
                          <span>确权状态</span>
                          <strong>{{ workStatusLabel(workCards[row.workId]?.status) }}</strong>
                        </div>
                        <div class="mini-field">
                          <span>作者 ID</span>
                          <strong>#{{ workCards[row.workId]?.userId || '-' }}</strong>
                        </div>
                        <div class="mini-field">
                          <span>提交时间</span>
                          <strong>{{ formatDate(workCards[row.workId]?.createdAt) }}</strong>
                        </div>
                      </div>
                      <div class="mini-line">
                        <span>文件哈希</span>
                        <code>{{ shortHash(workCards[row.workId]?.fileHash, 12, 8) }}</code>
                      </div>
                      <div class="mini-line">
                        <span>链上 Hash</span>
                        <code>{{ shortHash(workCards[row.workId]?.txHash, 12, 8) }}</code>
                      </div>
                    </template>
                  </div>
                </el-popover>
                <span v-else class="subject-link disabled">作品 #-</span>

                <el-popover
                  v-if="row.reporterId"
                  trigger="hover"
                  :visible="activePopover === userPopoverKey(row.id, row.reporterId)"
                  placement="right-start"
                  :width="320"
                  :teleported="true"
                  :popper-options="popoverOptions"
                  popper-class="info-card-popover"
                >
                  <template #reference>
                    <button
                      class="subject-sub-link"
                      type="button"
                      @mouseenter="showUserPopover(row.id, row.reporterId)"
                      @mouseleave="scheduleClosePopover"
                      @click.stop="showUserPopover(row.id, row.reporterId)"
                    >
                      举报人 #{{ row.reporterId }}
                    </button>
                  </template>
                  <div class="mini-card" @mouseenter="cancelClosePopover" @mouseleave="scheduleClosePopover">
                    <div class="mini-head">
                      <div class="mini-avatar user">{{ userAvatar(userCards[row.reporterId]) }}</div>
                      <div class="mini-title-wrap">
                        <div class="mini-title">{{ userCards[row.reporterId]?.nickname || userCards[row.reporterId]?.username || `用户 #${row.reporterId}` }}</div>
                        <div class="mini-sub">举报提交人 · {{ userRoleLabel(userCards[row.reporterId]?.role) }}</div>
                      </div>
                    </div>
                    <div v-if="userLoading[row.reporterId]" class="mini-loading">正在加载用户信息...</div>
                    <template v-else>
                      <div v-if="userErrors[row.reporterId]" class="mini-error">{{ userErrors[row.reporterId] }}</div>
                      <div class="mini-grid" v-else>
                        <div class="mini-field">
                          <span>用户名</span>
                          <strong>@{{ userCards[row.reporterId]?.username || '-' }}</strong>
                        </div>
                        <div class="mini-field">
                          <span>已登记作品</span>
                          <strong>{{ userCards[row.reporterId]?.workCount ?? '-' }}</strong>
                        </div>
                        <div class="mini-field">
                          <span>已确权作品</span>
                          <strong>{{ userCards[row.reporterId]?.confirmedCount ?? '-' }}</strong>
                        </div>
                        <div class="mini-field">
                          <span>注册时间</span>
                          <strong>{{ formatDate(userCards[row.reporterId]?.createdAt) }}</strong>
                        </div>
                      </div>
                      <div class="mini-line">
                        <span>DID</span>
                        <code>{{ userCards[row.reporterId]?.did || '未生成 DID' }}</code>
                      </div>
                    </template>
                  </div>
                </el-popover>
                <span v-else class="subject-sub-link disabled">举报人 #-</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="疑似文件哈希" min-width="260" show-overflow-tooltip>
            <template #default="{ row }">
              <code class="hash-cell" :title="row.suspectHash">{{ shortHash(row.suspectHash, 14, 8) }}</code>
            </template>
          </el-table-column>
          <el-table-column label="比对结果" width="138">
            <template #default="{ row }">
              <span class="status-pill" :class="matchClass(row.matchResult)">
                <span class="status-dot"></span>
                {{ matchLabel(row) }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="匹配作品" min-width="180" show-overflow-tooltip>
            <template #default="{ row }">
              <span v-if="row.matchedTitle" class="cell-main">{{ row.matchedTitle }}</span>
              <span v-else class="muted">未关联作品</span>
            </template>
          </el-table-column>
          <el-table-column label="处理状态" width="126">
            <template #default="{ row }">
              <span class="status-pill" :class="statusMeta(row.status).className">
                <span class="status-dot"></span>
                {{ statusMeta(row.status).label }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="举报时间" width="168">
            <template #default="{ row }">{{ formatDate(row.createdAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="224" fixed="right">
            <template #default="{ row }">
              <div class="action-row" v-if="row.status === 0">
                <el-button size="small" type="primary" @click="handleHandle(row, 1)">受理</el-button>
              </div>
              <div class="action-row" v-else-if="row.status === 1">
                <el-button size="small" type="success" @click="handleHandle(row, 2)">判定侵权</el-button>
                <el-button size="small" type="danger" @click="handleHandle(row, 3)">驳回</el-button>
              </div>
              <span v-else class="empty-action">已完成处理</span>
            </template>
          </el-table-column>
        </el-table>

        <div class="pagination-row">
          <el-pagination
            background
            layout="total, prev, pager, next, sizes"
            :total="total"
            v-model:current-page="page"
            v-model:page-size="size"
            :page-sizes="[10, 20, 50]"
            @current-change="loadData"
            @size-change="handleSizeChange"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { fetchInfringements, fetchUserCard, fetchWorkDetail, handleInfringement } from '@/api/admin'
import { formatDate, matchKeyword, shortHash } from '@/utils/format'

const list = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const keyword = ref('')
const statusFilter = ref<number | 'all'>('all')
const workCards = ref<Record<number, any>>({})
const userCards = ref<Record<number, any>>({})
const workLoading = ref<Record<number, boolean>>({})
const userLoading = ref<Record<number, boolean>>({})
const workErrors = ref<Record<number, string>>({})
const userErrors = ref<Record<number, string>>({})
const activePopover = ref('')
let closeTimer: ReturnType<typeof setTimeout> | undefined
const popoverOptions = {
  strategy: 'fixed' as const,
  modifiers: [
    { name: 'offset', options: { offset: [0, 10] } },
    { name: 'preventOverflow', options: { boundary: 'viewport', padding: 14 } },
    { name: 'flip', options: { fallbackPlacements: ['left-start', 'bottom-start', 'top-start'] } },
  ],
}

const pendingCount = computed(() => list.value.filter((item) => item.status === 0 || item.status === 1).length)
const matchedCount = computed(() => list.value.filter((item) => item.matchResult === 1).length)
const confirmedCount = computed(() => list.value.filter((item) => item.status === 2).length)

const metrics = computed(() => [
  { label: '举报总量', value: total.value, note: '平台全部记录', icon: 'Warning', color: 'red' },
  { label: '待处置', value: pendingCount.value, note: '当前页待跟进', icon: 'Clock', color: 'amber' },
  { label: '相似匹配', value: matchedCount.value, note: '当前页命中记录', icon: 'Aim', color: 'purple' },
  { label: '侵权成立', value: confirmedCount.value, note: '当前页判定完成', icon: 'CircleCheck', color: 'green' },
])

const filteredList = computed(() => {
  return list.value.filter((item) => {
    const statusMatched = statusFilter.value === 'all' || item.status === statusFilter.value
    return statusMatched && matchKeyword(item, keyword.value, ['id', 'workId', 'reporterId', 'suspectHash', 'matchedTitle'])
  })
})

async function loadData() {
  loading.value = true
  try {
    const res = await fetchInfringements({ page: page.value, size: size.value })
    list.value = res.data.records || []
    total.value = res.data.total || 0
  } finally {
    loading.value = false
  }
}

function handleSizeChange() {
  page.value = 1
  loadData()
}

function matchClass(result: number) {
  if (result === 1) return 'good'
  if (result === 2) return 'neutral'
  return 'info'
}

function matchLabel(row: any) {
  if (row.matchResult === 1) return `匹配 ${row.similarity ?? 100}%`
  if (row.matchResult === 2) return '未匹配'
  return '未比对'
}

function statusMeta(status: number) {
  const map: Record<number, { label: string; className: string }> = {
    0: { label: '待处理', className: 'warn' },
    1: { label: '已受理', className: 'info' },
    2: { label: '侵权成立', className: 'good' },
    3: { label: '已驳回', className: 'bad' },
  }
  return map[status] || { label: '未知', className: 'neutral' }
}

function typeMeta(type: number) {
  const map: Record<number, { label: string; className: string }> = {
    1: { label: '图片', className: 'info' },
    2: { label: '音频', className: 'good' },
    3: { label: '视频', className: 'warn' },
  }
  return map[Number(type)] || { label: '未知', className: 'neutral' }
}

function workStatusLabel(status: number) {
  const map: Record<number, string> = {
    0: '待确权',
    1: '已确权',
    2: '已下架',
    [-1]: '链上失败',
  }
  return map[status] || '未知'
}

function userRoleLabel(role: number) {
  const map: Record<number, string> = {
    0: '创作者',
    1: '使用者',
    2: '管理员',
  }
  return map[role] || '未知角色'
}

function userAvatar(user?: any) {
  return String(user?.nickname || user?.username || '用').charAt(0).toUpperCase()
}

function workPopoverKey(rowId: number, id: number) {
  return `work-${rowId}-${id}`
}

function userPopoverKey(rowId: number, id: number) {
  return `user-${rowId}-${id}`
}

function cancelClosePopover() {
  if (closeTimer) {
    clearTimeout(closeTimer)
    closeTimer = undefined
  }
}

function scheduleClosePopover() {
  cancelClosePopover()
  closeTimer = setTimeout(() => {
    activePopover.value = ''
  }, 220)
}

function showWorkPopover(rowId?: number, id?: number) {
  if (!id) return
  cancelClosePopover()
  activePopover.value = workPopoverKey(rowId || 0, id)
  ensureWorkCard(id)
}

function showUserPopover(rowId?: number, id?: number) {
  if (!id) return
  cancelClosePopover()
  activePopover.value = userPopoverKey(rowId || 0, id)
  ensureUserCard(id)
}

async function ensureWorkCard(id?: number) {
  if (!id || workCards.value[id] || workLoading.value[id]) return
  workErrors.value[id] = ''
  workLoading.value[id] = true
  try {
    const res = await fetchWorkDetail(id)
    workCards.value[id] = res.data || {}
  } catch {
    workErrors.value[id] = '作品详情加载失败'
  } finally {
    workLoading.value[id] = false
  }
}

async function ensureUserCard(id?: number) {
  if (!id || userCards.value[id] || userLoading.value[id]) return
  userErrors.value[id] = ''
  userLoading.value[id] = true
  try {
    const res = await fetchUserCard(id)
    userCards.value[id] = res.data || {}
  } catch {
    userErrors.value[id] = '用户详情加载失败'
  } finally {
    userLoading.value[id] = false
  }
}

const actionTextMap: Record<number, string> = {
  1: '受理该举报',
  2: '判定为侵权',
  3: '驳回该举报',
}

async function handleHandle(row: any, status: number) {
  try {
    await ElMessageBox.confirm(`确认对举报 #${row.id} ${actionTextMap[status]}？`, '处理确认', {
      type: 'warning',
      confirmButtonText: '确认处理',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }

  await handleInfringement(row.id, status)
  ElMessage.success('处理成功')
  loadData()
}

onMounted(loadData)
</script>

<style scoped>
.action-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.subject-stack {
  display: inline-flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 2px;
}

.subject-link,
.subject-sub-link {
  appearance: none;
  border: 0;
  background: transparent;
  padding: 0;
  text-align: left;
  cursor: pointer;
  line-height: 1.35;
}

.subject-link {
  color: var(--text-primary);
  font-size: 13px;
  font-weight: 760;
}

.subject-sub-link {
  color: var(--text-tertiary);
  font-size: 12px;
  font-weight: 600;
}

.subject-link:hover,
.subject-sub-link:hover {
  color: var(--info-color);
  text-decoration: underline;
  text-underline-offset: 3px;
}

.subject-link.disabled,
.subject-sub-link.disabled {
  cursor: default;
  text-decoration: none;
}

.mini-card {
  min-width: 0;
  max-width: 284px;
}

.mini-head {
  display: flex;
  align-items: center;
  gap: 10px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--border-light);
  margin-bottom: 12px;
}

.mini-avatar {
  width: 38px;
  height: 38px;
  border-radius: 8px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-weight: 760;
  flex-shrink: 0;
}

.mini-avatar.work {
  background: var(--primary-color);
}

.mini-avatar.user {
  background: var(--accent-color);
}

.mini-title-wrap {
  min-width: 0;
  flex: 1;
}

.mini-title {
  color: var(--text-primary);
  font-size: 14px;
  font-weight: 760;
  line-height: 1.35;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.mini-sub {
  color: var(--text-tertiary);
  font-size: 12px;
  margin-top: 2px;
}

.mini-loading,
.mini-error {
  color: var(--text-tertiary);
  font-size: 12px;
  padding: 8px 0;
}

.mini-error {
  color: var(--danger-color);
}

.mini-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px 12px;
}

.mini-field {
  min-width: 0;
}

.mini-field span,
.mini-line span {
  display: block;
  color: var(--text-tertiary);
  font-size: 11px;
  line-height: 1.4;
  margin-bottom: 3px;
}

.mini-field strong {
  color: var(--text-primary);
  display: block;
  font-size: 12px;
  font-weight: 700;
  line-height: 1.35;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.mini-line {
  margin-top: 10px;
}

.mini-line code {
  color: #334155;
  display: block;
  font-family: 'SF Mono', 'Cascadia Code', Consolas, monospace;
  font-size: 11px;
  line-height: 1.5;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

:global(.info-card-popover) {
  border-radius: 8px !important;
  box-shadow: var(--shadow-lg) !important;
  max-width: min(320px, calc(100vw - 28px));
  z-index: 3000 !important;
}
</style>
