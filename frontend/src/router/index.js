import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/store/user'

const routes = [
  {
    path: '/login',
    component: () => import('@/views/Login.vue')
  },
  {
    path: '/',
    component: () => import('@/layout/Layout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'Dashboard', component: () => import('@/views/Dashboard.vue'), meta: { title: '首页概览', icon: 'HomeFilled' } },
      { path: 'orders', name: 'Orders', component: () => import('@/views/OrderManage.vue'), meta: { title: '维修工单', icon: 'List' } },
      { path: 'devices', name: 'Devices', component: () => import('@/views/DeviceManage.vue'), meta: { title: '设备档案', icon: 'Cpu' } },
      { path: 'users', name: 'Users', component: () => import('@/views/UserManage.vue'), meta: { title: '用户管理', icon: 'User' } },
      { path: 'roles', name: 'Roles', component: () => import('@/views/RoleManage.vue'), meta: { title: '角色权限', icon: 'Lock' } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

const whiteList = ['/login']

router.beforeEach(async (to, from, next) => {
  const store = useUserStore()
  if (whiteList.includes(to.path)) {
    next()
    return
  }
  if (!store.token) {
    next('/login')
    return
  }
  if (!store.userInfo) {
    try {
      await store.fetchInfo()
    } catch (e) {
      next('/login')
      return
    }
  }
  next()
})

export default router
