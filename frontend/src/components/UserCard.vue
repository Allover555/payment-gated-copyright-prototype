<template>
  <el-popover
    :width="320"
    trigger="hover"
    placement="top-start"
    :show-after="200"
    :hide-after="120"
    :teleported="true"
    :popper-options="popperOptions"
    popper-class="user-card-popover"
    @show="onShow"
  >
    <template #reference>
      <slot />
    </template>

    <div class="user-card" v-loading="loading">
      <div class="card-header">
        <div class="avatar-wrap">
          <img v-if="info.avatar" :src="info.avatar" class="avatar" />
          <div v-else class="avatar-placeholder">{{ (info.nickname || info.username || '?')[0] }}</div>
        </div>
        <div class="header-info">
          <h3>{{ info.nickname || info.username || '-' }}</h3>
          <span class="role-tag" :class="'role-' + info.role">{{ roleLabel(info.role) }}</span>
        </div>
      </div>

      <div class="card-stats">
        <div class="stat-item">
          <span class="stat-val">{{ info.workCount ?? 0 }}</span>
          <span class="stat-lbl">作品</span>
        </div>
        <div class="stat-item">
          <span class="stat-val">{{ info.confirmedCount ?? 0 }}</span>
          <span class="stat-lbl">已确权</span>
        </div>
      </div>

      <div class="card-details">
        <div class="detail-row" v-if="info.did">
          <span class="detail-label">DID</span>
          <code class="detail-val did-val">{{ info.did }}</code>
        </div>
        <div class="detail-row">
          <span class="detail-label">注册时间</span>
          <span class="detail-val">{{ formatDate(info.createdAt) }}</span>
        </div>
        <div class="detail-row">
          <span class="detail-label">用户 ID</span>
          <span class="detail-val">#{{ info.id }}</span>
        </div>
      </div>

      <div class="card-footer">
        <router-link v-if="info.id" :to="'/profile/' + info.id" class="btn-view-profile">
          查看完整主页 →
        </router-link>
      </div>
    </div>
  </el-popover>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { getUserCard } from '@/api/user'

const props = defineProps<{ userId: number | null }>()

const loading = ref(false)
const info = ref<any>({})
const loadedId = ref<number | null>(null)
const popperOptions = {
  modifiers: [
    { name: 'offset', options: { offset: [0, 8] } },
    { name: 'preventOverflow', options: { boundary: 'viewport', padding: 12 } },
    { name: 'flip', options: { fallbackPlacements: ['bottom-start', 'right-start', 'left-start'] } },
  ],
}

// 悬停展开时懒加载；同一用户已加载过则直接复用缓存，失败时不缓存以便下次重试
async function onShow() {
  if (!props.userId || loadedId.value === props.userId) return
  loading.value = true
  info.value = {}
  try {
    const res: any = await getUserCard(props.userId)
    info.value = res.data || {}
    loadedId.value = props.userId
  } catch {
    info.value = { id: props.userId, username: '未知用户' }
  } finally {
    loading.value = false
  }
}

function roleLabel(r: number) {
  return r === 0 ? '创作者' : r === 1 ? '使用者' : r === 2 ? '管理员' : '未知'
}

function formatDate(d: string) {
  if (!d) return '-'
  return new Date(d).toLocaleDateString('zh-CN')
}
</script>

<style scoped>
.user-card { min-height: 150px; }

.card-header {
  display: flex; align-items: center; gap: 16px; margin-bottom: 18px;
}
.avatar-wrap { flex-shrink: 0; }
.avatar {
  width: 52px; height: 52px; border-radius: 14px; object-fit: cover;
  border: 2px solid rgba(99,102,241,0.15);
}
.avatar-placeholder {
  width: 52px; height: 52px; border-radius: 14px;
  background: linear-gradient(135deg, #6366f1, #8b5cf6);
  color: #fff; font-size: 20px; font-weight: 700;
  display: flex; align-items: center; justify-content: center;
}
.header-info h3 { font-size: 17px; font-weight: 700; color: var(--text-primary); margin-bottom: 4px; }
.role-tag {
  font-size: 11px; font-weight: 600; padding: 2px 10px; border-radius: 10px;
}
.role-0 { background: rgba(0,184,148,0.1); color: #059669; }
.role-1 { background: rgba(59,130,246,0.1); color: #2563eb; }
.role-2 { background: rgba(225,29,72,0.1); color: #e11d48; }

.card-stats {
  display: flex; gap: 16px; padding: 12px 18px;
  background: #f8fafc; border-radius: 12px; margin-bottom: 16px;
}
.stat-item { text-align: center; flex: 1; }
.stat-val { display: block; font-size: 19px; font-weight: 700; color: var(--text-primary); }
.stat-lbl { font-size: 12px; color: var(--text-tertiary); }

.card-details { display: flex; flex-direction: column; gap: 10px; margin-bottom: 16px; }
.detail-row { display: flex; align-items: center; gap: 8px; }
.detail-label { font-size: 12px; color: var(--text-tertiary); min-width: 60px; flex-shrink: 0; }
.detail-val { font-size: 13px; color: var(--text-primary); }
.did-val { font-size: 11px; font-family: 'SF Mono','Consolas',monospace; word-break: break-all; color: var(--text-secondary); }

.card-footer { text-align: center; }
.btn-view-profile {
  display: inline-block; font-size: 13px; font-weight: 600; color: #6366f1;
  text-decoration: none; padding: 7px 18px; border-radius: 8px;
  background: rgba(99,102,241,0.06); transition: all 0.2s;
}
.btn-view-profile:hover { background: rgba(99,102,241,0.12); }
</style>

<style>
/* 悬浮卡片气泡样式（popper 被传送到 body，需非 scoped） */
.user-card-popover.el-popover.el-popper {
  padding: 16px 18px;
  border-radius: 16px;
  box-shadow: 0 8px 32px rgba(0,0,0,0.12);
  max-width: min(320px, calc(100vw - 24px));
  z-index: 3000 !important;
}
</style>
