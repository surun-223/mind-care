import { createRouter, createWebHashHistory } from 'vue-router'
import Layout from '../layout/index.vue'
import Home from '../views/Home.vue'
import Login from '../views/Login.vue'
import Register from '../views/Register.vue'
import Dashboard from '../views/Dashboard.vue'
import Appointment from '../views/Appointment.vue'
import Assessment from '../views/Assessment.vue'
import Article from '../views/Article.vue'
import Confession from '../views/Confession.vue'
import Statistics from '../views/Statistics.vue'
import UserManage from '../views/UserManage.vue'
import { useUserStore } from '../store/user'

const routes = [
  { path: '/', component: Home, meta: { title: '首页' } },
  { path: '/login', component: Login, meta: { title: '登录' } },
  { path: '/register', component: Register, meta: { title: '注册' } },
  {
    path: '/app',
    component: Layout,
    redirect: '/app/dashboard',
    children: [
      { path: 'dashboard', component: Dashboard, meta: { title: '工作台', icon: 'House' } },
      { path: 'appointment', component: Appointment, meta: { title: '预约咨询', icon: 'Calendar', roles: ['STUDENT', 'COUNSELOR', 'ADMIN'] } },
      { path: 'assessment', component: Assessment, meta: { title: '心理测评', icon: 'DataAnalysis', roles: ['STUDENT', 'COUNSELOR', 'ADMIN'] } },
      { path: 'article', component: Article, meta: { title: '资讯中心', icon: 'Reading', roles: ['STUDENT', 'COUNSELOR', 'ADMIN'] } },
      { path: 'confession', component: Confession, meta: { title: '匿名倾诉', icon: 'ChatDotRound', roles: ['STUDENT', 'COUNSELOR', 'ADMIN'] } },
      { path: 'statistics', component: Statistics, meta: { title: '数据统计', icon: 'TrendCharts', roles: ['COUNSELOR', 'ADMIN'] } },
      { path: 'system/user', component: UserManage, meta: { title: '用户管理', icon: 'User', roles: ['ADMIN'] } }
    ]
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.beforeEach(async (to, from, next) => {
  const store = useUserStore()
  document.title = `${to.meta.title || '心理健康管理系统'} - 心灵驿站`
  // 首页公开访问；已登录用户访问首页时直接进工作台
  if (to.path === '/') {
    if (store.token) return next('/app/dashboard')
    return next()
  }
  if (to.path === '/login' || to.path === '/register') return next()
  if (!store.token) return next('/login')
  if (!store.loaded) {
    try { await store.fetchMe() } catch { store.logout(); return next('/login') }
  }
  const roles = to.meta.roles
  if (roles && !roles.some(r => store.roles.includes(r))) return next('/app/dashboard')
  next()
})

export default router
