<template>
  <div class="page-shell">
    <div class="page-head">
      <div>
        <div class="page-kicker">Copyright</div>
        <div class="page-title-row">
          <h1 class="page-title">作品审核</h1>
          <span class="status-pill warn" v-if="pendingCount > 0">
            <span class="status-dot"></span>
            {{ pendingCount }} 件待确权
          </span>
        </div>
        <p class="page-desc">审核数字作品登记申请，查看文件指纹、存证状态与授权价格信息。</p>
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
          <div class="toolbar-title">作品列表</div>
          <div class="toolbar-sub">按标题、文件哈希、类型和确权状态筛选当前页数据</div>
        </div>
        <div class="toolbar-controls">
          <el-input v-model="keyword" clearable placeholder="搜索标题/哈希/CID" style="width: 240px">
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-select v-model="typeFilter" placeholder="类型" style="width: 116px">
            <el-option label="全部类型" value="all" />
            <el-option label="图片" :value="1" />
            <el-option label="音频" :value="2" />
            <el-option label="视频" :value="3" />
          </el-select>
          <el-select v-model="statusFilter" placeholder="状态" style="width: 126px">
            <el-option label="全部状态" value="all" />
            <el-option label="待确权" :value="0" />
            <el-option label="已确权" :value="1" />
            <el-option label="已下架" :value="2" />
            <el-option label="链上失败" :value="-1" />
          </el-select>
        </div>
      </div>

      <div class="table-wrap">
        <el-table :data="filteredList" v-loading="loading" stripe row-key="id" empty-text="暂无作品数据">
          <el-table-column prop="id" label="ID" width="72" />
          <el-table-column label="作品" min-width="210" show-overflow-tooltip>
            <template #default="{ row }">
              <div class="cell-main">{{ row.title || '未命名作品' }}</div>
              <div class="cell-sub">作者 #{{ row.userId || '-' }} · {{ formatFileSize(row.fileSize) }}</div>
            </template>
          </el-table-column>
          <el-table-column label="类型" width="96">
            <template #default="{ row }">
              <span class="status-pill" :class="typeMeta(row.workType).className">
                <span class="status-dot"></span>
                {{ typeMeta(row.workType).label }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="文件哈希" min-width="220" show-overflow-tooltip>
            <template #default="{ row }">
              <code v-if="row.fileHash" class="hash-cell" :title="row.fileHash">{{ shortHash(row.fileHash, 12, 8) }}</code>
              <span v-else class="muted">未生成</span>
            </template>
          </el-table-column>
          <el-table-column label="链上记录" min-width="180" show-overflow-tooltip>
            <template #default="{ row }">
              <code v-if="row.txHash" class="hash-cell" :title="row.txHash">{{ shortHash(row.txHash, 10, 8) }}</code>
              <span v-else class="muted">暂无交易哈希</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="116">
            <template #default="{ row }">
              <span class="status-pill" :class="statusMeta(row.status).className">
                <span class="status-dot"></span>
                {{ statusMeta(row.status).label }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="提交时间" width="168">
            <template #default="{ row }">{{ formatDate(row.createdAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="156" fixed="right">
            <template #default="{ row }">
              <el-button v-if="row.status === 0 || row.status === -1" size="small" type="success" @click="handleApprove(row)">
                审核确权
              </el-button>
              <el-button v-else-if="row.status === 1" size="small" type="danger" @click="handleRemove(row)">
                下架
              </el-button>
              <span v-else class="empty-action">已下架</span>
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
import { approveWork, fetchAllWorks, removeWork } from '@/api/admin'
import { formatDate, matchKeyword, shortHash } from '@/utils/format'

const list = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const keyword = ref('')
const typeFilter = ref<number | 'all'>('all')
const statusFilter = ref<number | 'all'>('all')

const pendingCount = computed(() => list.value.filter((item) => item.status === 0 || item.status === -1).length)
const confirmedCount = computed(() => list.value.filter((item) => item.status === 1).length)
const chainedCount = computed(() => list.value.filter((item) => !!item.txHash).length)

const metrics = computed(() => [
  { label: '作品总数', value: total.value, note: '平台全部作品', icon: 'Document', color: 'blue' },
  { label: '待确权', value: pendingCount.value, note: '当前页需审核', icon: 'Clock', color: 'amber' },
  { label: '已确权', value: confirmedCount.value, note: '当前页有效作品', icon: 'CircleCheck', color: 'green' },
  { label: '有链上记录', value: chainedCount.value, note: '当前页交易哈希', icon: 'Link', color: 'purple' },
])

const filteredList = computed(() => {
  return list.value.filter((item) => {
    const typeMatched = typeFilter.value === 'all' || item.workType === typeFilter.value
    const statusMatched = statusFilter.value === 'all' || item.status === statusFilter.value
    return typeMatched && statusMatched && matchKeyword(item, keyword.value, ['title', 'fileHash', 'ipfsCid', 'txHash', 'id'])
  })
})

async function loadData() {
  loading.value = true
  try {
    const res = await fetchAllWorks({ page: page.value, size: size.value })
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

function typeMeta(type: number) {
  const map: Record<number, { label: string; className: string }> = {
    1: { label: '图片', className: 'info' },
    2: { label: '音频', className: 'good' },
    3: { label: '视频', className: 'warn' },
  }
  return map[Number(type)] || { label: '未知', className: 'neutral' }
}

function statusMeta(status: number) {
  const map: Record<number, { label: string; className: string }> = {
    0: { label: '待确权', className: 'warn' },
    1: { label: '已确权', className: 'good' },
    2: { label: '已下架', className: 'neutral' },
    [-1]: { label: '链上失败', className: 'bad' },
  }
  return map[status] || { label: '未知', className: 'neutral' }
}

function formatFileSize(value?: number | null) {
  const size = Number(value || 0)
  if (!size) return '未知大小'
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / 1024 / 1024).toFixed(1)} MB`
}

async function handleApprove(row: any) {
  try {
    await ElMessageBox.confirm(`确认审核通过作品「${row.title || row.id}」并更新确权状态？`, '审核确认', {
      type: 'success',
      confirmButtonText: '确认确权',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }

  await approveWork(row.id)
  ElMessage.success('审核完成，作品状态已更新')
  loadData()
}

async function handleRemove(row: any) {
  try {
    await ElMessageBox.confirm(`下架作品「${row.title || row.id}」后将不再公开展示，确认操作？`, '下架确认', {
      type: 'warning',
      confirmButtonText: '确认下架',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }

  await removeWork(row.id)
  ElMessage.success('作品已下架')
  loadData()
}

onMounted(loadData)
</script>
