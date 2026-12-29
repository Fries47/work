<template>
  <div>
    <el-card>
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="角色名称/编码" clearable style="width:200px" @keyup.enter="loadData" />
        <el-button type="primary" @click="loadData">查询</el-button>
        <el-button v-if="store.hasPerm('role:create')" type="success" @click="openDialog()">新增角色</el-button>
      </div>

      <el-table :data="list" border stripe v-loading="loading">
        <el-table-column prop="roleCode" label="角色编码" width="140" />
        <el-table-column prop="roleName" label="角色名称" width="140" />
        <el-table-column prop="description" label="描述" />
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button v-if="store.hasPerm('role:update')" size="small" @click="openDialog(row)">编辑</el-button>
            <el-button v-if="store.hasPerm('role:assign-permission')" size="small" type="warning" @click="openPermDialog(row)">分配权限</el-button>
            <el-button v-if="store.hasPerm('role:delete')" size="small" type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination style="margin-top:12px" background layout="total, prev, pager, next"
        :total="total" :current-page="query.current" :page-size="query.size" @current-change="p => { query.current = p; loadData() }" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑角色' : '新增角色'" width="420px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="角色编码" required><el-input v-model="form.roleCode" :disabled="!!form.id" /></el-form-item>
        <el-form-item label="角色名称" required><el-input v-model="form.roleName" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="form.description" type="textarea" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="permDialogVisible" title="分配权限" width="640px">
      <p style="color:#64748b">为角色「{{ currentRole?.roleName }}」分配接口级权限，保存后该角色用户下次请求即生效。</p>
      <el-transfer v-model="permTarget" :data="permData" :titles="['可选权限', '已选权限']" filterable />
      <template #footer>
        <el-button @click="permDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="savePermissions">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'
import { pageRoles, createRole, updateRole, deleteRole, assignPermissions, listPermissions } from '@/api/role'

const store = useUserStore()
const list = ref([])
const total = ref(0)
const loading = ref(false)
const dialogVisible = ref(false)
const permDialogVisible = ref(false)
const query = reactive({ keyword: '', current: 1, size: 10 })
const form = reactive({ id: null, roleCode: '', roleName: '', description: '' })

const currentRole = ref(null)
const permData = ref([])
const permTarget = ref([])

const loadData = async () => {
  loading.value = true
  try {
    const res = await pageRoles(query)
    list.value = res.data.records
    total.value = res.data.total
  } finally { loading.value = false }
}

const loadPermissions = async () => {
  const res = await listPermissions()
  permData.value = res.data.map(p => ({ key: String(p.id), label: `${p.permissionCode}（${p.permissionName}）`, disabled: false }))
}

const resetForm = () => Object.assign(form, { id: null, roleCode: '', roleName: '', description: '' })

const openDialog = (row) => {
  resetForm()
  if (row) Object.assign(form, row)
  dialogVisible.value = true
}

const openPermDialog = async (row) => {
  currentRole.value = row
  permTarget.value = (row.permissionIds || []).map(String)
  if (!permData.value.length) await loadPermissions()
  permDialogVisible.value = true
}

const savePermissions = async () => {
  const ids = permTarget.value.map(Number)
  await assignPermissions(currentRole.value.id, ids)
  ElMessage.success('权限已更新，用户下次请求即生效')
  permDialogVisible.value = false
  loadData()
}

const handleSave = async () => {
  if (form.id) await updateRole(form.id, form)
  else await createRole(form)
  ElMessage.success('保存成功')
  dialogVisible.value = false
  loadData()
}

const handleDelete = async (row) => {
  await ElMessageBox.confirm(`确定删除角色「${row.roleName}」吗？`, '提示', { type: 'warning' })
  await deleteRole(row.id)
  ElMessage.success('删除成功')
  loadData()
}

onMounted(loadData)
</script>

<style scoped>
.toolbar { display: flex; gap: 8px; margin-bottom: 12px; }
</style>
