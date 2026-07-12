import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '../stores/user'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    // 公开门户首页（滚动叙事 Landing Page）
    {
      path: '/',
      name: 'Landing',
      component: () => import('../views/Landing.vue'),
      meta: { public: true },
    },
    {
      path: '/login',
      name: 'Login',
      component: () => import('../views/Login.vue'),
      meta: { public: true },
    },
    {
      path: '/register',
      name: 'Register',
      component: () => import('../views/Register.vue'),
      meta: { public: true },
    },
    {
      path: '/pay/return',
      name: 'PayReturn',
      component: () => import('../views/PayReturn.vue'),
      meta: { public: true },
    },
    {
      path: '/verify',
      name: 'CertVerify',
      component: () => import('../views/CertVerify.vue'),
      meta: { public: true },
    },
    {
      path: '/order/:id',
      name: 'OrderConfirm',
      component: () => import('../views/OrderConfirm.vue'),
    },

    // 统一布局入口 — DynamicLayout 根据 role 切换侧边栏/顶部导航
    {
      path: '/',
      component: () => import('../layouts/DynamicLayout.vue'),
      children: [
        // ---- 创作者页面 ----
        { path: 'dashboard', name: 'Dashboard', component: () => import('../views/Dashboard.vue'), meta: { creatorOnly: true } },
        { path: 'works', name: 'MyWorks', component: () => import('../views/works/MyWorks.vue'), meta: { creatorOnly: true } },
        { path: 'works/upload', name: 'UploadWork', component: () => import('../views/works/UploadWork.vue'), meta: { creatorOnly: true } },
        { path: 'works/:id', name: 'CreatorWorkDetail', component: () => import('../views/works/WorkDetail.vue'), meta: { creatorOnly: true } },
        { path: 'grants', name: 'MyGrants', component: () => import('../views/works/MyGrants.vue') },
        { path: 'infringement', name: 'Infringement', component: () => import('../views/works/Infringement.vue'), meta: { creatorOnly: true } },
        { path: 'evidence', name: 'Evidence', component: () => import('../views/works/Evidence.vue'), meta: { creatorOnly: true } },
        { path: 'did', name: 'Did', component: () => import('../views/works/Did.vue'), meta: { creatorOnly: true } },
        { path: 'transfers', name: 'MyTransfers', component: () => import('../views/works/MyTransfers.vue') },

        // ---- 使用者页面 ----
        { path: 'explore', name: 'ConsumerHome', component: () => import('../views/consumer/ConsumerHome.vue'), meta: { consumerOnly: true } },
        { path: 'my-licenses', name: 'MyLicenses', component: () => import('../views/consumer/MyLicenses.vue'), meta: { consumerOnly: true } },

        // ---- 共享页面 ----
        { path: 'marketplace', name: 'Marketplace', component: () => import('../views/Marketplace.vue') },
        { path: 'work/:id', name: 'WorkDetail', component: () => import('../views/works/WorkDetail.vue') },
        { path: 'profile', name: 'MyProfile', component: () => import('../views/Profile.vue') },
        { path: 'profile/:id', name: 'UserProfile', component: () => import('../views/Profile.vue') },
      ],
    },
  ],
})

// 路由守卫
router.beforeEach((to) => {
  const userStore = useUserStore()

  if (to.meta.public) return
  if (!userStore.token) return '/login'

  const isConsumer = userStore.role === 1

  // 使用者不能访问创作者页面
  if (isConsumer && to.meta.creatorOnly) {
    return '/explore'
  }

  // 创作者不能访问使用者专属页面
  if (!isConsumer && to.meta.consumerOnly) {
    return '/dashboard'
  }
})

export default router
