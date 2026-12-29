<template>
  <div>
    <el-card>
      <div class="toolbar">
        <el-input v-model="query.title" placeholder="工单标题" clearable style="width:180px" @keyup.enter="loadData" />
        <el-select v-model="query.status" placeholder="状态" clearable style="width:130px">
          <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
        </el-select>
        <el-select v-model="query.deviceId" placeholder="设备" clearable filterable style="width:180px">
          <el-option v-for="d in deviceOptions" :key="d.id" :label="d.label" :value="d.id" />
        </el-select>
        <el-checkbox v-model="onlyMine" @change="loadData">仅看我的</el-checkbox>
        <el-button type="primary" @click="loadData">查询</el-button>
        <el-button v-if="store.hasPerm('order:create')" type="success" @click="openCreateDialog()">提交报修</el-button>
      </div>

      <el-table :data="list" border stripe v-loading="loading">
        <el-table-column prop="orderCode" label="工单编号" width="160" />
        <el-table-column prop="title" label="标题" min-width="180" show-overflow-tooltip />
        <el-table-column prop="deviceName" label="设备" width="140" />
        <el-table-column prop="reporterName" label="报修人" width="100" />
        <el-table-column prop="assigneeName" label="维修人" width="100" />
        <el-table-column label="优先级" width="80">
          <template #default="{ row }"><el-tag size="small" :type="priorityType(row.priority)">{{ priorityLabel(row.priority) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }"><el-tag :type="statusType(row.status)">{{ statusLabel(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="160" />
        <el-table-column label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button v-if="canAssign(row)" size="small" type="primary" @click="openAssignDialog(row)">派单</el-button>
            <el-button v-if="canReject(row)" size="small" type="warning" @click="openRejectDialog(row)">驳回</el-button>
            <el-button v-if="canComplete(row)" size="small" type="success" @click="handleComplete(row)">完成</el-button>
            <el-dropdown v-if="store.hasPerm('order:update') || store.hasPerm('order:delete')" @command="c => handleRowCommand(c, row)">
              <el-button size="small">更多<el-icon><ArrowDown /></el-icon></el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item v-if="store.hasPerm('order:update')" command="edit">编辑</el-dropdown-item>
                  <el-dropdown-item v-if="store.hasPerm('order:delete')" command="delete" divided>删除</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination style="margin-top:12px" background layout="total, prev, pager, next"
        :total="total" :current-page="query.current" :page-size="query.size" @current-change="p => { query.current = p; loadData() }" />
    </el-card>

    <!-- 提交报修 / 编辑 -->
    <el-dialog v-model="formDialogVisible" :title="form.id ? '编辑工单' : '提交报修'" width="500px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="标题" required><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="设备" required>
          <el-select v-model="form.deviceId" filterable style="width:100%">
            <el-option v-for="d in deviceOptions" :key="d.id" :label="d.label" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="优先级">
          <el-select v-model="form.priority" style="width:100%">
            <el-option label="低" value="low" /><el-option label="普通" value="normal" />
            <el-option label="高" value="high" /><el-option label="紧急" value="urgent" />
          </el-select>
        </el-form-item>
        <el-form-item label="故障描述"><el-input v-model="form.description" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave">{{ form.id ? '保存' : '提交' }}</el-button>
      </template>
    </el-dialog>

    <!-- 派单 -->
    <el-dialog v-model="assignDialogVisible" title="派单" width="400px">
      <p>为工单「{{ currentOrder?.title }}」指派维修人：</p>
      <el-select v-model="assigneeId" filterable placeholder="选择维修人" style="width:100%">
        <el-option v-for="u in workerOptions" :key="u.id" :label="u.label" :value="u.id" />
      </el-select>
      <template #footer>
        <el-button @click="assignDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleAssign">确定派单</el-button>
      </template>
    </el-dialog>

    <!-- 驳回 -->
    <el-dialog v-model="rejectDialogVisible" title="驳回工单" width="400px">
      <el-input v-model="rejectReason" type="textarea" :rows="3" placeholder="请输入驳回原因" />
      <template #footer>
        <el-button @click="rejectDialogVisible = false">取消</el-button>
        <el-button type="warning" @click="handleReject">确定驳回</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'
import { pageOrders, myOrders, createOrder, updateOrder, deleteOrder, assignOrder, completeOrder, rejectOrder } from '@/api/order'
import { deviceOptions as fetchDeviceOptions } from '@/api/device'
import { pageUsers } from '@/api/user'
import { ArrowDown } from '@element-plus/icons-vue'

const store = useUserStore()
const list = ref([])
const total = ref(0)
const loading = ref(false)
const onlyMine = ref(false)
const query = reactive({ title: '', status: '', deviceId: null, current: 1, size: 10 })

