<template>
  <div class="consumer-layout" ref="layoutRoot">
    <!-- 顶部导航栏 -->
    <header class="topnav">
      <div class="nav-inner">
        <!-- Logo -->
        <router-link to="/" class="brand">
          <div class="brand-mark">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none">
              <path d="M12 2L3 7v10l9 5 9-5V7l-9-5z" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/>
              <path d="M12 7v10M7 9.5l5 2.5 5-2.5" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"/>
            </svg>
          </div>
          <span class="brand-text">CopyChain</span>
        </router-link>

        <!-- 导航链接 -->
        <nav class="nav-links">
          <router-link
            v-for="item in navItems"
            :key="item.path"
            :to="item.path"
            class="nav-link"
            :class="{ active: isActive(item.path) }"
          >
            {{ item.label }}
          </router-link>
        </nav>

        <!-- 右侧操作区 -->
        <div class="nav-right">
          <div class="chain-indicator">
            <span class="chain-dot"></span>
            <span>链上</span>
          </div>

          <el-dropdown trigger="click">
            <div class="user-pill">
              <div class="user-avatar">{{ avatarText }}</div>
              <span class="user-name">{{ userStore.nickname || userStore.username || '用户' }}</span>
              <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                <path d="M6 9l6 6 6-6"/>
              </svg>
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
      </div>
    </header>

    <!-- 内容区 -->
    <main class="consumer-content">
      <slot />
    </main>

    <!-- 底部 -->
    <footer class="consumer-footer">
      <div class="footer-inner">
        <div class="footer-left">
          <span class="footer-brand">CopyChain</span>
          <span class="footer-sep">·</span>
          <span>基于 FISCO-BCOS 联盟链的数字版权保护平台</span>
        </div>
        <div class="footer-right">© 2025 CopyChain</div>
      </div>
    </footer>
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
  { selector: '.brand, .nav-link, .nav-right', y: -8, stagger: 0.035 },
  { selector: '.consumer-footer', y: 8, delay: 0.16 },
])

const navItems = [
  { path: '/explore', label: '探索' },
  { path: '/marketplace', label: '作品广场' },
  { path: '/grants', label: '我的授权' },
  { path: '/transfers', label: '版权转让' },
]

const avatarText = computed(() => {
  const name = userStore.nickname || userStore.username || 'U'
  return name.charAt(0).toUpperCase()
})

function isActive(path: string) {
  if (path === '/explore') return route.path === '/explore' || route.path === '/'
  return route.path.startsWith(path)
}

function handleLogout() {
  userStore.logout()
  router.push('/login')
}
</script>

<style scoped>
.consumer-layout {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: var(--bg-page);
  overflow-x: hidden;
}

/* ============ 顶部导航栏 ============ */
.topnav {
  height: 64px;
  background: #fff;
  border-bottom: 1px solid var(--border-light);
  position: sticky;
  top: 0;
  z-index: 100;
  backdrop-filter: blur(12px);
  background: rgba(255, 255, 255, 0.92);
}

.nav-inner {
  max-width: 1200px;
  margin: 0 auto;
  height: 100%;
  padding: 0 32px;
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

/* Logo */
.brand {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-right: 32px;
  flex-shrink: 0;
}

.brand-mark {
  width: 32px;
  height: 32px;
  border-radius: 8px;
  background: linear-gradient(135deg, #1a1f36, #2d3a6e);
  color: #00b894;
  display: flex;
  align-items: center;
  justify-content: center;
}

.brand-text {
  font-size: 16px;
  font-weight: 700;
  color: var(--text-primary);
  letter-spacing: 0.3px;
}

/* 导航链接 */
.nav-links {
  display: flex;
  align-items: center;
  gap: 4px;
  flex: 1;
  min-width: 0;
}

.nav-link {
  padding: 8px 16px;
  font-size: 14px;
  font-weight: 500;
  color: var(--text-secondary);
  border-radius: 8px;
  transition: all 0.2s;
  position: relative;
}

.nav-link:hover {
  color: var(--text-primary);
  background: var(--bg-hover);
}

.nav-link.active {
  color: var(--text-primary);
  font-weight: 600;
}

.nav-link.active::after {
  content: '';
  position: absolute;
  bottom: -18px;
  left: 50%;
  transform: translateX(-50%);
  width: 20px;
  height: 2px;
  background: var(--accent-color);
  border-radius: 2px;
}

/* 右侧 */
.nav-right {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-left: auto;
}

.chain-indicator {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 5px 12px;
  background: rgba(0, 184, 148, 0.08);
  border-radius: 20px;
  font-size: 12px;
  font-weight: 500;
  color: #059669;
}

.chain-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #00b894;
  box-shadow: 0 0 6px rgba(0, 184, 148, 0.5);
  animation: dot-pulse 2s ease-in-out infinite;
}

@keyframes dot-pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.4; }
}

.user-pill {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 12px 4px 4px;
  border-radius: 24px;
  cursor: pointer;
  transition: background 0.2s;
  border: 1px solid var(--border-light);
}

.user-pill:hover {
  background: var(--bg-hover);
  border-color: var(--border-color);
}

.user-avatar {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: linear-gradient(135deg, #00b894, #00cec9);
  color: #fff;
  font-size: 12px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
}

.user-name {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-primary);
}

.user-pill svg {
  color: var(--text-tertiary);
}

/* ============ 内容区 ============ */
.consumer-content {
  flex: 1;
  max-width: 1200px;
  width: 100%;
  margin: 0 auto;
  padding: 32px 32px 48px;
}

/* ============ 底部 ============ */
.consumer-footer {
  border-top: 1px solid var(--border-light);
  background: #fff;
}

.footer-inner {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px 32px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  color: var(--text-tertiary);
}

.footer-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.footer-brand {
  font-weight: 600;
  color: var(--text-secondary);
}

.footer-sep {
  color: var(--border-color);
}

/* ============ 页面过渡 ============ */
.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: all 0.25s ease;
}

.fade-slide-enter-from {
  opacity: 0;
  transform: translateY(8px);
}

.fade-slide-leave-to {
  opacity: 0;
}

/* ============ 响应式 ============ */
@media (max-width: 768px) {
  .topnav { height: auto; }
  .nav-inner {
    min-height: 64px;
    height: auto;
    padding: 10px 16px 8px;
    flex-wrap: wrap;
    row-gap: 8px;
  }
  .consumer-content { padding: 20px 16px 32px; }
  .chain-indicator { display: none; }
  .user-name { display: none; }
  .brand { margin-right: 16px; }
  .nav-right { gap: 8px; }
  .nav-links {
    order: 3;
    flex: 0 0 100%;
    overflow-x: auto;
    padding-bottom: 4px;
    scrollbar-width: none;
  }
  .nav-links::-webkit-scrollbar { display: none; }
  .nav-link {
    flex: 0 0 auto;
    padding: 7px 12px;
    font-size: 13px;
  }
  .nav-link.active::after {
    bottom: -4px;
  }
}

@media (max-width: 420px) {
  .brand-text { display: none; }
  .brand { margin-right: 4px; }
}
</style>
