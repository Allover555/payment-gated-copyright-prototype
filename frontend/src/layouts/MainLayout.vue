<template>
  <div class="layout" ref="layoutRoot">
    <!-- 侧边栏 -->
    <aside class="sider">
      <div class="logo">
        <div class="logo-mark">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none">
            <path d="M12 2L3 7v10l9 5 9-5V7l-9-5z" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/>
            <path d="M12 7v10M7 9.5l5 2.5 5-2.5" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"/>
          </svg>
        </div>
        <span>CopyChain</span>
      </div>

      <nav class="nav">
        <div class="nav-section">
          <div class="nav-section-title">主导航</div>
          <router-link
            v-for="item in mainNav"
            :key="item.path"
            :to="item.path"
            class="nav-item"
            :class="{ active: isActive(item.path) }"
          >
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.label }}</span>
          </router-link>
        </div>

        <div class="nav-section">
          <div class="nav-section-title">作品</div>
          <router-link
            v-for="item in workNav"
            :key="item.path"
            :to="item.path"
            class="nav-item"
            :class="{ active: isActive(item.path) }"
          >
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.label }}</span>
          </router-link>
        </div>

        <div class="nav-section">
          <div class="nav-section-title">版权服务</div>
          <router-link
            v-for="item in serviceNav"
            :key="item.path"
            :to="item.path"
            class="nav-item"
            :class="{ active: isActive(item.path) }"
          >
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.label }}</span>
          </router-link>
        </div>
      </nav>

      <div class="sider-footer">
        <div class="status-dot"></div>
        <span>FISCO-BCOS 已连接</span>
      </div>
    </aside>

    <!-- 主区域 -->
    <div class="main">
      <header class="topbar">
        <div class="breadcrumb">
          <span class="crumb-current">{{ currentTitle }}</span>
        </div>

        <div class="topbar-right">
          <el-tooltip content="通知" placement="bottom">
            <button class="icon-btn">
              <el-icon><Bell /></el-icon>
            </button>
          </el-tooltip>

          <el-dropdown trigger="click">
            <div class="user-chip">
              <div class="avatar">{{ avatarText }}</div>
              <div class="user-meta">
                <div class="name">{{ userStore.nickname || userStore.username || '用户' }}</div>
                <div class="role">{{ roleText }}</div>
              </div>
              <el-icon class="caret"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="router.push('/profile')">
                  <el-icon><User /></el-icon>
                  个人主页
                </el-dropdown-item>
                <el-dropdown-item @click="handleLogout">
                  <el-icon><SwitchButton /></el-icon>
                  退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="content">
        <slot />
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '../stores/user'
import { usePageIntro } from '../composables/usePageMotion'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const layoutRoot = ref<HTMLElement | null>(null)

usePageIntro(layoutRoot, [
  { selector: '.logo, .sider-footer', x: -12, y: 0, stagger: 0.04 },
  { selector: '.nav-section-title, .nav-item', x: -10, y: 0, stagger: 0.03, delay: 0.06 },
  { selector: '.breadcrumb, .topbar-right', y: -8, stagger: 0.04, delay: 0.12 },
])

const mainNav = [
  { path: '/dashboard', label: '工作台', icon: 'DataBoard' },
  { path: '/marketplace', label: '作品市场', icon: 'Shop' },
]

const workNav = [
  { path: '/works/upload', label: '上传存证', icon: 'Upload' },
  { path: '/works', label: '我的作品', icon: 'Document' },
]

const serviceNav = [
  { path: '/grants', label: '授权管理', icon: 'Key' },
  { path: '/infringement', label: '侵权检测', icon: 'Warning' },
  { path: '/evidence', label: '网页取证', icon: 'Camera' },
  { path: '/did', label: 'DID 身份', icon: 'UserFilled' },
  { path: '/transfers', label: '版权转让', icon: 'Sort' },
  { path: '/profile', label: '个人主页', icon: 'User' },
]

const titleMap: Record<string, string> = {
  '/dashboard': '工作台',
  '/works': '我的作品',
  '/works/upload': '上传存证',
  '/marketplace': '作品市场',
  '/grants': '授权管理',
  '/infringement': '侵权检测',
  '/evidence': '网页取证',
  '/did': 'DID 身份',
  '/transfers': '版权转让',
  '/profile': '个人主页',
}

