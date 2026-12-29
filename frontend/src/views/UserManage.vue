<template>
  <div>
    <el-card>
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="用户名/昵称" clearable style="width:200px" @keyup.enter="loadData" />
        <el-select v-model="query.status" placeholder="状态" clearable style="width:120px">
          <el-option label="启用" :value="1" />
          <el-option label="禁用" :value="0" />
        </el-select>
        <el-button type="primary" @click="loadData">查询</el-button>
        <el-button v-if="store.hasPerm('user:create')" type="success" @click="openDialog()">新增用户</el-button>
      </div>

      <el-table :data="list" border stripe v-loading="loading">
        <el-table-column prop="username" label="用户名" width="120" />
        <el-table-column prop="nickname" label="昵称" width="120" />
        <el-table-column prop="email" label="邮箱" />
        <el-table-column label="角色" width="180">
          <template #default="{ row }">
            <el-tag v-for="n in row.roleNames" :key="n" size="small" style="margin-right:4px">{{ n }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '启用' : '禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="170" />
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button v-if="store.hasPerm('user:update')" size="small" @click="openDialog(row)">编辑</el-button>
            <el-button v-if="store.hasPerm('user:assign-role')" size="small" type="warning" @click="openRoleDialog(row)">分配角色</el-button>
            <el-button v-if="store.hasPerm('user:toggle-status')" size="small" :type="row.status === 1 ? 'info' : 'success'" @click="toggleStatus(row)">{{ row.status === 1 ? '禁用' : '启用' }}</el-button>
            <el-button v-if="store.hasPerm('user:delete')" size="small" type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination style="margin-top:12px" background layout="total, prev, pager, next"
        :total="total" :current-page="query.current" :page-size="query.size" @current-change="p => { query.current = p; loadData() }" />
    </el-card>

    <!-- 新增/编辑用户 -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑用户' : '新增用户'" width="460px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="用户名" required><el-input v-model="form.username" :disabled="!!form.id" /></el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" show-password :placeholder="form.id ? '留空则不修改' : '≥6位含字母数字'" />
        </el-form-item>
        <el-form-item label="昵称"><el-input v-model="form.nickname" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item>
        <el-form-item label="手机"><el-input v-model="form.phone" /></el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>

    <!-- 分配角色 -->
    <el-dialog v-model="roleDialogVisible" title="分配角色" width="380px">
      <el-checkbox-group v-model="selectedRoles">
        <el-checkbox v-for="r in roleOptions" :key="r.id" :label="r.id" style="display:block;margin:6px 0">{{ r.label }}</el-checkbox>
      </el-checkbox-group>
      <template #footer>
        <el-button @click="roleDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveRoles">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'
import { pageUsers, createUser, updateUser, deleteUser, toggleUserStatus, assignRoles } from '@/api/user'
import { roleOptions as fetchRoleOptions } from '@/api/role'

const store = useUserStore()
const list = ref([])
const total = ref(0)
const loading = ref(false)
const dialogVisible = ref(false)
const roleDialogVisible = ref(false)
const roleOptions = ref([])
const selectedRoles = ref([])
const currentUserId = ref(null)

const query = reactive({ keyword: '', status: null, current: 1, size: 10 })
const form = reactive({ id: null, username: '', password: '', nickname: '', email: '', phone: '', status: 1 })

const loadData = async () => {
  loading.value = true
  try {
    const res = await pageUsers(query)
    list.value = res.data.records
    total.value = res.data.total
  } finally { loading.value = false }
}

const loadRoleOptions = async () => {
  const res = await fetchRoleOptions()
  roleOptions.value = res.data
}

const resetForm = () => Object.assign(form, { id: null, username: '', password: '', nickname: '', email: '', phone: '', status: 1 })

const openDialog = (row) => {
  resetForm()
  if (row) Object.assign(form, row)
  dialogVisible.value = true
}

const openRoleDialog = async (row) => {
  currentUserId.value = row.id
  selectedRoles.value = row.roleIds || []
  if (!roleOptions.value.length) await loadRoleOptions()
  roleDialogVisible.value = true
}

const saveRoles = async () => {
  await assignRoles(currentUserId.value, selectedRoles.value)
  ElMessage.success('分配成功')
  roleDialogVisible.value = false
  loadData()
}

const handleSave = async () => {
  if (form.id) await updateUser(form.id, form)
  else await createUser(form)
  ElMessage.success('保存成功')
  dialogVisible.value = false
  loadData()
}

const toggleStatus = async (row) => {
  await toggleUserStatus(row.id)
  ElMessage.success('操作成功')
  loadData()
}

const handleDelete = async (row) => {
  await ElMessageBox.confirm(`确定删除用户「${row.username}」吗？`, '提示', { type: 'warning' })
  await deleteUser(row.id)
  ElMessage.success('删除成功')
  loadData()
}

onMounted(loadData)
</script>

<style scoped>
.toolbar { display: flex; gap: 8px; margin-bottom: 12px; }
</style>
