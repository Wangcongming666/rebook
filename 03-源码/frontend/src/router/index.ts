import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import DiscoverView from '../views/DiscoverView.vue'
import PublishView from '../views/PublishView.vue'
import NotificationView from '../views/NotificationView.vue'
import MessagesView from '../views/MessagesView.vue'
import ProfileView from '../views/ProfileView.vue'
import AnalyticsView from '../views/AnalyticsView.vue'
import ReviewerQueueView from '../views/ReviewerQueueView.vue'
import ReviewerReportsView from '../views/ReviewerReportsView.vue'
import AdminDashboardView from '../views/AdminDashboardView.vue'
import AdminUsersView from '../views/AdminUsersView.vue'
import LoginView from '../views/LoginView.vue'
import OpsLoginView from '../views/OpsLoginView.vue'
import AdminLoginView from '../views/AdminLoginView.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    // 三端独立登录入口
    { path: '/login', name: 'user-login', component: LoginView },
    { path: '/ops/login', name: 'ops-login', component: OpsLoginView, meta: { hideSidebar: true } },
    { path: '/admin/login', name: 'admin-login', component: AdminLoginView, meta: { hideSidebar: true } },

    // 社区用户端（USER）
    { path: '/', name: 'discover', component: DiscoverView },
    { path: '/publish', name: 'publish', component: PublishView, meta: { roles: ['USER'], loginPath: '/login', hideSidebar: true } },
    { path: '/notifications', name: 'notifications', component: NotificationView, meta: { roles: ['USER'], loginPath: '/login' } },
    { path: '/messages', name: 'messages', component: MessagesView, meta: { roles: ['USER'], loginPath: '/login' } },
    { path: '/analytics', name: 'analytics', component: AnalyticsView, meta: { roles: ['USER'], loginPath: '/login' } },
    { path: '/profile', name: 'profile', component: ProfileView, meta: { roles: ['USER'], loginPath: '/login' } },

    // 内容运营 / 审核员端（REVIEWER & SUPER_ADMIN）
    { path: '/reviewer/queue', name: 'reviewer-queue', component: ReviewerQueueView, meta: { roles: ['REVIEWER', 'SUPER_ADMIN'], loginPath: '/ops/login' } },
    { path: '/reviewer/reports', name: 'reviewer-reports', component: ReviewerReportsView, meta: { roles: ['REVIEWER', 'SUPER_ADMIN'], loginPath: '/ops/login' } },

    // 超级管理员端（仅 SUPER_ADMIN）
    { path: '/admin/dashboard', name: 'admin-dashboard', component: AdminDashboardView, meta: { roles: ['SUPER_ADMIN'], loginPath: '/admin/login' } },
    { path: '/admin/users', name: 'admin-users', component: AdminUsersView, meta: { roles: ['SUPER_ADMIN'], loginPath: '/admin/login' } }
  ]
})

router.beforeEach((to) => {
  const requiredRoles = to.meta.roles as string[] | undefined
  if (!requiredRoles || requiredRoles.length === 0) {
    return true
  }
  const rawUser = localStorage.getItem('rednote_user')
  const token = localStorage.getItem('rednote_access_token')
  const targetLogin = (to.meta.loginPath as string) || '/login'
  if (!token || !rawUser) {
    ElMessage.warning('请先从对应身份入口登录后访问')
    return targetLogin
  }
  const user = JSON.parse(rawUser)
  if (!requiredRoles.includes(user.role)) {
    ElMessage.error('当前角色无权访问该工作台，已返回所属首页')
    if (user.role === 'SUPER_ADMIN') return '/admin/dashboard'
    if (user.role === 'REVIEWER') return '/reviewer/queue'
    return '/'
  }
  return true
})

export default router
