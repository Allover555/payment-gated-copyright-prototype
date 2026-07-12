<template>
  <div class="layout" ref="layoutRoot">
    <aside class="sider">
      <div class="logo">
        <div class="logo-mark">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none">
            <path d="M12 2L3 7v10l9 5 9-5V7l-9-5z" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round" />
            <path d="M12 7v10M7 9.5l5 2.5 5-2.5" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
        </div>
        <div class="logo-text">
          <div class="logo-name">CopyChain</div>
          <div class="logo-sub">数字版权管理平台</div>
        </div>
      </div>

      <nav class="nav">
        <div class="nav-section">
          <div class="nav-title">概览</div>
          <router-link v-for="m in navMain" :key="m.path" :to="m.path" class="nav-item" :class="{ active: isActive(m.path) }">
            <el-icon><component :is="m.icon" /></el-icon>
            <span>{{ m.label }}</span>
          </router-link>
        </div>

        <div class="nav-section">
          <div class="nav-title">业务管理</div>
          <router-link v-for="m in navBiz" :key="m.path" :to="m.path" class="nav-item" :class="{ active: isActive(m.path) }">
            <el-icon><component :is="m.icon" /></el-icon>
            <span>{{ m.label }}</span>
          </router-link>
        </div>
      </nav>

      <div class="sider-footer">
        <div class="service-card">
          <span class="service-dot"></span>
          <div>
            <div class="service-title">管理服务运行中</div>
            <div class="service-sub">版权登记 · 授权流转 · 侵权治理</div>
          </div>
        </div>
      </div>
    </aside>

    <div class="main">
      <header class="topbar">
        <div class="topbar-left">
          <div class="crumb">{{ currentTitle }}</div>
          <div class="crumb-sub">CopyChain 数字作品版权保护平台</div>
        </div>

        <div class="topbar-right">
          <span class="status-pill good">
            <span class="status-dot"></span>
            管理员工作台
          </span>
          <el-dropdown trigger="click">
            <div class="user-chip">
              <div class="avatar">{{ avatarText }}</div>
              <div class="user-meta">
                <div class="name">{{ userStore.userInfo?.nickname || userStore.userInfo?.username }}</div>
                <div class="role">超级管理员</div>
              </div>
              <el-icon class="caret"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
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
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { usePageIntro } from '@/composables/usePageMotion'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const layoutRoot = ref<HTMLElement | null>(null)

usePageIntro(layoutRoot, [
  { selector: '.logo, .service-card', x: -12, y: 0, stagger: 0.04 },
  { selector: '.nav-title, .nav-item', x: -10, y: 0, stagger: 0.035, delay: 0.06 },
  { selector: '.topbar-left, .topbar-right', y: -8, stagger: 0.04, delay: 0.12 },
])

const navMain = [
  { path: '/dashboard', label: '仪表盘', icon: 'DataBoard' },
]

const navBiz = [
  { path: '/users', label: '用户管理', icon: 'User' },
  { path: '/works', label: '作品审核', icon: 'DocumentChecked' },
  { path: '/licenses', label: '授权管理', icon: 'Key' },
  { path: '/transfers', label: '转让管理', icon: 'Switch' },
  { path: '/infringements', label: '侵权处理', icon: 'Warning' },
]

const currentTitle = computed(() => (route.meta?.title as string) || '')

const avatarText = computed(() => {
  const name = userStore.userInfo?.nickname || userStore.userInfo?.username || 'A'
  return name.charAt(0).toUpperCase()
})

function isActive(path: string) {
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

.sider {
  width: 248px;
  flex-shrink: 0;
  background: var(--primary-color);
  color: rgba(255, 255, 255, 0.86);
  display: flex;
  flex-direction: column;
}

.logo {
  display: flex;
  align-items: center;
  gap: 12px;
  height: 68px;
  padding: 0 20px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.07);
}

.logo-mark {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  border-radius: 8px;
  background: var(--accent-color);
  color: #fff;
  box-shadow: 0 8px 18px rgba(15, 159, 122, 0.24);
}

.logo-name {
  font-size: 16px;
  font-weight: 760;
  color: #fff;
  letter-spacing: 0;
  line-height: 1.2;
}

