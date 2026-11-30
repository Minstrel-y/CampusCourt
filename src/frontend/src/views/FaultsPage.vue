<script setup>
import { reactive, ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const courts = ref([])
const reports = ref([])
const inspections = ref({})
const loading = ref(false)
const busy = ref(false)
const reportForm = reactive({ courtId: null, faultType: '', description: '' })
const inspectForm = reactive({ result: 'GENERAL_FAULT', description: '' })
const inspectId = ref(null)
const labels = { PENDING_INSPECTION: '待核查', PENDING_ADMIN: '待管理员处理', CLOSED: '已关闭', MAINTENANCE: '维修中', RESOLVED: '已解决', NO_FAULT: '无故障', GENERAL_FAULT: '一般故障', EMERGENCY_FAULT: '紧急故障' }

async function load() {
  loading.value = true
  try {
    if (auth.role === 'USER') courts.value = await api.get('/courts')
    else reports.value = await api.get('/faults')
  } finally { loading.value = false }
}
async function submitReport() {
  if (!reportForm.courtId || !reportForm.faultType || !reportForm.description) return ElMessage.warning('请完整填写故障信息')
  busy.value = true
  try {
    await api.post('/faults', reportForm)
    reportForm.faultType = ''; reportForm.description = ''
    ElMessage.success('申报已提交，等待现场核查')
  } finally { busy.value = false }
}
async function submitInspection() {
  busy.value = true
  try {
    await api.post(`/faults/${inspectId.value}/inspect`, inspectForm)
    ElMessage.success('核查记录已提交')
    inspectId.value = null
    await load()
  } finally { busy.value = false }
}
async function showInspections(id) { inspections.value[id] = await api.get(`/faults/${id}/inspections`) }
onMounted(load)
</script>

<template><div class="page"><div class="page-heading"><div><p class="eyebrow">COURT CARE</p><h1>故障处理</h1><p class="muted">{{ auth.role === 'USER' ? '发现问题？请告诉我们，检查员会尽快核查。' : '核查场地故障并跟踪后续处理状态。' }}</p></div><el-button v-if="auth.role !== 'USER'" @click="load">刷新申报</el-button></div><section v-if="auth.role === 'USER'" class="panel report-panel"><h2>申报场地故障</h2><el-form label-position="top" @submit.prevent="submitReport"><el-form-item label="场地"><el-select v-model="reportForm.courtId" placeholder="选择场地" style="width:100%"><el-option v-for="court in courts" :key="court.courtId" :label="court.courtName" :value="court.courtId" /></el-select></el-form-item><el-form-item label="故障类型"><el-input v-model.trim="reportForm.faultType" maxlength="30" placeholder="例如：地板、照明、球网" /></el-form-item><el-form-item label="具体描述"><el-input v-model.trim="reportForm.description" type="textarea" :rows="4" placeholder="请描述发现的问题与位置" /></el-form-item><el-button type="primary" native-type="submit" :loading="busy">提交申报</el-button></el-form></section><section v-else class="panel" v-loading="loading"><h2>故障申报列表</h2><el-table :data="reports"><el-table-column prop="reportId" label="申报号" width="90" /><el-table-column prop="courtId" label="场地" width="75" /><el-table-column prop="faultType" label="类型" width="120" /><el-table-column prop="description" label="描述" min-width="180" /><el-table-column label="状态" width="130"><template #default="{row}"><el-tag :type="row.status === 'PENDING_INSPECTION' ? 'warning' : 'info'">{{ labels[row.status] || row.status }}</el-tag></template></el-table-column><el-table-column label="操作" width="180"><template #default="{row}"><el-button v-if="auth.role === 'INSPECTOR' && row.status === 'PENDING_INSPECTION'" link type="primary" @click="inspectId = row.reportId">现场核查</el-button><el-button link @click="showInspections(row.reportId)">核查记录</el-button></template></el-table-column><template #empty><el-empty description="暂无故障申报" /></template></el-table><div v-for="(list,id) in inspections" :key="id" class="inspection-history"><b>申报 #{{ id }} 核查记录</b><p v-for="item in list" :key="item.inspectionId">#{{ item.inspectionId }} · {{ labels[item.result] }} · {{ item.description || '无补充说明' }} · {{ item.inspectedAt }}</p><p v-if="!list.length" class="muted">暂无核查记录</p></div></section><el-dialog :model-value="!!inspectId" title="提交现场核查" width="min(500px, 95vw)" @update:model-value="value => { if (!value) inspectId = null }"><el-form label-position="top"><el-form-item label="核查结果"><el-select v-model="inspectForm.result" style="width:100%"><el-option label="无故障" value="NO_FAULT" /><el-option label="一般故障 · 临时关闭" value="GENERAL_FAULT" /><el-option label="紧急故障 · 立即关闭并通知管理员" value="EMERGENCY_FAULT" /></el-select></el-form-item><el-form-item label="现场说明"><el-input v-model="inspectForm.description" type="textarea" :rows="3" /></el-form-item><p class="muted">临时关闭将阻止新预约；既有预约由管理员确认正式维修后按影响时段处理。</p></el-form><template #footer><el-button @click="inspectId = null">取消</el-button><el-button type="primary" :loading="busy" @click="submitInspection">确认提交</el-button></template></el-dialog></div></template>
<style scoped>.report-panel{max-width:650px}.inspection-history{padding:18px;border-top:1px solid #e4ece8;font-size:13px}.inspection-history p{margin:6px 0;color:#627772}</style>
