<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api'

const bookings = ref([])
const applications = ref([])
const loading = ref(false)
const busy = ref(false)
const bookingError = ref(false)
const applicationError = ref(false)
const detailVisible = ref(false)
const detailLoading = ref(false)
const bookingDetail = ref(null)
const editVisible = ref(false)
const editFormRef = ref(null)
const editId = ref(null)
const editForm = ref({})
const editItems = ref([])
const courts = ref([])
const editCourtId = ref(null)
const editDate = ref('')
const editSlotId = ref(null)
const editSlots = ref([])
const labels = { CONFIRMED: '已确认', CANCELLED: '已取消', COMPLETED: '已完成', PENDING: '待审核', APPROVED: '已通过', REJECTED: '已拒绝', EXPIRED: '已超时', INVALIDATED: '已失效' }
const editRules = {
  applicantName: [{ required: true, message: '请填写申请人姓名', trigger: 'blur' }],
  contactPhone: [{ required: true, pattern: /^1[3-9]\d{9}$/, message: '请填写有效的联系电话', trigger: 'blur' }],
  activityName: [{ required: true, message: '请填写活动名称', trigger: 'blur' }],
  participantCount: [{ required: true, type: 'number', min: 1, max: 100, message: '参与人数应为 1 到 100 人', trigger: 'change' }],
  applicationReason: [{ required: true, min: 10, max: 1000, message: '申请理由需填写 10 到 1000 字', trigger: 'blur' }],
}
function editable(row) {
  return row.status === 'PENDING' && new Date(row.expiresAt).getTime() > Date.now()
}
function dateDisabled(value) {
  const today = new Date(); today.setHours(0, 0, 0, 0)
  const day = new Date(value); day.setHours(0, 0, 0, 0)
  return day < today || day > new Date(today.getTime() + 7 * 86400000)
}
async function load() {
  loading.value = true
  bookingError.value = false
  applicationError.value = false
  try {
    const [bookingResult, applicationResult] = await Promise.allSettled([
      api.get('/bookings/mine'), api.get('/applications/mine'),
    ])
    if (bookingResult.status === 'fulfilled') bookings.value = bookingResult.value
    else bookingError.value = true
    if (applicationResult.status === 'fulfilled') applications.value = applicationResult.value
    else applicationError.value = true
  } finally { loading.value = false }
}
async function cancelBooking(row) {
  const confirmed = await ElMessageBox.confirm('取消后将释放该时段，确定继续吗？', '取消预约', { type: 'warning' }).catch(() => false)
  if (!confirmed) return
  busy.value = true
  try { await api.post(`/bookings/${row.bookingId}/cancel`); ElMessage.success('预约已取消'); await load() }
  finally { busy.value = false }
}
async function openBookingDetail(row) {
  bookingDetail.value = null
  detailVisible.value = true
  detailLoading.value = true
  try { bookingDetail.value = await api.get(`/bookings/${row.bookingId}`) }
  catch { detailVisible.value = false }
  finally { detailLoading.value = false }
}
async function cancelApplication(row) {
  const confirmed = await ElMessageBox.confirm('取消后将释放申请锁定的全部时段，确定继续吗？', '取消特殊申请', { type: 'warning' }).catch(() => false)
  if (!confirmed) return
  busy.value = true
  try { await api.post(`/applications/${row.applicationId}/cancel`); ElMessage.success('特殊申请已取消'); await load() }
  finally { busy.value = false }
}
async function openEdit(row) {
  busy.value = true
  try {
    const [details, courtList] = await Promise.all([
      api.get(`/applications/${row.applicationId}/items`), api.get('/courts'),
    ])
    editId.value = row.applicationId
    editForm.value = {
      applicantName: row.applicantName || '', contactPhone: row.contactPhone || '',
      organization: row.organization || '', activityName: row.activityName || '',
      participantCount: row.participantCount || 1, applicationReason: row.applicationReason || '',
    }
    editItems.value = details.map(({ courtId, bookingDate, slotId }) => ({ courtId, bookingDate, slotId }))
    courts.value = courtList
    editCourtId.value = null
    editDate.value = ''
    editSlotId.value = null
    editSlots.value = []
    editVisible.value = true
  } finally { busy.value = false }
}
async function loadEditSlots() {
  editSlotId.value = null
  editSlots.value = []
  if (!editCourtId.value || !editDate.value) return
  editSlots.value = await api.get(`/courts/${editCourtId.value}/slots`, { params: { date: editDate.value } })
}
function addEditSlot() {
  const slot = editSlots.value.find(value => value.slotId === editSlotId.value)
  if (!slot || slot.status !== 'AVAILABLE') return ElMessage.warning('请选择可预约时段')
  const item = { courtId: editCourtId.value, bookingDate: editDate.value, slotId: editSlotId.value }
  if (editItems.value.some(value => value.courtId === item.courtId && value.bookingDate === item.bookingDate && value.slotId === item.slotId)) return ElMessage.info('该时段已在申请中')
  editItems.value.push(item)
  editSlotId.value = null
}
async function saveEdit() {
  const valid = await editFormRef.value.validate().catch(() => false)
  if (!valid) return
  if (editItems.value.length < 2) return ElMessage.warning('特殊申请至少包含两个时段')
  busy.value = true
  try {
    await api.put(`/applications/${editId.value}`, { ...editForm.value, items: editItems.value })
    editVisible.value = false
    ElMessage.success('特殊申请已更新')
    await load()
  } finally { busy.value = false }
}
function courtName(id) { return courts.value.find(court => court.courtId === id)?.courtName || `场地 ${id}` }
onMounted(load)
</script>

