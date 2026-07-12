<template>
  <div class="page-shell">
    <div class="page-head">
      <div>
        <div class="page-kicker">License</div>
        <div class="page-title-row">
          <h1 class="page-title">授权管理</h1>
          <span class="status-pill good" v-if="activeCount > 0">
            <span class="status-dot"></span>
            {{ activeCount }} 条生效
          </span>
        </div>
        <p class="page-desc">查看平台授权协议、授权双方、授权类型、有效期和链上交易记录。</p>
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
          <div class="toolbar-title">授权记录</div>
          <div class="toolbar-sub">按授权状态、类型、作品 ID 或交易哈希筛选当前页记录</div>
        </div>
        <div class="toolbar-controls">
          <el-input v-model="keyword" clearable placeholder="搜索作品/用户/Hash" style="width: 230px">
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-select v-model="typeFilter" placeholder="类型" style="width: 124px">
            <el-option label="全部类型" value="all" />
            <el-option label="独占" :value="1" />
            <el-option label="非独占" :value="2" />
            <el-option label="按次" :value="3" />
            <el-option label="按期" :value="4" />
          </el-select>
          <el-select v-model="statusFilter" placeholder="状态" style="width: 124px">
            <el-option label="全部状态" value="all" />
            <el-option label="待审批" :value="0" />
            <el-option label="生效中" :value="1" />
            <el-option label="已过期" :value="2" />
            <el-option label="已撤销" :value="3" />
          </el-select>
        </div>
      </div>

      <div class="table-wrap">
        <el-table :data="filteredList" v-loading="loading" stripe row-key="id" empty-text="暂无授权记录">
          <el-table-column prop="id" label="ID" width="72" />
          <el-table-column label="授权对象" min-width="150">
            <template #default="{ row }">
              <div class="cell-main">作品 #{{ row.workId || '-' }}</div>
              <div class="cell-sub">授权方 #{{ row.licensorId || '-' }} → 被授权方 #{{ row.licenseeId || '-' }}</div>
            </template>
          </el-table-column>
          <el-table-column label="授权类型" width="116">
            <template #default="{ row }">
              <span class="status-pill" :class="licenseTypeMeta(row.licenseType).className">
                <span class="status-dot"></span>
                {{ licenseTypeMeta(row.licenseType).label }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="价格" width="120">
            <template #default="{ row }">
              <span class="price">{{ formatMoney(row.price) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="有效期" min-width="178">
            <template #default="{ row }">
              <div class="cell-main">{{ formatDateOnly(row.startDate) }}</div>
              <div class="cell-sub">至 {{ formatDateOnly(row.endDate) }}</div>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="112">
            <template #default="{ row }">
              <span class="status-pill" :class="statusMeta(row.status).className">
                <span class="status-dot"></span>
                {{ statusMeta(row.status).label }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="链上 Hash" min-width="210" show-overflow-tooltip>
            <template #default="{ row }">
              <code v-if="row.txHash" class="hash-cell" :title="row.txHash">{{ shortHash(row.txHash, 10, 8) }}</code>
              <span v-else class="muted">暂无交易哈希</span>
            </template>
          </el-table-column>
          <el-table-column label="创建时间" width="168">
            <template #default="{ row }">{{ formatDate(row.createdAt) }}</template>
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
import { fetchAllLicenses } from '@/api/admin'
import { formatDate, formatDateOnly, formatMoney, matchKeyword, shortHash } from '@/utils/format'

const list = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const keyword = ref('')
const typeFilter = ref<number | 'all'>('all')
const statusFilter = ref<number | 'all'>('all')

const activeCount = computed(() => list.value.filter((item) => item.status === 1).length)
const pendingCount = computed(() => list.value.filter((item) => item.status === 0).length)
const txCount = computed(() => list.value.filter((item) => !!item.txHash).length)
const totalAmount = computed(() => list.value.reduce((sum, item) => sum + Number(item.price || 0), 0))

const metrics = computed(() => [
  { label: '授权总数', value: total.value, note: '平台全部记录', icon: 'Key', color: 'blue' },
  { label: '生效中', value: activeCount.value, note: '当前页有效授权', icon: 'CircleCheck', color: 'green' },
  { label: '待审批', value: pendingCount.value, note: '当前页需确认', icon: 'Clock', color: 'amber' },
  { label: '当前页金额', value: formatMoney(totalAmount.value), note: `${txCount.value} 条含交易哈希`, icon: 'Money', color: 'purple' },
])

const filteredList = computed(() => {
  return list.value.filter((item) => {
    const typeMatched = typeFilter.value === 'all' || item.licenseType === typeFilter.value
    const statusMatched = statusFilter.value === 'all' || item.status === statusFilter.value
    return typeMatched && statusMatched && matchKeyword(item, keyword.value, [
      'id',
      'workId',
      'licensorId',
      'licenseeId',
      'txHash',
    ])
  })
})

async function loadData() {
  loading.value = true
  try {
    const res = await fetchAllLicenses({ page: page.value, size: size.value })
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

function licenseTypeMeta(type: number) {
  const map: Record<number, { label: string; className: string }> = {
    1: { label: '独占', className: 'warn' },
    2: { label: '非独占', className: 'info' },
    3: { label: '按次', className: 'purple' },
    4: { label: '按期', className: 'good' },
  }
  return map[type] || { label: '未知', className: 'neutral' }
}

function statusMeta(status: number) {
  const map: Record<number, { label: string; className: string }> = {
    0: { label: '待审批', className: 'warn' },
    1: { label: '生效中', className: 'good' },
    2: { label: '已过期', className: 'neutral' },
    3: { label: '已撤销', className: 'bad' },
  }
  return map[status] || { label: '未知', className: 'neutral' }
}

onMounted(loadData)
</script>
