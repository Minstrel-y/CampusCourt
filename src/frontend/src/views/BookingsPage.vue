<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api'

const bookings = ref([])
const applications = ref([])
const loading = ref(false)
const busy = ref(false)
const labels = { CONFIRMED: '已确认', CANCELLED: '已取消', COMPLETED: '已完成', PENDING: '待审核', APPROVED: '已通过', REJECTED: '已拒绝', EXPIRED: '已超时', INVALIDATED: '已失效' }
async function load() {
  loading.value = true
  try { [bookings.value, applications.value] = await Promise.all([api.get('/bookings/mine'), api.get('/applications/mine')]) }
  finally { loading.value = false }
}
async function cancel(row) {
  await ElMessageBox.confirm('取消后将释放该时段，确定继续吗？', '取消预约', { type: 'warning' })
  busy.value = true
  try { await api.post(`/bookings/${row.bookingId}/cancel`); ElMessage.success('预约已取消'); await load() }
  finally { busy.value = false }
}
onMounted(load)
</script>

<template>
  <div class="page"><div class="page-heading"><div><p class="eyebrow">MY ACTIVITY</p><h1>我的预约</h1><p class="muted">管理已确认预约，并跟踪特殊申请的审核进度。</p></div><el-button @click="load">刷新记录</el-button></div><div class="stack" v-loading="loading"><section class="panel"><h2>普通及特殊预约</h2><el-table :data="bookings" style="width:100%"><el-table-column prop="bookingId" label="预约号" width="90" /><el-table-column prop="courtId" label="场地编号" width="100" /><el-table-column prop="bookingDate" label="日期" min-width="120" /><el-table-column prop="slotId" label="时段编号" width="100" /><el-table-column label="类型" width="100"><template #default="{row}">{{ row.bookingType === 'NORMAL' ? '普通预约' : '特殊预约' }}</template></el-table-column><el-table-column label="状态" width="110"><template #default="{row}"><el-tag :type="row.status === 'CONFIRMED' ? 'success' : 'info'">{{ labels[row.status] || row.status }}</el-tag></template></el-table-column><el-table-column label="操作" width="110"><template #default="{row}"><el-button v-if="row.status === 'CONFIRMED'" link type="danger" :loading="busy" @click="cancel(row)">取消预约</el-button></template></el-table-column><template #empty><el-empty description="还没有预约，去探索场地吧" /></template></el-table></section><section class="panel"><h2>特殊申请</h2><el-table :data="applications"><el-table-column prop="applicationId" label="申请号" width="100" /><el-table-column prop="expiresAt" label="锁定截止" min-width="190" /><el-table-column label="状态" width="110"><template #default="{row}"><el-tag :type="row.status === 'APPROVED' ? 'success' : row.status === 'PENDING' ? 'warning' : 'info'">{{ labels[row.status] || row.status }}</el-tag></template></el-table-column><el-table-column prop="rejectReason" label="说明" min-width="180" /><template #empty><el-empty description="暂无特殊申请" /></template></el-table></section></div></div>
</template>