<template>
  <div class="page">
    <div class="page-heading"><div><p class="eyebrow">MY ACTIVITY</p><h1>我的预约</h1><p class="muted">管理已确认预约，并跟踪特殊申请的审核进度。</p></div><el-button @click="load">刷新记录</el-button></div>
    <div class="stack" v-loading="loading">
      <section class="panel"><h2>普通及特殊预约</h2>
        <el-alert v-if="bookingError" title="预约记录加载失败，请重试" type="error" :closable="false" show-icon style="margin-bottom:16px" />
        <el-table :data="bookings" style="width:100%">
          <el-table-column prop="bookingId" label="预约号" width="90" /><el-table-column prop="courtId" label="场地编号" width="100" /><el-table-column prop="bookingDate" label="日期" min-width="120" /><el-table-column prop="slotId" label="时段编号" width="100" />
          <el-table-column label="类型" width="100"><template #default="{row}">{{ row.bookingType === 'NORMAL' ? '普通预约' : '特殊预约' }}</template></el-table-column>
          <el-table-column label="状态" width="110"><template #default="{row}"><el-tag :type="row.status === 'CONFIRMED' ? 'success' : 'info'">{{ labels[row.status] || row.status }}</el-tag></template></el-table-column>
          <el-table-column label="操作" width="175"><template #default="{row}"><el-button link type="primary" @click="openBookingDetail(row)">查看详情</el-button><el-button v-if="row.status === 'CONFIRMED'" link type="danger" :loading="busy" @click="cancelBooking(row)">取消预约</el-button></template></el-table-column>
          <template #empty><el-empty v-if="!bookingError" description="还没有预约，去探索场地吧" /></template>
        </el-table>
      </section>
      <section class="panel"><h2>特殊申请</h2>
        <el-alert v-if="applicationError" title="特殊申请加载失败，请重试" type="error" :closable="false" show-icon style="margin-bottom:16px" />
        <el-table :data="applications">
          <el-table-column prop="applicationId" label="申请号" width="100" /><el-table-column prop="activityName" label="活动名称" min-width="150" /><el-table-column prop="participantCount" label="人数" width="80" /><el-table-column prop="applicationReason" label="申请理由" min-width="220" show-overflow-tooltip /><el-table-column prop="expiresAt" label="锁定截止" min-width="190" />
          <el-table-column label="状态" width="110"><template #default="{row}"><el-tag :type="row.status === 'APPROVED' ? 'success' : row.status === 'PENDING' ? 'warning' : 'info'">{{ labels[row.status] || row.status }}</el-tag></template></el-table-column>
          <el-table-column prop="rejectReason" label="说明" min-width="150" />
          <el-table-column label="操作" width="145"><template #default="{row}"><template v-if="editable(row)"><el-button link type="primary" :disabled="busy" @click="openEdit(row)">编辑</el-button><el-button link type="danger" :disabled="busy" @click="cancelApplication(row)">取消</el-button></template></template></el-table-column>
          <template #empty><el-empty v-if="!applicationError" description="暂无特殊申请" /></template>
        </el-table>
      </section>
    </div>
    <el-dialog v-model="detailVisible" title="预约详情" width="min(540px, 96vw)">
      <div v-loading="detailLoading" style="min-height:120px">
        <el-descriptions v-if="bookingDetail" :column="1" border>
          <el-descriptions-item label="预约号">{{ bookingDetail.bookingId }}</el-descriptions-item>
          <el-descriptions-item label="预约类型">{{ bookingDetail.bookingType === 'SPECIAL' ? '特殊预约' : '普通预约' }}</el-descriptions-item>
          <el-descriptions-item label="场地">{{ bookingDetail.courtName }}（{{ bookingDetail.courtLocation }}）</el-descriptions-item>
          <el-descriptions-item label="日期">{{ bookingDetail.bookingDate }}</el-descriptions-item>
          <el-descriptions-item label="时间">{{ bookingDetail.startTime?.slice(0, 5) }}—{{ bookingDetail.endTime?.slice(0, 5) }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ labels[bookingDetail.status] || bookingDetail.status }}</el-descriptions-item>
          <template v-if="bookingDetail.bookingType === 'SPECIAL'">
            <el-descriptions-item label="特殊申请号">{{ bookingDetail.applicationId }}</el-descriptions-item>
            <el-descriptions-item label="申请人">{{ bookingDetail.applicantName || '历史申请未填写' }}</el-descriptions-item>
            <el-descriptions-item label="联系电话">{{ bookingDetail.contactPhone || '历史申请未填写' }}</el-descriptions-item>
            <el-descriptions-item label="所属单位">{{ bookingDetail.organization || '未填写' }}</el-descriptions-item>
            <el-descriptions-item label="活动名称">{{ bookingDetail.activityName || '历史申请未填写' }}</el-descriptions-item>
            <el-descriptions-item label="参与人数">{{ bookingDetail.participantCount == null ? '历史申请未填写' : `${bookingDetail.participantCount} 人` }}</el-descriptions-item>
            <el-descriptions-item label="申请理由">{{ bookingDetail.applicationReason || '历史申请未填写' }}</el-descriptions-item>
            <el-descriptions-item label="申请提交时间">{{ bookingDetail.applicationCreatedAt || '—' }}</el-descriptions-item>
          </template>
          <el-descriptions-item label="创建时间">{{ bookingDetail.createdAt || '—' }}</el-descriptions-item>
          <el-descriptions-item v-if="bookingDetail.cancelledAt" label="取消时间">{{ bookingDetail.cancelledAt }}</el-descriptions-item>
        </el-descriptions>
      </div>
      <template #footer><el-button @click="detailVisible = false">关闭</el-button></template>
    </el-dialog>
    <el-dialog v-model="editVisible" title="编辑特殊预约申请" width="min(680px, 96vw)" :close-on-click-modal="false">
      <el-form ref="editFormRef" :model="editForm" :rules="editRules" label-position="top">
        <el-form-item label="申请人姓名" prop="applicantName"><el-input v-model.trim="editForm.applicantName" maxlength="50" /></el-form-item>
        <el-form-item label="联系电话" prop="contactPhone"><el-input v-model.trim="editForm.contactPhone" maxlength="11" /></el-form-item>
        <el-form-item label="所属单位（选填）" prop="organization"><el-input v-model.trim="editForm.organization" maxlength="100" /></el-form-item>
        <el-form-item label="活动名称" prop="activityName"><el-input v-model.trim="editForm.activityName" maxlength="100" /></el-form-item>
        <el-form-item label="参与人数" prop="participantCount"><el-input-number v-model="editForm.participantCount" :min="1" :max="100" /></el-form-item>
        <el-form-item label="申请理由" prop="applicationReason"><el-input v-model.trim="editForm.applicationReason" type="textarea" :rows="4" maxlength="1000" show-word-limit /></el-form-item>
      </el-form>
      <h3>申请时段（至少 2 个）</h3>
      <div style="display:flex; gap:8px; flex-wrap:wrap; margin-bottom:16px"><el-tag v-for="(item, index) in editItems" :key="`${item.courtId}-${item.bookingDate}-${item.slotId}`" closable @close="editItems.splice(index, 1)">{{ courtName(item.courtId) }} · {{ item.bookingDate }} · 时段 {{ item.slotId }}</el-tag></div>
      <div style="display:flex; gap:8px; flex-wrap:wrap; align-items:center">
        <el-select v-model="editCourtId" placeholder="选择场地" style="width:145px" @change="loadEditSlots"><el-option v-for="court in courts.filter(value => value.status !== 'DISABLED')" :key="court.courtId" :label="court.courtName" :value="court.courtId" /></el-select>
        <el-date-picker v-model="editDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" :disabled-date="dateDisabled" style="width:160px" @change="loadEditSlots" />
        <el-select v-model="editSlotId" placeholder="选择时段" style="width:160px"><el-option v-for="slot in editSlots.filter(value => value.status === 'AVAILABLE')" :key="slot.slotId" :label="`${slot.startTime?.slice(0, 5)}–${slot.endTime?.slice(0, 5)}`" :value="slot.slotId" /></el-select>
        <el-button @click="addEditSlot">添加时段</el-button>
      </div>
      <template #footer><el-button @click="editVisible = false">关闭</el-button><el-button type="primary" :loading="busy" @click="saveEdit">保存修改</el-button></template>
    </el-dialog>
  </div>
</template>
