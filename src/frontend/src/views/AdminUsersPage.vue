<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api'

const users = ref([])
const loading = ref(false)
async function load() { loading.value = true; try { users.value = await api.get('/admin/users') } finally { loading.value = false } }
async function changeRole(row) {
  const role = row.role === 'USER' ? 'INSPECTOR' : 'USER'
  await ElMessageBox.confirm(`确定将 ${row.userName} 设为${role === 'INSPECTOR' ? '检查员' : '普通用户'}？`, '修改身份')
  await api.post(`/admin/users/${row.userId}/role`, { role })
  ElMessage.success('身份已更新')
  await load()
}
async function changeStatus(row) {
  const status = row.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
  await ElMessageBox.confirm(`确定${status === 'DISABLED' ? '禁用' : '启用'} ${row.userName}？`, '修改状态')
  await api.post(`/admin/users/${row.userId}/status`, { status })
  ElMessage.success('账号状态已更新')
  await load()
}
onMounted(load)
</script>

<template><div class="page"><div class="page-heading"><div><p class="eyebrow">ACCESS MANAGEMENT</p><h1>账号管理</h1><p class="muted">公开注册均为普通用户；检查员权限由管理员授予。</p></div><el-button @click="load">刷新账号</el-button></div><div class="panel" v-loading="loading"><el-table :data="users"><el-table-column prop="userId" label="编号" width="85" /><el-table-column prop="userName" label="用户名" /><el-table-column prop="phone" label="电话" /><el-table-column label="身份"><template #default="{row}">{{ { USER:'普通用户', INSPECTOR:'检查员', ADMIN:'管理员' }[row.role] || row.role }}</template></el-table-column><el-table-column label="状态"><template #default="{row}"><el-tag :type="row.status === 'ACTIVE' ? 'success' : 'info'">{{ row.status === 'ACTIVE' ? '正常' : '禁用' }}</el-tag></template></el-table-column><el-table-column label="操作" width="190"><template #default="{row}"><template v-if="row.role !== 'ADMIN'"><el-button link type="primary" @click="changeRole(row)">{{ row.role === 'USER' ? '设为检查员' : '设为普通用户' }}</el-button><el-button link type="danger" @click="changeStatus(row)">{{ row.status === 'ACTIVE' ? '禁用' : '启用' }}</el-button></template></template></el-table-column><template #empty><el-empty description="暂无账号" /></template></el-table></div></div></template>
