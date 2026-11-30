<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api'

const rows = ref([])
const loading = ref(false)
async function load() { loading.value = true; try { rows.value = await api.get('/admin/bookings') } finally { loading.value = false } }
async function cancel(row) {
  await ElMessageBox.confirm(`确定取消用户 #${row.userId} 的预约 #${row.bookingId}？系统会通知用户。`, '管理员取消预约', { type: 'warning' })
  await api.post(`/admin/bookings/${row.bookingId}/cancel`)
  ElMessage.success('预约已取消并通知用户')
  await load()
}
onMounted(load)
</script>

<template><div class="page"><div class="page-heading"><div><p class="eyebrow">BOOKING CONTROL</p><h1>预约管理</h1><p class="muted">查看所有预约，并处理需要管理员取消的订单。</p></div><el-button @click="load">刷新预约</el-button></div><div class="panel" v-loading="loading"><el-table :data="rows"><el-table-column prop="bookingId" label="预约号" width="90" /><el-table-column prop="userId" label="用户" width="90" /><el-table-column prop="courtId" label="场地" width="90" /><el-table-column prop="bookingDate" label="日期" /><el-table-column prop="slotId" label="时段" width="90" /><el-table-column prop="bookingType" label="类型" /><el-table-column prop="status" label="状态" /><el-table-column label="操作" width="110"><template #default="{row}"><el-button v-if="row.status === 'CONFIRMED'" link type="danger" @click="cancel(row)">取消预约</el-button></template></el-table-column><template #empty><el-empty description="暂无预约记录" /></template></el-table></div></div></template>
