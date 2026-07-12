<template>
  <div class="page-shell" ref="pageRoot">
    <div class="page-head">
      <div>
        <div class="page-kicker">Transfer</div>
        <div class="page-title-row">
          <h1 class="page-title">转让管理</h1>
          <span class="status-pill good" v-if="completedCount > 0">
            <span class="status-dot"></span>
            {{ completedCount }} 条完成
          </span>
        </div>
        <p class="page-desc">查看版权转让订单、买卖双方、支付状态、转让状态和链上交易凭证。</p>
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
          <div class="toolbar-title">转让记录</div>
          <div class="toolbar-sub">按作品、买卖双方、支付状态和转让状态筛选当前页记录</div>
        </div>
        <div class="toolbar-controls">
          <el-input v-model="keyword" clearable placeholder="搜索作品/用户/订单/Hash" style="width: 240px">
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-select v-model="payFilter" placeholder="支付" style="width: 124px">
            <el-option label="全部支付" value="all" />
            <el-option label="未支付" :value="0" />
            <el-option label="已支付" :value="1" />
            <el-option label="已退款" :value="2" />
          </el-select>
          <el-select v-model="statusFilter" placeholder="状态" style="width: 126px">
            <el-option label="全部状态" value="all" />
            <el-option label="待支付" :value="0" />
            <el-option label="待确认" :value="1" />
            <el-option label="已完成" :value="2" />
            <el-option label="已取消" :value="3" />
          </el-select>
        </div>
      </div>

      <div class="table-wrap">
        <el-table :data="filteredList" v-loading="loading" stripe row-key="id" empty-text="暂无转让记录">
          <el-table-column prop="id" label="ID" width="72" />
          <el-table-column label="转让对象" min-width="300">
            <template #default="{ row }">
              <div class="transfer-object">
                <div class="cell-main">{{ row.workTitle || `作品 #${row.workId || '-'}` }}</div>
                <div class="party-route">
                  <div class="party-card seller">
                    <span>卖方</span>
                    <strong>{{ displayUserName(row, 'seller') }}</strong>
                    <em>UID {{ row.sellerId || '-' }}</em>
                  </div>
                  <span class="party-arrow">→</span>
                  <div class="party-card buyer">
                    <span>买方</span>
                    <strong>{{ displayUserName(row, 'buyer') }}</strong>
                    <em>UID {{ row.buyerId || '-' }}</em>
                  </div>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="转让价格" width="126">
            <template #default="{ row }">
              <span class="price">{{ formatMoney(row.price) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="支付状态" width="112">
            <template #default="{ row }">
              <span class="status-pill" :class="payMeta(row.payStatus).className">
                <span class="status-dot"></span>
                {{ payMeta(row.payStatus).label }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="转让状态" width="118">
            <template #default="{ row }">
              <span class="status-pill" :class="statusMeta(row.status).className">
                <span class="status-dot"></span>
                {{ statusMeta(row.status).label }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="订单号" min-width="190" show-overflow-tooltip>
            <template #default="{ row }">
              <code v-if="row.payOrderNo" class="hash-cell" :title="row.payOrderNo">{{ shortHash(row.payOrderNo, 12, 8) }}</code>
              <span v-else class="muted">暂无订单</span>
            </template>
          </el-table-column>
          <el-table-column label="链上 Hash" min-width="210" show-overflow-tooltip>
            <template #default="{ row }">
              <code v-if="row.txHash" class="hash-cell" :title="row.txHash">{{ shortHash(row.txHash, 10, 8) }}</code>
              <span v-else class="muted">暂无交易哈希</span>
            </template>
          </el-table-column>
          <el-table-column label="发起时间" width="168">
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
import { computed, onMounted, ref, watch } from 'vue'
import { fetchAllTransfers } from '@/api/admin'
import { formatDate, formatMoney, matchKeyword, shortHash } from '@/utils/format'
import { usePageIntro, useScopedListMotion } from '@/composables/usePageMotion'

const pageRoot = ref<HTMLElement | null>(null)
const list = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const keyword = ref('')
const payFilter = ref<number | 'all'>('all')
const statusFilter = ref<number | 'all'>('all')
const animateRows = useScopedListMotion(pageRoot)

usePageIntro(pageRoot)

const paidCount = computed(() => list.value.filter((item) => item.payStatus === 1).length)
const completedCount = computed(() => list.value.filter((item) => item.status === 2).length)
const pendingCount = computed(() => list.value.filter((item) => item.status === 0 || item.status === 1).length)
const totalAmount = computed(() => list.value.reduce((sum, item) => sum + Number(item.price || 0), 0))

const metrics = computed(() => [
  { label: '转让总数', value: total.value, note: '平台全部记录', icon: 'Switch', color: 'blue' },
  { label: '已支付', value: paidCount.value, note: '当前页付款订单', icon: 'CircleCheck', color: 'green' },
  { label: '待跟进', value: pendingCount.value, note: '当前页待确认', icon: 'Clock', color: 'amber' },
  { label: '当前页金额', value: formatMoney(totalAmount.value), note: '按当前分页统计', icon: 'Money', color: 'purple' },
])

const filteredList = computed(() => {
  return list.value.filter((item) => {
    const payMatched = payFilter.value === 'all' || item.payStatus === payFilter.value
    const statusMatched = statusFilter.value === 'all' || item.status === statusFilter.value
    return payMatched && statusMatched && matchKeyword(item, keyword.value, [
      'id',
      'workId',
      'sellerId',
      'buyerId',
      'sellerName',
      'buyerName',
      'fromUserName',
      'toUserName',
      'workTitle',
      'payOrderNo',
      'txHash',
    ])
  })
})

async function loadData() {
  loading.value = true
  try {
    const res = await fetchAllTransfers({ page: page.value, size: size.value })
    list.value = (res.data.records || []).map(normalizeTransfer)
    total.value = res.data.total || 0
    await animateRows('.el-table__body-wrapper tbody tr')
  } finally {
    loading.value = false
  }
}

function normalizeTransfer(item: any) {
  return {
    ...item,
    sellerId: item.sellerId ?? item.fromUserId,
    buyerId: item.buyerId ?? item.toUserId,
    sellerName: item.sellerName ?? item.fromUserName,
    buyerName: item.buyerName ?? item.toUserName,
    createdAt: item.createdAt ?? item.createTime,
  }
}

function displayUserName(item: any, role: 'seller' | 'buyer') {
  const name = role === 'seller'
    ? item.sellerName || item.fromUserName
    : item.buyerName || item.toUserName
  return name || '未知用户'
}

function handleSizeChange() {
  page.value = 1
  loadData()
}

function payMeta(status: number) {
  const map: Record<number, { label: string; className: string }> = {
    0: { label: '未支付', className: 'warn' },
    1: { label: '已支付', className: 'good' },
    2: { label: '已退款', className: 'neutral' },
  }
  return map[status] || { label: '未知', className: 'neutral' }
}

function statusMeta(status: number) {
  const map: Record<number, { label: string; className: string }> = {
    0: { label: '待支付', className: 'warn' },
    1: { label: '待确认', className: 'info' },
    2: { label: '已完成', className: 'good' },
    3: { label: '已取消', className: 'bad' },
  }
  return map[status] || { label: '未知', className: 'neutral' }
}

onMounted(loadData)

watch([payFilter, statusFilter, keyword], () => {
  animateRows('.el-table__body-wrapper tbody tr')
})
</script>

<style scoped>
.transfer-object {
  min-width: 0;
}

.party-route {
  display: grid;
  grid-template-columns: minmax(104px, 1fr) auto minmax(104px, 1fr);
  align-items: center;
  gap: 8px;
  margin-top: 8px;
  max-width: 100%;
}

.party-card {
  min-width: 0;
  padding: 7px 9px;
  border: 1px solid var(--border-light);
  border-radius: 8px;
  background: #f8fafc;
  display: grid;
  gap: 2px;
}

.party-card.seller {
  background: #fff8eb;
  border-color: #ffe3ae;
}

.party-card.buyer {
  background: #eff6ff;
  border-color: #cfe0ff;
}

.party-card span,
.party-card em {
  color: var(--text-tertiary);
  font-size: 11px;
  line-height: 1.25;
  font-style: normal;
}

.party-card strong {
  color: var(--text-primary);
  font-size: 12px;
  font-weight: 760;
  line-height: 1.35;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.party-arrow {
  color: var(--text-tertiary);
  font-weight: 700;
}

@media (max-width: 860px) {
  .party-route {
    grid-template-columns: 1fr;
  }

  .party-arrow {
    display: none;
  }
}
</style>
