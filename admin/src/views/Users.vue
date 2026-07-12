<template>
  <div class="page-shell">
    <div class="page-head">
      <div>
        <div class="page-kicker">Identity</div>
        <div class="page-title-row">
          <h1 class="page-title">用户管理</h1>
          <span class="status-pill good">
            <span class="status-dot"></span>
            {{ activeCount }} 个启用账号
          </span>
        </div>
        <p class="page-desc">查看平台用户、角色分布、DID 绑定情况，并对异常账号进行启用或禁用。</p>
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
          <div class="toolbar-title">用户列表</div>
          <div class="toolbar-sub">支持按用户名、昵称、DID 与状态筛选当前页数据</div>
        </div>
        <div class="toolbar-controls">
          <el-input v-model="keyword" clearable placeholder="搜索用户/昵称/DID" style="width: 230px">
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-select v-model="roleFilter" placeholder="角色" style="width: 122px">
            <el-option label="全部角色" value="all" />
            <el-option label="创作者" :value="0" />
            <el-option label="使用者" :value="1" />
            <el-option label="管理员" :value="2" />
          </el-select>
          <el-select v-model="statusFilter" placeholder="状态" style="width: 122px">
            <el-option label="全部状态" value="all" />
            <el-option label="启用" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
        </div>
      </div>

      <div class="table-wrap">
        <el-table :data="filteredList" v-loading="loading" stripe row-key="id" empty-text="暂无用户数据">
          <el-table-column prop="id" label="ID" width="72" />
          <el-table-column label="用户" min-width="180">
            <template #default="{ row }">
              <div class="user-cell">
                <div class="user-avatar">{{ avatar(row) }}</div>
                <div>
                  <div class="cell-main">{{ row.nickname || row.username }}</div>
                  <div class="cell-sub">@{{ row.username }}</div>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="角色" width="118">
            <template #default="{ row }">
              <span class="status-pill" :class="roleMeta(row.role).className">
                <span class="status-dot"></span>
                {{ roleMeta(row.role).label }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="DID 标识" min-width="260" show-overflow-tooltip>
            <template #default="{ row }">
              <code v-if="row.did" class="hash-cell" :title="row.did">{{ row.did }}</code>
              <span v-else class="muted">未生成 DID</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="110">
            <template #default="{ row }">
              <span class="status-pill" :class="row.status === 1 ? 'good' : 'bad'">
                <span class="status-dot"></span>
                {{ row.status === 1 ? '启用' : '禁用' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="注册时间" width="168">
            <template #default="{ row }">{{ formatDate(row.createdAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="148" fixed="right">
            <template #default="{ row }">
              <el-tooltip v-if="row.role === 2" content="管理员账号不可在此处禁用" placement="top">
                <span>
                  <el-button size="small" disabled>锁定</el-button>
                </span>
              </el-tooltip>
              <el-button
                v-else
                size="small"
                :type="row.status === 1 ? 'danger' : 'success'"
                @click="handleToggle(row)"
              >
                {{ row.status === 1 ? '禁用' : '启用' }}
              </el-button>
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
import { fetchUsers, toggleUser } from '@/api/admin'
import { formatDate, matchKeyword } from '@/utils/format'

const list = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const keyword = ref('')
const roleFilter = ref<number | 'all'>('all')
const statusFilter = ref<number | 'all'>('all')

const activeCount = computed(() => list.value.filter((item) => item.status === 1).length)
const didCount = computed(() => list.value.filter((item) => !!item.did).length)
const creatorCount = computed(() => list.value.filter((item) => item.role === 0).length)
const adminCount = computed(() => list.value.filter((item) => item.role === 2).length)

const metrics = computed(() => [
  { label: '用户总数', value: total.value, note: '平台全部账号', icon: 'User', color: 'blue' },
  { label: '创作者', value: creatorCount.value, note: '当前页角色分布', icon: 'EditPen', color: 'green' },
  { label: '已绑定 DID', value: didCount.value, note: '当前页身份标识', icon: 'Connection', color: 'purple' },
  { label: '管理员', value: adminCount.value, note: '高权限账号', icon: 'Avatar', color: 'amber' },
])

const filteredList = computed(() => {
  return list.value.filter((item) => {
    const roleMatched = roleFilter.value === 'all' || item.role === roleFilter.value
    const statusMatched = statusFilter.value === 'all' || item.status === statusFilter.value
    return roleMatched && statusMatched && matchKeyword(item, keyword.value, ['username', 'nickname', 'did', 'id'])
  })
})

async function loadData() {
  loading.value = true
  try {
    const res = await fetchUsers({ page: page.value, size: size.value })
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

function roleMeta(role: number) {
  const map: Record<number, { label: string; className: string }> = {
    0: { label: '创作者', className: 'good' },
    1: { label: '使用者', className: 'info' },
    2: { label: '管理员', className: 'warn' },
  }
  return map[role] || { label: '未知', className: 'neutral' }
}

function avatar(row: any) {
  return String(row.nickname || row.username || 'U').charAt(0).toUpperCase()
}

async function handleToggle(row: any) {
  const action = row.status === 1 ? '禁用' : '启用'
  try {
    await ElMessageBox.confirm(`确定要${action}用户「${row.username}」吗？`, '账号状态确认', {
      type: 'warning',
      confirmButtonText: `确认${action}`,
      cancelButtonText: '取消',
    })
  } catch {
    return
  }

  await toggleUser(row.id)
  ElMessage.success(`${action}成功`)
  loadData()
}

onMounted(loadData)
</script>

<style scoped>
.user-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.user-avatar {
  width: 34px;
  height: 34px;
  border-radius: 8px;
  background: #eef4ff;
  color: var(--info-color);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-weight: 760;
  flex-shrink: 0;
}
</style>
