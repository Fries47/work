<template>
  <div class="dashboard">
    <el-card>
      <h2>欢迎，{{ store.nickname }} 👋</h2>
      <p>当前角色：<el-tag v-for="r in store.roles" :key="r" style="margin-right:6px">{{ r }}</el-tag></p>
      <p>当前权限数量：{{ store.permissions.length }} 项</p>
    </el-card>

    <el-row :gutter="16" style="margin-top:16px">
      <el-col :span="8" v-for="c in cards" :key="c.title">
        <el-card shadow="hover">
          <div class="stat-card">
            <el-icon :size="32" :color="c.color"><component :is="c.icon" /></el-icon>
            <div>
              <div class="stat-num">{{ c.value }}</div>
              <div class="stat-label">{{ c.title }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card style="margin-top:16px">
      <template #header><b>工单状态流转说明（跨角色协作）</b></template>
      <el-steps :active="4" align-center finish-status="success">
        <el-step title="提交报修" description="工人创建工单（待派单）" />
        <el-step title="派单 / 驳回" description="主管派单给维修人，或驳回" />
        <el-step title="维修处理" description="维修人处理（维修中）" />
        <el-step title="完成" description="维修人标记完成，设备恢复正常" />
      </el-steps>
      <p style="margin-top:12px;color:#64748b;font-size:13px">
        后端强制校验状态流转合法性，非法跳转将被拒绝；普通工人只能操作自己报修或被指派的工单（防水平越权）。
      </p>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useUserStore } from '@/store/user'
import { pageOrders } from '@/api/order'
import { List, CircleCheck, Clock, Warning } from '@element-plus/icons-vue'

const store = useUserStore()
const cards = ref([
  { title: '工单总数', value: 0, icon: List, color: '#409eff' },
  { title: '待派单', value: 0, icon: Clock, color: '#e6a23c' },
  { title: '维修中', value: 0, icon: Warning, color: '#f56c6c' },
  { title: '已完成', value: 0, icon: CircleCheck, color: '#67c23a' }
])

onMounted(async () => {
  try {
    const res = await pageOrders({ current: 1, size: 1 })
    cards.value[0].value = res.data.total
    const pending = await pageOrders({ current: 1, size: 1, status: 'pending' })
    cards.value[1].value = pending.data.total
    const assigned = await pageOrders({ current: 1, size: 1, status: 'assigned' })
    cards.value[2].value = assigned.data.total
    const completed = await pageOrders({ current: 1, size: 1, status: 'completed' })
    cards.value[3].value = completed.data.total
  } catch (e) {
    // 无权限时忽略
  }
})
</script>

<style scoped>
.stat-card { display: flex; align-items: center; gap: 14px; }
.stat-num { font-size: 26px; font-weight: bold; }
.stat-label { color: #64748b; font-size: 13px; }
</style>
