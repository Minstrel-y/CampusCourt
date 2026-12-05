<script setup>
import { reactive, ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api'

const active = ref('overview')
const loading = ref(false)
const busy = ref(false)
const courts = ref([])
const bookings = ref([])
const applications = ref([])
const faults = ref([])
const maintenances = ref([])
const rules = ref([])
const restrictions = ref([])
const editingCourt = ref(null)
const selectedCourt = ref(null)
const courtForm = reactive({ courtName: '', location: '', description: '' })
const ruleForm = reactive({ weekday: 1, startTime: '08:00:00', endTime: '20:00:00' })
const restrictionForm = reactive({ startAt: '', endAt: '', reason: '', restrictionType: 'SPECIAL_DATE' })
const maintenanceForm = reactive({ inspectionId: null, startTime: '', endTime: '', description: '' })
const selectedFault = ref(null)
const extendingMaintenance = ref(null)
const extensionForm = reactive({ expectedEndTime: '', newEndTime: '', reason: '' })
const selectedInspections = ref([])
const applicationItems = ref({})
const selectedApplication = ref(null)
const stats = computed(() => ({ normal: courts.value.filter(x => x.status !== 'DISABLED').length, active: bookings.value.filter(x => x.status === 'CONFIRMED').length, pending: applications.value.length, faults: faults.value.filter(x => ['PENDING_INSPECTION','PENDING_ADMIN','MAINTENANCE'].includes(x.status)).length }))

async function load() {
  loading.value = true
  try {
    [courts.value, bookings.value, applications.value, faults.value, maintenances.value] = await Promise.all([
      api.get('/courts'), api.get('/admin/bookings'), api.get('/applications/pending'), api.get('/faults'), api.get('/faults/maintenance'),
    ])
  } finally { loading.value = false }
}
async function saveCourt() {
  busy.value = true
  try {
    if (editingCourt.value === 'new') await api.post('/admin/courts', courtForm)
    else await api.put(`/admin/courts/${editingCourt.value.courtId}`, courtForm)
    ElMessage.success('场地信息已保存')
    editingCourt.value = null
    await load()
  } finally { busy.value = false }
}
function editCourt(court) {
  Object.assign(courtForm, court ? { courtName: court.courtName, location: court.location, description: court.description || '' } : { courtName: '', location: '', description: '' })
  editingCourt.value = court || 'new'
}
async function chooseCourt(court) {
  selectedCourt.value = court
  ;[rules.value, restrictions.value] = await Promise.all([
    api.get(`/admin/courts/${court.courtId}/rules`), api.get(`/admin/courts/${court.courtId}/restrictions`),
  ])
}
async function addRule() {
  busy.value = true
  try { await api.post(`/admin/courts/${selectedCourt.value.courtId}/rules`, ruleForm); ElMessage.success('开放规则已添加'); await chooseCourt(selectedCourt.value) }
  finally { busy.value = false }
}
async function deactivateRule(id) {
  await api.post(`/admin/courts/rules/${id}/deactivate`)
  ElMessage.success('规则已停用')
  await chooseCourt(selectedCourt.value)
}
async function addRestriction() {
  if (!restrictionForm.startAt || !restrictionForm.endAt || !restrictionForm.reason) return ElMessage.warning('请完整填写限制时段')
  busy.value = true
  try { await api.post(`/admin/courts/${selectedCourt.value.courtId}/restrictions`, restrictionForm); ElMessage.success('时段限制已添加'); await chooseCourt(selectedCourt.value) }
  finally { busy.value = false }
}
async function releaseRestriction(id) {
  await api.post(`/admin/courts/restrictions/${id}/release`)
  ElMessage.success('限制已解除')
  await chooseCourt(selectedCourt.value)
}
async function showApplication(row) {
  applicationItems.value[row.applicationId] = await api.get(`/applications/${row.applicationId}/items`)
  selectedApplication.value = row
}
async function review(row, approved) {
  let reason = null
  if (!approved) {
    const result = await ElMessageBox.prompt('请输入拒绝原因', '拒绝特殊申请', { inputPattern: /\S+/, inputErrorMessage: '原因不能为空' })
    reason = result.value
  } else await ElMessageBox.confirm(`确认通过申请 #${row.applicationId}？`, '审核申请')
  busy.value = true
  try { const result = await api.post(`/applications/${row.applicationId}/review`, { approved, reason }); ElMessage.success(`申请状态：${result.status}`); selectedApplication.value = null; await load() }
  finally { busy.value = false }
}
async function chooseFault(row) {
  selectedFault.value = row
  selectedInspections.value = await api.get(`/faults/${row.reportId}/inspections`)
  maintenanceForm.inspectionId = selectedInspections.value[0]?.inspectionId || null
}
async function confirmMaintenance() {
  if (!maintenanceForm.inspectionId || !maintenanceForm.startTime || !maintenanceForm.endTime) return ElMessage.warning('请选择核查记录和维修时间')
  await ElMessageBox.confirm('正式维修将取消时间重叠的预约并通知用户，确定执行吗？', '确认维修', { type: 'warning' })
  busy.value = true
  try { await api.post('/faults/maintenance', maintenanceForm); ElMessage.success('维修已确认，受影响预约已处理'); selectedFault.value = null; await load() }
  finally { busy.value = false }
}
async function rejectMaintenance(row) {
  const answer = await ElMessageBox.prompt(`请说明故障申报 #${row.reportId} 不需要正式维修的原因`, '不确认维修', {
    inputPattern: /\S+/,
    inputErrorMessage: '请填写处理意见',
  }).catch(() => null)
  if (!answer) return
  busy.value = true
  try {
    await api.post(`/faults/${row.reportId}/reject-maintenance`, { reason: answer.value })
    ElMessage.success('已记录处理意见，本次不限制场地时段')
    selectedFault.value = null
    await load()
  } finally { busy.value = false }
}
async function completeMaintenance(row) {
  await ElMessageBox.confirm('确认维修已完成并解除本次维修时段限制？', '完成维修')
  busy.value = true
  try { await api.post(`/faults/maintenance/${row.maintenanceId}/complete`); ElMessage.success('本次维修时段限制已解除'); await load() }
  finally { busy.value = false }
}
function openExtendMaintenance(row) {
  extendingMaintenance.value = row
  extensionForm.expectedEndTime = row.endTime
  extensionForm.newEndTime = ''
  extensionForm.reason = ''
}
async function submitExtension() {
  if (!extensionForm.newEndTime || !extensionForm.reason.trim()) return ElMessage.warning('请填写新的截止时间和延期原因')
  if (new Date(extensionForm.newEndTime).getTime() <= new Date(extensionForm.expectedEndTime).getTime()
      || new Date(extensionForm.newEndTime).getTime() <= Date.now()) return ElMessage.warning('新截止时间必须晚于原截止时间且在未来')
  const confirmed = await ElMessageBox.confirm('延期新增时段内的有效预约会被取消，待审核特殊申请会失效。确定延长吗？', '确认维修延期', { type: 'warning' }).catch(() => false)
  if (!confirmed) return
  busy.value = true
  try {
    await api.put(`/faults/maintenance/${extendingMaintenance.value.maintenanceId}/end-time`, extensionForm)
    ElMessage.success('维修时间已延长，新增受影响预约已处理')
    extendingMaintenance.value = null
    await load()
  } finally { busy.value = false }
}
onMounted(load)
</script>

<template><div class="page"><div class="page-heading"><div><p class="eyebrow">OPERATIONS CENTER</p><h1>场馆管理</h1><p class="muted">管理场地、开放时段、特殊申请与维修流程。</p></div><el-button @click="load">刷新数据</el-button></div><div class="stat-grid"><div class="stat-card"><span>可预约场地</span><b>{{ stats.normal }}</b><small>个场地</small></div><div class="stat-card"><span>有效预约</span><b>{{ stats.active }}</b><small>条记录</small></div><div class="stat-card"><span>待审核申请</span><b>{{ stats.pending }}</b><small>件申请</small></div><div class="stat-card"><span>进行中故障</span><b>{{ stats.faults }}</b><small>件事项</small></div></div><el-tabs v-model="active" class="admin-tabs" v-loading="loading"><el-tab-pane label="概览" name="overview"><div class="panel"><h2>今日待办</h2><p class="muted">{{ stats.pending }} 件特殊申请待审核，{{ faults.filter(x => x.status === 'PENDING_ADMIN').length }} 件故障等待维修确认。</p><p class="muted">管理员确认后仅限制指定维修时间内的时段，并取消时间重叠的已有预约。</p></div></el-tab-pane><el-tab-pane label="场地与开放规则" name="courts"><div class="panel"><div class="panel-head"><h2>场地管理</h2><el-button type="primary" @click="editCourt(null)">新增场地</el-button></div><el-table :data="courts"><el-table-column prop="courtId" label="编号" width="80" /><el-table-column prop="courtName" label="场地" /><el-table-column prop="location" label="位置" /><el-table-column prop="status" label="状态" /><el-table-column label="操作" width="200"><template #default="{row}"><el-button link @click="editCourt(row)">编辑</el-button><el-button link type="primary" @click="chooseCourt(row)">规则与限制</el-button></template></el-table-column></el-table></div><div v-if="selectedCourt" class="panel"><h2>{{ selectedCourt.courtName }} · 开放规则</h2><div class="toolbar"><el-select v-model="ruleForm.weekday" style="width:115px"><el-option v-for="(day,i) in ['周一','周二','周三','周四','周五','周六','周日']" :key="i" :label="day" :value="i+1" /></el-select><el-time-picker v-model="ruleForm.startTime" value-format="HH:mm:ss" format="HH:mm" placeholder="开始时间" /><el-time-picker v-model="ruleForm.endTime" value-format="HH:mm:ss" format="HH:mm" placeholder="结束时间" /><el-button type="primary" :loading="busy" @click="addRule">添加规则</el-button></div><el-table :data="rules"><el-table-column prop="weekday" label="星期" width="70" /><el-table-column prop="startTime" label="开始" /><el-table-column prop="endTime" label="结束" /><el-table-column prop="status" label="状态" /><el-table-column label="操作"><template #default="{row}"><el-button v-if="row.status === 'ACTIVE'" link type="danger" @click="deactivateRule(row.ruleId)">停用</el-button></template></el-table-column></el-table><h2 class="subheading">特殊日期与时段限制</h2><div class="toolbar"><el-select v-model="restrictionForm.restrictionType" style="width:125px"><el-option label="特殊日期" value="SPECIAL_DATE" /><el-option label="手动限制" value="MANUAL" /></el-select><el-date-picker v-model="restrictionForm.startAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" placeholder="开始时间" /><el-date-picker v-model="restrictionForm.endAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" placeholder="结束时间" /><el-input v-model="restrictionForm.reason" placeholder="原因" style="width:180px" /><el-button type="primary" :loading="busy" @click="addRestriction">添加限制</el-button></div><el-table :data="restrictions"><el-table-column prop="startAt" label="开始" min-width="170" /><el-table-column prop="endAt" label="结束" min-width="170" /><el-table-column prop="reason" label="原因" /><el-table-column prop="status" label="状态" width="95" /><el-table-column label="操作" width="80"><template #default="{row}"><el-button v-if="row.status === 'ACTIVE' && row.restrictionType !== 'MAINTENANCE'" link type="danger" @click="releaseRestriction(row.restrictionId)">解除</el-button></template></el-table-column></el-table></div></el-tab-pane><el-tab-pane label="全部预约" name="bookings"><div class="panel"><h2>预约记录</h2><el-table :data="bookings"><el-table-column prop="bookingId" label="编号" width="80" /><el-table-column prop="userId" label="用户" width="80" /><el-table-column prop="courtId" label="场地" width="80" /><el-table-column prop="bookingDate" label="日期" /><el-table-column prop="slotId" label="时段" width="80" /><el-table-column prop="bookingType" label="类型" /><el-table-column prop="status" label="状态" /></el-table></div></el-tab-pane><el-tab-pane label="特殊申请" name="applications">
  <div class="panel"><h2>待审核申请</h2>
    <el-table :data="applications">
      <el-table-column prop="applicationId" label="编号" width="75" />
      <el-table-column prop="applicantName" label="申请人" min-width="100" />
      <el-table-column prop="activityName" label="活动名称" min-width="140" show-overflow-tooltip />
      <el-table-column prop="participantCount" label="人数" width="70" />
      <el-table-column prop="applicationReason" label="申请理由" min-width="200" show-overflow-tooltip />
      <el-table-column prop="expiresAt" label="锁定截止" min-width="170" />
      <el-table-column label="申请书" width="90"><template #default="{row}"><el-button link type="primary" @click="showApplication(row)">查看</el-button></template></el-table-column>
      <el-table-column label="操作" width="150"><template #default="{row}"><el-button link type="primary" :disabled="busy" @click="review(row,true)">通过</el-button><el-button link type="danger" :disabled="busy" @click="review(row,false)">拒绝</el-button></template></el-table-column>
      <template #empty><el-empty description="暂无待审核申请" /></template>
    </el-table>
  </div>
</el-tab-pane><el-tab-pane label="故障与维修" name="maintenance"><div class="panel"><h2>故障申报</h2><el-table :data="faults"><el-table-column prop="reportId" label="编号" width="80" /><el-table-column prop="courtId" label="场地" width="80" /><el-table-column prop="faultType" label="类型" /><el-table-column prop="description" label="描述" min-width="170" /><el-table-column prop="status" label="状态" /><el-table-column label="操作" width="210"><template #default="{row}"><template v-if="row.status === 'PENDING_ADMIN'"><el-button link type="primary" :disabled="busy" @click="chooseFault(row)">确认维修</el-button><el-button link type="danger" :disabled="busy" @click="rejectMaintenance(row)">不确认维修</el-button></template></template></el-table-column></el-table></div><div class="panel"><h2>维修记录</h2><el-table :data="maintenances"><el-table-column prop="maintenanceId" label="编号" width="80" /><el-table-column prop="courtId" label="场地" width="80" /><el-table-column prop="startTime" label="开始" /><el-table-column prop="endTime" label="预计结束" /><el-table-column prop="status" label="状态" /><el-table-column label="操作" width="200"><template #default="{row}"><template v-if="row.status === 'IN_PROGRESS'"><el-button link type="primary" :disabled="busy" @click="openExtendMaintenance(row)">延长维修</el-button><el-button link :disabled="busy" @click="completeMaintenance(row)">确认完成</el-button></template></template></el-table-column></el-table></div></el-tab-pane></el-tabs><el-dialog :model-value="!!editingCourt" @update:model-value="value => { if (!value) editingCourt = null }" title="场地信息" width="min(480px,95vw)"><el-form label-position="top"><el-form-item label="场地名称"><el-input v-model="courtForm.courtName" maxlength="20" /></el-form-item><el-form-item label="位置"><el-input v-model="courtForm.location" maxlength="20" /></el-form-item><el-form-item label="说明"><el-input v-model="courtForm.description" type="textarea" /></el-form-item></el-form><template #footer><el-button @click="editingCourt = null">取消</el-button><el-button type="primary" :loading="busy" @click="saveCourt">保存</el-button></template></el-dialog><el-dialog :model-value="!!selectedFault" @update:model-value="value => { if (!value) selectedFault = null }" title="确认正式维修" width="min(520px,95vw)"><p v-if="selectedFault">场地 #{{ selectedFault.courtId }} · 故障 #{{ selectedFault.reportId }} · {{ selectedFault.faultType }}：{{ selectedFault.description }}</p><p v-for="item in selectedInspections" :key="item.inspectionId" class="muted">核查 #{{ item.inspectionId }} · {{ item.result }} · {{ item.description }}</p><el-form label-position="top"><el-form-item label="核查记录"><el-select v-model="maintenanceForm.inspectionId" style="width:100%"><el-option v-for="item in selectedInspections" :key="item.inspectionId" :label="`#${item.inspectionId} · ${item.result}`" :value="item.inspectionId" /></el-select></el-form-item><el-form-item label="维修开始"><el-date-picker v-model="maintenanceForm.startTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" style="width:100%" /></el-form-item><el-form-item label="预计结束"><el-date-picker v-model="maintenanceForm.endTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" style="width:100%" /></el-form-item><el-form-item label="维修说明"><el-input v-model="maintenanceForm.description" type="textarea" /></el-form-item></el-form><template #footer><el-button @click="selectedFault = null">取消</el-button><el-button type="primary" :loading="busy" @click="confirmMaintenance">确认维修并处理受影响预约</el-button></template></el-dialog><el-dialog :model-value="!!extendingMaintenance" @update:model-value="value => { if (!value) extendingMaintenance = null }" title="延长维修时间" width="min(520px,95vw)">
  <p v-if="extendingMaintenance">维修 #{{ extendingMaintenance.maintenanceId }} · 场地 #{{ extendingMaintenance.courtId }}</p>
  <el-form label-position="top">
    <el-form-item label="原截止时间"><el-input :model-value="extensionForm.expectedEndTime" disabled /></el-form-item>
    <el-form-item label="新截止时间"><el-date-picker v-model="extensionForm.newEndTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" style="width:100%" /></el-form-item>
    <el-form-item label="延期原因"><el-input v-model.trim="extensionForm.reason" type="textarea" :rows="3" maxlength="255" show-word-limit /></el-form-item>
    <el-alert title="只扩大本次维修的限制时段；新增重叠预约和待审核申请将按维修规则处理。" type="warning" :closable="false" show-icon />
  </el-form>
  <template #footer><el-button @click="extendingMaintenance = null">取消</el-button><el-button type="primary" :loading="busy" @click="submitExtension">确认延长</el-button></template>
</el-dialog><el-dialog :model-value="!!selectedApplication" @update:model-value="value => { if (!value) selectedApplication = null }" title="特殊预约申请书" width="min(640px, 96vw)">
  <template v-if="selectedApplication">
    <p><b>申请编号：</b>{{ selectedApplication.applicationId }}　<b>登录用户 ID：</b>{{ selectedApplication.userId }}</p>
    <p><b>申请人：</b>{{ selectedApplication.applicantName || '旧申请未填写' }}　<b>联系电话：</b>{{ selectedApplication.contactPhone || '未填写' }}</p>
    <p><b>所属单位：</b>{{ selectedApplication.organization || '未填写' }}　<b>参与人数：</b>{{ selectedApplication.participantCount ?? '未填写' }}</p>
    <p><b>活动名称：</b>{{ selectedApplication.activityName || '旧申请未填写' }}</p>
    <p><b>申请理由：</b>{{ selectedApplication.applicationReason || '旧申请未填写' }}</p>
    <p><b>提交时间：</b>{{ selectedApplication.createdAt }}　<b>审核截止：</b>{{ selectedApplication.expiresAt }}</p>
    <p><b>申请时段：</b></p>
    <p v-for="item in applicationItems[selectedApplication.applicationId] || []" :key="item.itemId">场地 #{{ item.courtId }} · {{ item.bookingDate }} · 时段 #{{ item.slotId }}</p>
  </template>
  <template #footer><el-button @click="selectedApplication = null">关闭</el-button><el-button type="danger" :disabled="busy" @click="review(selectedApplication,false)">拒绝</el-button><el-button type="primary" :disabled="busy" @click="review(selectedApplication,true)">通过</el-button></template>
</el-dialog></div></template>

<style scoped>.stat-grid{display:grid;grid-template-columns:repeat(4,1fr);gap:14px;margin:25px 0}.stat-card{background:#e7f1e9;border-radius:16px;padding:20px 23px}.stat-card:nth-child(2){background:#e5eef1}.stat-card:nth-child(3){background:#eff1dc}.stat-card:nth-child(4){background:#f4e9de}.stat-card span{display:block;color:#58776a;font-size:12px}.stat-card b{font-size:38px;line-height:1.3;color:#183a3a}.stat-card small{display:block;color:#7e9889}.admin-tabs{margin-top:28px}.panel-head{display:flex;justify-content:space-between;align-items:center}.subheading{margin-top:35px}@media(max-width:800px){.stat-grid{grid-template-columns:repeat(2,1fr)}}</style>
