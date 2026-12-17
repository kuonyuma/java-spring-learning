import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const router = createRouter({
  history: createWebHistory(),
  scrollBehavior: () => ({ top: 0 }),
  routes: [
    {
      path: '/',
      component: () => import('@/layouts/StudentLayout.vue'),
      children: [
        { path: '', name: 'home', component: () => import('@/views/student/HomePlazaView.vue') },
        { path: 'items/:id', name: 'item-detail', component: () => import('@/views/student/ItemDetailView.vue') },
        {
          path: 'publish',
          name: 'publish',
          meta: { requiresAuth: true },
          component: () => import('@/views/student/ItemFormView.vue')
        },
        {
          path: 'items/:id/edit',
          name: 'item-edit',
          meta: { requiresAuth: true },
          component: () => import('@/views/student/ItemFormView.vue')
        },
        {
          path: 'matching',
          name: 'matching',
          meta: { requiresAuth: true },
          component: () => import('@/views/student/MatchRecommendView.vue')
        },
        {
          path: 'exchanges/:id',
          name: 'exchange-detail',
          meta: { requiresAuth: true },
          component: () => import('@/views/student/ExchangeDetailView.vue')
        },
        {
          path: 'profile',
          name: 'profile',
          meta: { requiresAuth: true },
          component: () => import('@/views/student/ProfileCenterView.vue')
        },
        {
          path: 'notifications',
          name: 'notifications',
          meta: { requiresAuth: true },
          component: () => import('@/views/student/NotificationsView.vue')
        }
      ]
    },
    { path: '/login', name: 'login', component: () => import('@/views/auth/LoginView.vue') },
    { path: '/register', name: 'register', component: () => import('@/views/auth/RegisterView.vue') },
    {
      path: '/admin',
      component: () => import('@/layouts/AdminLayout.vue'),
      meta: { requiresAuth: true, requiresAdmin: true },
      children: [
        { path: '', redirect: '/admin/dashboard' },
        { path: 'dashboard', name: 'admin-dashboard', component: () => import('@/views/admin/DashboardView.vue') },
        { path: 'users', name: 'admin-users', component: () => import('@/views/admin/UsersManageView.vue') },
        { path: 'content', name: 'admin-content', component: () => import('@/views/admin/ContentManageView.vue') },
        { path: 'orders', name: 'admin-orders', component: () => import('@/views/admin/OrdersManageView.vue') },
        { path: 'governance', name: 'admin-governance', component: () => import('@/views/admin/ReviewReportManageView.vue') },
        { path: 'settings', name: 'admin-settings', component: () => import('@/views/admin/SettingsManageView.vue') }
      ]
    }
  ]
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()
  if (!auth.initialized) {
    await auth.initSession()
  }
  if (to.meta.requiresAuth && !auth.isLoggedIn) {
    ElMessage.warning('请先登录后再继续操作')
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta.requiresAdmin && !auth.isAdmin) {
    ElMessage.error('该页面仅限管理员访问')
    return '/'
  }
  return true
})

export default router