const statusOptions = [
  { value: 'pending', label: '待派单' }, { value: 'assigned', label: '维修中' },
  { value: 'completed', label: '已完成' }, { value: 'rejected', label: '已驳回' }
]
const statusLabel = s => statusOptions.find(x => x.value === s)?.label || s
const statusType = s => ({ pending: 'warning', assigned: 'danger', completed: 'success', rejected: 'info' }[s] || '')
const priorityLabel = p => ({ low: '低', normal: '普通', high: '高', urgent: '紧急' }[p] || p)
const priorityType = p => ({ low: 'info', normal: '', high: 'warning', urgent: 'danger' }[p] || '')

const deviceOptions = ref([])
const workerOptions = ref([])

// 表单
const formDialogVisible = ref(false)
const form = reactive({ id: null, title: '', description: '', deviceId: null, priority: 'normal' })
// 派单
const assignDialogVisible = ref(false)
const currentOrder = ref(null)
const assigneeId = ref(null)
// 驳回
const rejectDialogVisible = ref(false)
const rejectReason = ref('')

const isManager = () => store.roles.includes('admin') || store.hasPerm('order:assign')

const canAssign = row => store.hasPerm('order:assign') && (row.status === 'pending' || row.status === 'rejected')
const canReject = row => store.hasPerm('order:reject') && row.status === 'pending'
const canComplete = row => {
  if (!store.hasPerm('order:complete') || row.status !== 'assigned') return false
  return isManager() || row.assigneeId === store.userInfo?.id
}

const loadData = async () => {
  loading.value = true
  try {
    const fn = onlyMine.value ? myOrders : pageOrders
    const params = { ...query }
    if (!onlyMine.value) delete params.deviceIdOnlyMine
    const res = await fn(params)
    list.value = res.data.records
    total.value = res.data.total
  } finally { loading.value = false }
}

const loadDeviceOptions = async () => {
  try { deviceOptions.value = (await fetchDeviceOptions()).data } catch (e) {}
}

const loadWorkers = async () => {
  try {
    const res = await pageUsers({ current: 1, size: 200 })
    workerOptions.value = res.data.records
      .filter(u => u.roleNames && u.roleNames.includes('维修工人'))
      .map(u => ({ id: u.id, label: u.nickname || u.username }))
  } catch (e) {}
}

const openCreateDialog = (row) => {
  Object.assign(form, { id: null, title: '', description: '', deviceId: null, priority: 'normal' })
  if (row) Object.assign(form, { id: row.id, title: row.title, description: row.description, deviceId: row.deviceId, priority: row.priority })
  if (!deviceOptions.value.length) loadDeviceOptions()
  formDialogVisible.value = true
}

const handleSave = async () => {
  if (form.id) await updateOrder(form.id, form)
  else await createOrder(form)
  ElMessage.success(form.id ? '保存成功' : '报修已提交')
  formDialogVisible.value = false
  loadData()
}

const openAssignDialog = (row) => {
  currentOrder.value = row
  assigneeId.value = row.assigneeId
  if (!workerOptions.value.length) loadWorkers()
  assignDialogVisible.value = true
}
const handleAssign = async () => {
  if (!assigneeId.value) { ElMessage.warning('请选择维修人'); return }
  await assignOrder(currentOrder.value.id, assigneeId.value)
  ElMessage.success('派单成功，设备已置为维修中')
  assignDialogVisible.value = false
  loadData()
}

const openRejectDialog = (row) => { currentOrder.value = row; rejectReason.value = ''; rejectDialogVisible.value = true }
const handleReject = async () => {
  if (!rejectReason.value.trim()) { ElMessage.warning('请输入驳回原因'); return }
  await rejectOrder(currentOrder.value.id, rejectReason.value)
  ElMessage.success('已驳回')
  rejectDialogVisible.value = false
  loadData()
}

const handleComplete = async (row) => {
  await ElMessageBox.confirm(`确定完成工单「${row.title}」吗？设备将恢复为正常。`, '提示', { type: 'success' })
  await completeOrder(row.id)
  ElMessage.success('工单已完成')
  loadData()
}

const handleRowCommand = (cmd, row) => {
  if (cmd === 'edit') openCreateDialog(row)
  else if (cmd === 'delete') {
    ElMessageBox.confirm(`确定删除工单「${row.title}」吗？`, '提示', { type: 'warning' })
      .then(() => deleteOrder(row.id)).then(() => { ElMessage.success('删除成功'); loadData() }).catch(() => {})
  }
}

onMounted(() => { loadData(); loadDeviceOptions() })
</script>

<style scoped>
.toolbar { display: flex; gap: 8px; align-items: center; margin-bottom: 12px; flex-wrap: wrap; }
</style>