const currentTitle = computed(() => {
  if (route.path.startsWith('/works/') && route.params.id) return '作品详情'
  if (route.path.startsWith('/profile')) return '个人主页'
  return titleMap[route.path] || ''
})

const roleText = computed(() => {
  return userStore.role === 0 ? '创作者' : userStore.role === 1 ? '使用者' : '管理员'
})

const avatarText = computed(() => {
  const name = userStore.nickname || userStore.username || 'U'
  return name.charAt(0).toUpperCase()
})

function isActive(path: string) {
  if (path === '/works') return route.path === '/works' || /^\/works\/\d+$/.test(route.path)
  return route.path === path
}

function handleLogout() {
  userStore.logout()
  router.push('/login')
}
</script>

<style scoped>
.layout {
  display: flex;
  height: 100vh;
  background: var(--bg-page);
}

/* ============ 侧边栏 ============ */
.sider {
  width: 240px;
  flex-shrink: 0;
  background: var(--primary-color);
  color: rgba(255, 255, 255, 0.85);
  display: flex;
  flex-direction: column;
  border-right: 1px solid rgba(255, 255, 255, 0.06);
}

.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 64px;
  padding: 0 24px;
  font-size: 17px;
  font-weight: 700;
  letter-spacing: 0.3px;
  color: #fff;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
}

.logo-mark {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border-radius: 6px;
  background: var(--accent-color);
  color: #fff;
}

.nav {
  flex: 1;
  padding: 20px 12px;
  overflow-y: auto;
}

.nav-section {
  margin-bottom: 24px;
}

.nav-section-title {
  font-size: 11px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 1.5px;
  color: rgba(255, 255, 255, 0.4);
  padding: 0 12px;
  margin-bottom: 8px;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 9px 12px;
  border-radius: 8px;
  color: rgba(255, 255, 255, 0.7);
  font-size: 14px;
  font-weight: 500;
  margin-bottom: 2px;
  transition: all 0.25s cubic-bezier(0.16, 1, 0.3, 1);
  position: relative;
  text-decoration: none;
}

.nav-item .el-icon {
  font-size: 17px;
  flex-shrink: 0;
  transition: transform 0.25s cubic-bezier(0.16, 1, 0.3, 1);
}

.nav-item:hover {
  background: rgba(255, 255, 255, 0.08);
  color: #fff;
  transform: translateX(2px);
}

.nav-item:hover .el-icon {
  transform: scale(1.1);
}

.nav-item.active {
  background: rgba(0, 184, 148, 0.15);
  color: #fff;
}

.nav-item.active::before {
  content: '';
  position: absolute;
  left: -12px;
  top: 50%;
  transform: translateY(-50%) scaleY(1);
  width: 3px;
  height: 18px;
  background: var(--accent-color);
  border-radius: 0 2px 2px 0;
  transition: transform 0.3s cubic-bezier(0.16, 1, 0.3, 1);
}

.sider-footer {
  padding: 16px 24px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.4);
  border-top: 1px solid rgba(255, 255, 255, 0.06);
  display: flex;
  align-items: center;
  gap: 8px;
}

.status-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--accent-color);
  box-shadow: 0 0 6px var(--accent-color);
  animation: pulse 2s ease-in-out infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.5; }
}

/* ============ 主区域 ============ */
.main {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.topbar {
  height: 64px;
  padding: 0 28px;
  background: #fff;
  border-bottom: 1px solid var(--border-color);
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.breadcrumb {
  font-size: 16px;
}

.crumb-current {
  font-weight: 600;
  color: var(--text-primary);
  letter-spacing: -0.2px;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.icon-btn {
  width: 36px;
  height: 36px;
  border: none;
  background: transparent;
  border-radius: 6px;
  color: var(--text-secondary);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.15s;
}

.icon-btn:hover {
  background: var(--bg-hover);
  color: var(--primary-color);
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 5px 10px 5px 5px;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.15s;
}

.user-chip:hover {
  background: var(--bg-hover);
}

.avatar {
  width: 32px;
  height: 32px;
  border-radius: 6px;
  background: var(--primary-color);
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
}

.user-meta .name {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
  line-height: 1.2;
}

.user-meta .role {
  font-size: 11px;
  color: var(--text-tertiary);
  line-height: 1.2;
  margin-top: 2px;
}

.caret {
  color: var(--text-tertiary);
  font-size: 12px;
}

.content {
  flex: 1;
  padding: 28px;
  overflow-y: auto;
  background: var(--bg-page);
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
