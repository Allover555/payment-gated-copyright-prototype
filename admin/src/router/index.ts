import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录' },
  },
  {
    path: '/',
    component: () => import('@/layouts/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/Dashboard.vue'),
        meta: { title: '仪表盘' },
      },
      {
        path: 'users',
        name: 'Users',
        component: () => import('@/views/Users.vue'),
        meta: { title: '用户管理' },
      },
      {
        path: 'works',
        name: 'Works',
        component: () => import('@/views/Works.vue'),
        meta: { title: '作品审核' },
      },
      {
        path: 'licenses',
        name: 'Licenses',
        component: () => import('@/views/Licenses.vue'),
        meta: { title: '授权管理' },
      },
      {
        path: 'transfers',
        name: 'Transfers',
        component: () => import('@/views/Transfers.vue'),
        meta: { title: '转让管理' },
      },
      {
        path: 'infringements',
        name: 'Infringements',
        component: () => import('@/views/Infringements.vue'),
        meta: { title: '侵权处理' },
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/',
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to, _from, next) => {
  document.title = to.meta?.title ? `${to.meta.title} · CopyChain 管理后台` : 'CopyChain 管理后台'
  const userStore = useUserStore()

  if (to.path === '/login') {
    return next()
  }

  if (!userStore.token) {
    ElMessage.warning('请先登录')
    return next('/login')
  }

  // 仅管理员（role=2）可访问
  if (userStore.userInfo && userStore.userInfo.role !== 2) {
    ElMessage.error('无权访问，请使用管理员账号登录')
    userStore.logout()
    return next('/login')
  }

  next()
})

export default router
