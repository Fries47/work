<template>
  <el-container class="layout">
    <el-aside width="220px" class="aside">
      <div class="logo">🔧 设备维护系统</div>
      <el-menu :default-active="activeMenu" router background-color="#001529" text-color="#cfd8e3" active-text-color="#fff">
        <template v-for="item in menus" :key="item.path">
          <el-menu-item :index="item.path">
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.title }}</span>
          </el-menu-item>
        </template>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <span class="sys-title">设备维护工单管理系统</span>
        <el-dropdown @command="handleCommand">
          <span class="user-info">
            <el-icon><Avatar /></el-icon>
            {{ store.nickname || store.userInfo?.username }}
            <el-tag size="small" type="info" style="margin-left: 6px">{{ store.roles.join(',') }}</el-tag>
            <el-icon><ArrowDown /></el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'
import { HomeFilled, List, Cpu, User, Lock } from '@element-plus/icons-vue'

const store = useUserStore()
const route = useRoute()
const router = useRouter()

const allMenus = [
  { path: '/dashboard', title: '首页概览', icon: HomeFilled, perm: null },
  { path: '/orders', title: '维修工单', icon: List, perm: ['order:list', 'order:mine'] },
  { path: '/devices', title: '设备档案', icon: Cpu, perm: ['device:list'] },
  { path: '/users', title: '用户管理', icon: User, perm: ['user:list'] },
  { path: '/roles', title: '角色权限', icon: Lock, perm: ['role:list'] }
]

// 根据权限过滤菜单（前端仅控制显示，后端仍强制校验）
const menus = computed(() =>
  allMenus.filter(m => !m.perm || m.perm.some(p => store.hasPerm(p)))
)

const activeMenu = computed(() => '/' + (route.path.split('/')[1] || 'dashboard'))

const handleCommand = async (cmd) => {
  if (cmd === 'logout') {
    await ElMessageBox.confirm('确定要退出登录吗？', '提示', { type: 'warning' })
    await store.logout()
    router.push('/login')
  }
}
</script>

<style scoped>
.layout { height: 100vh; }
.aside { background: #001529; }
.logo { height: 60px; line-height: 60px; text-align: center; color: #fff; font-size: 16px; font-weight: bold; }
.header { display: flex; align-items: center; justify-content: space-between; background: #fff; border-bottom: 1px solid #e6e6e6; }
.sys-title { font-weight: bold; color: #1e3a8a; }
.user-info { display: flex; align-items: center; cursor: pointer; gap: 4px; }
.main { background: #f5f7fa; padding: 16px; }
</style>
