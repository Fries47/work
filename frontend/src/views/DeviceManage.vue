<template>
  <div>
    <el-card>
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="设备编码/名称" clearable style="width:200px" @keyup.enter="loadData" />
        <el-select v-model="query.status" placeholder="状态" clearable style="width:140px">
          <el-option label="正常" value="normal" />
          <el-option label="维修中" value="maintain" />
          <el-option label="停用" value="stop" />
        </el-select>
        <el-button type="primary" @click="loadData">查询</el-button>
        <el-button v-if="store.hasPerm('device:create')" type="success" @click="openDialog()">新增设备</el-button>
      </div>

      <el-table :data="list" border stripe v-loading="loading">
        <el-table-column prop="deviceCode" label="设备编码" width="120" />
        <el-table-column prop="deviceName" label="设备名称" />
        <el-table-column prop="deviceType" label="类型" width="110" />
        <el-table-column prop="deviceModel" label="型号" width="130" />
        <el-table-column prop="manufacturer" label="制造商" width="120" />
        <el-table-column prop="workshop" label="车间" width="100" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button v-if="store.hasPerm('device:update')" size="small" @click="openDialog(row)">编辑</el-button>
            <el-button v-if="store.hasPerm('device:delete')" size="small" type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination style="margin-top:12px" background layout="total, prev, pager, next"
        :total="total" :current-page="query.current" :page-size="query.size" @current-change="p => { query.current = p; loadData() }" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑设备' : '新增设备'" width="500px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="设备编码" required>
          <el-input v-model="form.deviceCode" :disabled="!!form.id" />
        </el-form-item>
        <el-form-item label="设备名称" required>
          <el-input v-model="form.deviceName" />
        </el-form-item>
        <el-form-item label="类型"><el-input v-model="form.deviceType" /></el-form-item>
        <el-form-item label="型号"><el-input v-model="form.deviceModel" /></el-form-item>
        <el-form-item label="制造商"><el-input v-model="form.manufacturer" /></el-form-item>
        <el-form-item label="车间"><el-input v-model="form.workshop" /></el-form-item>
        <el-form-item label="位置"><el-input v-model="form.location" /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" style="width:100%">
            <el-option label="正常" value="normal" />
            <el-option label="维修中" value="maintain" />
            <el-option label="停用" value="stop" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'
import { pageDevices, createDevice, updateDevice, deleteDevice } from '@/api/device'

const store = useUserStore()
const list = ref([])
const total = ref(0)
const loading = ref(false)
const dialogVisible = ref(false)
const query = reactive({ keyword: '', status: '', current: 1, size: 10 })
const form = reactive({ id: null, deviceCode: '', deviceName: '', deviceType: '', deviceModel: '', manufacturer: '', workshop: '', location: '', status: 'normal', remark: '' })

const statusLabel = s => ({ normal: '正常', maintain: '维修中', stop: '停用' }[s] || s)
const statusType = s => ({ normal: 'success', maintain: 'warning', stop: 'info' }[s] || '')

const loadData = async () => {
  loading.value = true
  try {
    const res = await pageDevices(query)
    list.value = res.data.records
    total.value = res.data.total
  } finally { loading.value = false }
}

const resetForm = () => Object.assign(form, { id: null, deviceCode: '', deviceName: '', deviceType: '', deviceModel: '', manufacturer: '', workshop: '', location: '', status: 'normal', remark: '' })

const openDialog = (row) => {
  resetForm()
  if (row) Object.assign(form, row)
  dialogVisible.value = true
}

const handleSave = async () => {
  if (form.id) await updateDevice(form.id, form)
  else await createDevice(form)
  ElMessage.success('保存成功')
  dialogVisible.value = false
  loadData()
}

const handleDelete = async (row) => {
  await ElMessageBox.confirm(`确定删除设备「${row.deviceName}」吗？`, '提示', { type: 'warning' })
  await deleteDevice(row.id)
  ElMessage.success('删除成功')
  loadData()
}

onMounted(loadData)
</script>

<style scoped>
.toolbar { display: flex; gap: 8px; margin-bottom: 12px; }
</style>