.logo-sub {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.55);
  margin-top: 3px;
}

.nav {
  flex: 1;
  padding: 18px 12px;
  overflow-y: auto;
}

.nav-section {
  margin-bottom: 24px;
}

.nav-title {
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.08em;
  color: rgba(255, 255, 255, 0.42);
  padding: 0 12px;
  margin-bottom: 8px;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 12px;
  min-height: 40px;
  padding: 0 12px;
  border-radius: 8px;
  color: rgba(255, 255, 255, 0.74);
  font-size: 14px;
  font-weight: 560;
  margin-bottom: 4px;
  transition: all 0.16s ease;
  position: relative;
}

.nav-item .el-icon {
  font-size: 16px;
}

.nav-item:hover {
  background: rgba(255, 255, 255, 0.07);
  color: #fff;
}

.nav-item.active {
  background: rgba(255, 255, 255, 0.11);
  color: #fff;
}

.nav-item.active::before {
  content: '';
  position: absolute;
  left: -12px;
  top: 50%;
  transform: translateY(-50%);
  width: 3px;
  height: 20px;
  background: var(--accent-color);
  border-radius: 0 2px 2px 0;
}

.sider-footer {
  padding: 14px 14px 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.07);
}

.service-card {
  display: flex;
  gap: 10px;
  align-items: flex-start;
  padding: 12px;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.06);
}

.service-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  margin-top: 5px;
  background: var(--accent-color);
  box-shadow: 0 0 0 4px rgba(15, 159, 122, 0.14);
  flex-shrink: 0;
}

.service-title {
  color: rgba(255, 255, 255, 0.88);
  font-size: 12px;
  font-weight: 700;
  line-height: 1.4;
}

.service-sub {
  color: rgba(255, 255, 255, 0.48);
  font-size: 11px;
  line-height: 1.5;
  margin-top: 2px;
}

.main {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.topbar {
  min-height: 68px;
  padding: 0 28px;
  background: rgba(255, 255, 255, 0.96);
  border-bottom: 1px solid var(--border-color);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
}

.topbar-left {
  min-width: 0;
}

.crumb {
  font-size: 16px;
  font-weight: 720;
  color: var(--text-primary);
  line-height: 1.4;
}

.crumb-sub {
  color: var(--text-tertiary);
  font-size: 12px;
  margin-top: 2px;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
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
  width: 34px;
  height: 34px;
  border-radius: 8px;
  background: var(--primary-color);
  color: #fff;
  font-size: 13px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}

.user-meta .name {
  font-size: 13px;
  font-weight: 700;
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
  padding: 26px 28px;
  overflow-y: auto;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.18s;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

@media (max-width: 920px) {
  .sider {
    width: 220px;
  }

  .status-pill {
    display: none;
  }

  .content {
    padding: 20px;
  }
}

@media (max-width: 720px) {
  .layout {
    min-height: 100vh;
    height: auto;
    flex-direction: column;
    overflow-x: hidden;
  }

  .sider {
    width: 100%;
  }

  .logo {
    height: 56px;
    padding: 0 16px;
  }

  .logo-sub,
  .sider-footer {
    display: none;
  }

  .nav {
    flex: none;
    display: flex;
    gap: 10px;
    overflow-x: auto;
    padding: 10px 12px 12px;
    scrollbar-width: none;
  }

  .nav::-webkit-scrollbar {
    display: none;
  }

  .nav-section {
    display: flex;
    align-items: center;
    gap: 6px;
    margin: 0;
    flex: 0 0 auto;
  }

  .nav-title {
    display: none;
  }

  .nav-item {
    min-height: 34px;
    margin: 0;
    padding: 0 10px;
    white-space: nowrap;
  }

  .nav-item.active::before {
    display: none;
  }

  .main {
    width: 100%;
  }

  .topbar {
    min-height: 58px;
    padding: 10px 16px;
  }

  .topbar-left {
    min-width: 0;
  }

  .crumb-sub,
  .user-meta,
  .caret {
    display: none;
  }

  .topbar-right {
    gap: 8px;
  }

  .user-chip {
    padding: 4px;
  }

  .content {
    padding: 16px;
    overflow-x: hidden;
  }
}
</style>
