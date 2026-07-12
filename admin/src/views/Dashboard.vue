<template>
  <div class="page-shell" ref="pageRoot">
    <div class="page-head">
      <div>
        <div class="page-kicker">Overview</div>
        <h1 class="page-title">仪表盘</h1>
        <p class="page-desc">{{ greeting }}，{{ displayName }}。今天是 {{ today }}，这里汇总平台关键业务状态。</p>
      </div>
      <div class="page-actions">
        <el-button :loading="loading" @click="loadData">
          <el-icon><Refresh /></el-icon>
          刷新数据
        </el-button>
      </div>
    </div>

    <div class="metric-grid">
      <div class="metric-card" v-for="item in stats" :key="item.label">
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

    <div class="dashboard-grid">
      <section class="panel">
        <div class="panel-head">
          <div>
            <div class="panel-title">待办事项</div>
            <div class="panel-sub">优先处理会影响平台流转的业务记录</div>
          </div>
        </div>

        <div class="todo-list">
          <button class="todo-item" type="button" @click="router.push('/works')">
            <span class="todo-icon amber"><el-icon><DocumentChecked /></el-icon></span>
            <span class="todo-copy">
              <span class="todo-title">待确权作品</span>
              <span class="todo-sub">审核作品登记与文件指纹</span>
            </span>
            <span class="todo-count">{{ counts.pendingWorks }}</span>
          </button>

          <button class="todo-item" type="button" @click="router.push('/infringements')">
            <span class="todo-icon red"><el-icon><Warning /></el-icon></span>
            <span class="todo-copy">
              <span class="todo-title">侵权举报</span>
              <span class="todo-sub">受理举报并给出治理结论</span>
            </span>
            <span class="todo-count">{{ counts.pendingInfringements }}</span>
          </button>

          <button class="todo-item" type="button" @click="router.push('/transfers')">
            <span class="todo-icon blue"><el-icon><Switch /></el-icon></span>
            <span class="todo-copy">
              <span class="todo-title">转让跟进</span>
              <span class="todo-sub">关注支付和所有权转移状态</span>
            </span>
            <span class="todo-count">{{ counts.pendingTransfers }}</span>
          </button>
        </div>
      </section>

      <section class="panel">
        <div class="panel-head">
          <div>
            <div class="panel-title">平台能力</div>
            <div class="panel-sub">管理后台覆盖的核心业务闭环</div>
          </div>
        </div>

        <div class="capability-list">
          <div class="capability-item" v-for="item in capabilities" :key="item.title">
            <span class="capability-icon" :class="item.color">
              <el-icon><component :is="item.icon" /></el-icon>
            </span>
            <div>
              <div class="capability-title">{{ item.title }}</div>
              <div class="capability-sub">{{ item.desc }}</div>
            </div>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { fetchAllLicenses, fetchAllTransfers, fetchAllWorks, fetchInfringements, fetchUsers } from '@/api/admin'
import { usePageIntro } from '@/composables/usePageMotion'

const router = useRouter()
const userStore = useUserStore()
const pageRoot = ref<HTMLElement | null>(null)
const loading = ref(false)

usePageIntro(pageRoot)

const today = new Date().toLocaleDateString('zh-CN', {
  year: 'numeric',
  month: 'long',
  day: 'numeric',
  weekday: 'long',
})

const greeting = computed(() => {
  const h = new Date().getHours()
  if (h < 6) return '夜深了'
  if (h < 12) return '早上好'
  if (h < 18) return '下午好'
  return '晚上好'
})

const displayName = computed(() => userStore.userInfo?.nickname || userStore.userInfo?.username || '管理员')

const counts = ref({
  users: 0,
  works: 0,
  licenses: 0,
  transfers: 0,
  pendingWorks: 0,
  pendingInfringements: 0,
  pendingTransfers: 0,
})

const stats = computed(() => [
  { label: '注册用户', value: counts.value.users, icon: 'User', color: 'blue', note: '平台账号总量' },
  { label: '作品总数', value: counts.value.works, icon: 'Document', color: 'green', note: '已登记作品记录' },
  { label: '授权记录', value: counts.value.licenses, icon: 'Key', color: 'purple', note: '授权业务总量' },
  { label: '转让记录', value: counts.value.transfers, icon: 'Switch', color: 'amber', note: '版权转让总量' },
])

