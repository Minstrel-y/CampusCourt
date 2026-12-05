<script setup>
import { reactive, ref, computed, onMounted } from 'vue'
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
const selectedReport = computed(() => reports.value.find(item => item.reportId === inspectId.value))
const labels = { PENDING_INSPECTION: '待核查', PENDING_ADMIN: '待管理员审核', CLOSED: '未确认维修', MAINTENANCE: '维修中', RESOLVED: '已解决', NO_FAULT: '无故障', GENERAL_FAULT: '一般故障', EMERGENCY_FAULT: '紧急故障' }

async function load() {
  loading.value = true
  try {
    if (auth.role === 'USER') courts.value = await api.get('/courts')
    else if (auth.role === 'INSPECTOR') [courts.value, reports.value] = await Promise.all([api.get('/courts'), api.get('/faults')])
    else reports.value = await api.get('/faults')
  } finally { loading.value = false }
}
async function submitReport() {
  if (!reportForm.courtId || !reportForm.faultType.trim() || !reportForm.description.trim()) return ElMessage.warning('请完整填写故障信息')
  busy.value = true
  try {
    const created = await api.post('/faults', reportForm)
    reportForm.courtId = null
    reportForm.faultType = ''
    reportForm.description = ''
    if (auth.role === 'INSPECTOR') {
      await load()
      inspectId.value = created.reportId
      inspectForm.result = 'GENERAL_FAULT'
      inspectForm.description = ''
      ElMessage.success('故障报告已保存，请填写现场核查结果并提交管理员审核')
    } else ElMessage.success('申报已提交，等待现场核查')
  } finally { busy.value = false }
}
function openInspection(row) {
  inspectId.value = row.reportId
  inspectForm.result = 'GENERAL_FAULT'
  inspectForm.description = ''
}
async function submitInspection() {
  if (!inspectForm.description.trim()) return ElMessage.warning('请填写现场核查说明')
  busy.value = true
  try {
    await api.post(`/faults/${inspectId.value}/inspect`, inspectForm)
    ElMessage.success(inspectForm.result === 'NO_FAULT' ? '核查已结束，场地保持原状态' : '核查已提交，等待管理员指定维修时间')
    inspectId.value = null
    await load()
  } finally { busy.value = false }
}
async function showInspections(id) { inspections.value[id] = await api.get(`/faults/${id}/inspections`) }
onMounted(load)
</script>

<template>
  <div class="page">
    <div class="page-heading">
      <div><p class="eyebrow">COURT CARE</p><h1>故障处理</h1>
        <p class="muted">{{ auth.role === 'USER' ? '发现问题？请告诉我们，检查员会尽快核查。' : auth.role === 'INSPECTOR' ? '填写故障报告和核查结论，管理员指定维修时间后仅限制重叠时段。' : '查看故障申报和核查记录。' }}</p>
      </div>
      <el-button v-if="auth.role !== 'USER'" @click="load">刷新申报</el-button>
    </div>

    <section v-if="auth.role === 'USER' || auth.role === 'INSPECTOR'" class="panel report-panel" v-loading="loading">
      <h2>{{ auth.role === 'INSPECTOR' ? '填写故障报告' : '申报场地故障' }}</h2>
      <p v-if="auth.role === 'INSPECTOR'" class="muted">先保存故障报告，再填写现场核查结论；管理员审核并指定时间后，仅维修时段不可预约。</p>
      <el-form label-position="top" @submit.prevent="submitReport">
        <el-form-item label="场地"><el-select v-model="reportForm.courtId" placeholder="选择场地" style="width:100%"><el-option v-for="court in courts" :key="court.courtId" :label="`${court.courtName} · ${court.location}`" :value="court.courtId" /></el-select></el-form-item>
        <el-form-item label="故障类型"><el-input v-model.trim="reportForm.faultType" maxlength="30" placeholder="例如：地板、照明、球网" /></el-form-item>
        <el-form-item label="故障描述"><el-input v-model.trim="reportForm.description" type="textarea" :rows="4" maxlength="2000" show-word-limit placeholder="描述故障位置、现象及安全影响" /></el-form-item>
        <el-button type="primary" native-type="submit" :loading="busy">{{ auth.role === 'INSPECTOR' ? '保存报告并填写核查' : '提交申报' }}</el-button>
      </el-form>
    </section>

    <section v-if="auth.role !== 'USER'" class="panel" v-loading="loading">
      <h2>故障申报列表</h2>
      <el-table :data="reports">
        <el-table-column prop="reportId" label="申报号" width="90" />
        <el-table-column label="场地" min-width="130"><template #default="{row}">{{ courts.find(court => court.courtId === row.courtId)?.courtName || `场地 #${row.courtId}` }}</template></el-table-column>
        <el-table-column prop="faultType" label="类型" width="120" />
        <el-table-column prop="description" label="描述" min-width="180" show-overflow-tooltip />
        <el-table-column label="状态" width="130"><template #default="{row}"><el-tag :type="row.status === 'PENDING_INSPECTION' ? 'warning' : 'info'">{{ labels[row.status] || row.status }}</el-tag></template></el-table-column>
        <el-table-column prop="adminReason" label="管理员处理意见" min-width="160" show-overflow-tooltip />
        <el-table-column label="操作" width="230"><template #default="{row}"><el-button v-if="auth.role === 'INSPECTOR' && row.status === 'PENDING_INSPECTION'" link type="primary" @click="openInspection(row)">现场核查／送管理员审核</el-button><el-button link @click="showInspections(row.reportId)">核查记录</el-button></template></el-table-column>
        <template #empty><el-empty description="暂无故障申报" /></template>
      </el-table>
      <div v-for="(list,id) in inspections" :key="id" class="inspection-history"><b>申报 #{{ id }} 核查记录</b><p v-for="item in list" :key="item.inspectionId">#{{ item.inspectionId }} · {{ labels[item.result] }} · {{ item.description || '无补充说明' }} · {{ item.inspectedAt }}</p><p v-if="!list.length" class="muted">暂无核查记录</p></div>
    </section>

    <el-dialog :model-value="!!inspectId" title="现场核查与维修建议" width="min(540px, 95vw)" :close-on-click-modal="false" @update:model-value="value => { if (!value) inspectId = null }">
      <p v-if="selectedReport">申报 #{{ selectedReport.reportId }} · {{ selectedReport.faultType }} · {{ selectedReport.description }}</p>
      <el-form label-position="top">
        <el-form-item label="核查结论"><el-select v-model="inspectForm.result" style="width:100%"><el-option label="无故障 · 结束申报" value="NO_FAULT" /><el-option label="一般故障 · 送管理员审核" value="GENERAL_FAULT" /><el-option label="紧急故障 · 优先通知管理员" value="EMERGENCY_FAULT" /></el-select></el-form-item>
        <el-form-item label="现场核查说明"><el-input v-model.trim="inspectForm.description" type="textarea" :rows="4" maxlength="2000" show-word-limit placeholder="说明现场情况、故障等级和处理建议" /></el-form-item>
        <el-alert title="核查不会全天关闭场地；管理员确认维修后，仅指定时间内重叠的时段不可预约。" type="info" :closable="false" show-icon />
      </el-form>
      <template #footer><el-button @click="inspectId = null">稍后处理</el-button><el-button type="primary" :loading="busy" @click="submitInspection">提交核查结果</el-button></template>
    </el-dialog>
  </div>
</template>

<style scoped>.report-panel{max-width:650px}.inspection-history{padding:18px;border-top:1px solid #e4ece8;font-size:13px}.inspection-history p{margin:6px 0;color:#627772}</style>