const capabilities = [
  { title: '作品确权', desc: '登记作品、校验指纹、维护确权状态', icon: 'DocumentChecked', color: 'blue' },
  { title: '授权流转', desc: '管理授权价格、协议状态和交易记录', icon: 'Key', color: 'purple' },
  { title: '转让支付', desc: '跟踪转让订单、支付状态和完成状态', icon: 'Money', color: 'amber' },
  { title: '侵权治理', desc: '受理举报、查看相似度并形成处理结论', icon: 'Warning', color: 'red' },
]

async function loadData() {
  loading.value = true
  try {
    const [users, works, infringements, transfers, licenses] = await Promise.all([
      fetchUsers({ page: 1, size: 20 }),
      fetchAllWorks({ page: 1, size: 20 }),
      fetchInfringements({ page: 1, size: 20 }),
      fetchAllTransfers({ page: 1, size: 20 }),
      fetchAllLicenses({ page: 1, size: 20 }),
    ])

    const workRecords = works.data?.records || []
    const infringementRecords = infringements.data?.records || []
    const transferRecords = transfers.data?.records || []

    counts.value.users = users.data?.total || 0
    counts.value.works = works.data?.total || 0
    counts.value.licenses = licenses.data?.total || 0
    counts.value.transfers = transfers.data?.total || 0
    counts.value.pendingWorks = workRecords.filter((item: any) => item.status === 0 || item.status === -1).length
    counts.value.pendingInfringements = infringementRecords.filter((item: any) => item.status === 0 || item.status === 1).length
    counts.value.pendingTransfers = transferRecords.filter((item: any) => item.status === 0 || item.status === 1).length
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.dashboard-grid {
  display: grid;
  grid-template-columns: 1.45fr 1fr;
  gap: 16px;
}

.panel {
  background: var(--bg-card);
  border: 1px solid var(--border-color);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-xs);
  overflow: hidden;
}

.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 18px;
  border-bottom: 1px solid var(--border-light);
}

.panel-title {
  color: var(--text-primary);
  font-size: 15px;
  font-weight: 760;
}

.panel-sub {
  color: var(--text-tertiary);
  font-size: 12px;
  margin-top: 3px;
}

.todo-list,
.capability-list {
  padding: 8px;
}

.todo-item {
  width: 100%;
  border: 0;
  background: transparent;
  color: inherit;
  display: grid;
  grid-template-columns: 40px 1fr auto;
  align-items: center;
  gap: 12px;
  padding: 14px 12px;
  border-radius: 8px;
  text-align: left;
  cursor: pointer;
  transition: background 0.16s;
}

.todo-item:hover {
  background: var(--bg-hover);
}

.todo-icon,
.capability-icon {
  width: 38px;
  height: 38px;
  border-radius: 8px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
}

.todo-icon.amber,
.capability-icon.amber { color: #b45309; background: #fff5df; }
.todo-icon.red,
.capability-icon.red { color: var(--danger-color); background: #fff0f0; }
.todo-icon.blue,
.capability-icon.blue { color: var(--info-color); background: #eaf1ff; }
.capability-icon.purple { color: var(--purple-color); background: #f3edff; }

.todo-copy {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.todo-title,
.capability-title {
  color: var(--text-primary);
  font-size: 14px;
  font-weight: 700;
  line-height: 1.4;
}

.todo-sub,
.capability-sub {
  color: var(--text-tertiary);
  font-size: 12px;
  line-height: 1.5;
  margin-top: 2px;
}

.todo-count {
  color: var(--primary-color);
  font-size: 22px;
  font-weight: 760;
  font-variant-numeric: tabular-nums;
}

.capability-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 13px 12px;
  border-radius: 8px;
}

.capability-item + .capability-item {
  border-top: 1px solid var(--border-light);
}

@media (max-width: 1100px) {
  .dashboard-grid {
    grid-template-columns: 1fr;
  }
}
</style>
