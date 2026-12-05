<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '../api'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const router = useRouter()
const courts = ref([])
const selected = ref(null)
const slots = ref([])
const courtError = ref('')
const slotError = ref('')
const loading = ref(false)
const busy = ref(false)
const date = ref(formatDate(new Date()))
const basket = ref([])
const applicationDialog = ref(false)
const applicationFormRef = ref(null)
const applicationForm = ref({ applicantName: '', contactPhone: '', organization: '', activityName: '', participantCount: 1, applicationReason: '' })
const applicationRules = {
  applicantName: [{ required: true, message: '请填写申请人姓名', trigger: 'blur' }],
  contactPhone: [{ required: true, pattern: /^1[3-9]\d{9}$/, message: '请填写有效的联系电话', trigger: 'blur' }],
  activityName: [{ required: true, message: '请填写活动名称', trigger: 'blur' }],
  participantCount: [{ required: true, type: 'number', min: 1, max: 100, message: '参与人数应为 1 到 100 人', trigger: 'change' }],
  applicationReason: [{ required: true, min: 10, max: 1000, message: '申请理由需填写 10 到 1000 字', trigger: 'blur' }],
}
const dateMax = formatDate(new Date(Date.now() + 7 * 86400000))
const availableCount = computed(() => courts.value.filter(c => c.status !== 'DISABLED').length)
const statusLabel = { NORMAL: '可按时段预约', TEMP_CLOSED: '按时段查看', MAINTENANCE: '维修时段受限', DISABLED: '已停用', AVAILABLE: '可预约', LOCKED: '审核锁定', BOOKED: '已预约', NOT_OPEN: '未开放', RESTRICTED: '时段受限', COURT_CLOSED: '场地关闭', PAST: '已开始' }

function formatDate(value) {
  const d = new Date(value)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}
function scrollToCourts() {
  document.getElementById('court-list')?.scrollIntoView({ behavior: 'smooth' })
}
async function loadCourts() {
  loading.value = true
  courtError.value = ''
  try { courts.value = await api.get('/courts') }
  catch { courtError.value = '场地加载失败，请确认后端服务和数据库连接正常。' }
  finally { loading.value = false }
}
async function selectCourt(court) {
  selected.value = court
  await loadSlots()
  document.getElementById('availability')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}
async function loadSlots() {
  if (!selected.value || !date.value) return
  loading.value = true
  slotError.value = ''
  try { slots.value = await api.get(`/courts/${selected.value.courtId}/slots`, { params: { date: date.value } }) }
  catch { slotError.value = '时段加载失败，请确认后端服务和数据库连接正常。' }
  finally { loading.value = false }
}
function needsLogin() {
  if (auth.role === 'GUEST') { router.push('/auth'); return true }
  if (auth.role !== 'USER') { ElMessage.warning('仅普通用户可提交预约'); return true }
  return false
}
async function book(slot) {
  if (needsLogin()) return
  busy.value = true
  try {
    await api.post('/bookings', { courtId: selected.value.courtId, bookingDate: date.value, slotId: slot.slotId })
    ElMessage.success('预约成功')
    await loadSlots()
  } finally { busy.value = false }
}
function addToBasket(slot) {
  if (needsLogin()) return
  const item = { courtId: selected.value.courtId, courtName: selected.value.courtName, bookingDate: date.value, slotId: slot.slotId, time: `${slot.startTime.slice(0,5)}–${slot.endTime.slice(0,5)}` }
  if (basket.value.some(x => x.courtId === item.courtId && x.bookingDate === item.bookingDate && x.slotId === item.slotId)) return ElMessage.info('已加入申请')
  basket.value.push(item)
  ElMessage.success('已加入特殊申请')
}
function openApplicationForm() {
  if (basket.value.length < 2) return ElMessage.warning('至少选择两个时段')
  applicationForm.value.contactPhone ||= auth.user?.phone || ''
  applicationDialog.value = true
}
async function submitSpecial() {
  const valid = await applicationFormRef.value.validate().catch(() => false)
  if (!valid) return
  busy.value = true
  try {
    await api.post('/applications', { ...applicationForm.value, items: basket.value.map(({courtId, bookingDate, slotId}) => ({courtId, bookingDate, slotId})) })
    basket.value = []
    applicationDialog.value = false
    applicationForm.value = { applicantName: '', contactPhone: '', organization: '', activityName: '', participantCount: 1, applicationReason: '' }
    ElMessage.success('申请已提交，时段已锁定，等待管理员审核')
    await loadSlots()
  } finally { busy.value = false }
}
onMounted(loadCourts)
</script>

<template>
  <div>
    <section class="hero-section">
      <div class="hero-inner">
        <div class="hero-copy">
          <p class="eyebrow">CAMPUS BADMINTON · YOUR COURT AWAITS</p>
          <h1>把热爱，<br /><em>留给球场。</em></h1>
          <p>查看实时开放时段，轻松预约校园羽毛球场。下一场好球，从这里开始。</p>
          <el-button type="primary" size="large" @click="scrollToCourts">探索可预约场地 →</el-button>
          <div class="hero-facts"><span><b>{{ courts.length }}</b> 个场地</span><span><b>{{ availableCount }}</b> 个正常开放</span><span><b>7</b> 天滚动预约</span></div>
        </div>
        <div class="hero-visual"><div class="court-art"><div class="court-center"></div><div class="court-net"></div><span class="shuttle">✦</span></div><span class="visual-caption">PLAY MORE. WAIT LESS.</span></div>
      </div>
    </section>
    <section id="court-list" class="page">
      <div class="page-heading"><div><p class="eyebrow">DISCOVER COURTS</p><h1>找到你的下一片球场</h1><p class="muted">选择场地与日期，查看每个标准时段的实时状态。</p></div><el-button plain @click="loadCourts">刷新场地</el-button></div>
      <div v-loading="loading" class="card-grid">
        <article v-for="(court, index) in courts" :key="court.courtId" class="court-card" @click="selectCourt(court)">
          <div class="court-card-art" :class="`tone-${index % 3}`"><span class="court-number">0{{ index + 1 }}</span><div class="court-lines"></div></div>
          <div class="court-card-body"><div class="court-title"><h2>{{ court.courtName }}</h2><el-tag :type="court.status === 'DISABLED' ? 'warning' : 'success'" effect="light">{{ statusLabel[court.status] || court.status }}</el-tag></div><p>{{ court.location }}</p><p class="muted">{{ court.description || '标准室内羽毛球场' }}</p><span class="card-link">查看开放时段 ↗</span></div>
        </article>
      </div>
      <el-alert v-if="courtError" :title="courtError" type="error" show-icon :closable="false" />
      <el-empty v-else-if="!loading && !courts.length" description="暂无场地信息，请在开发数据库导入 database/seed.sql" />
    </section>
    <section v-if="selected" id="availability" class="page availability-section">
      <div class="page-heading"><div><p class="eyebrow">LIVE AVAILABILITY</p><h1>{{ selected.courtName }} · 开放时段</h1><p class="muted">{{ selected.location }} · {{ selected.description }}</p></div><el-date-picker v-model="date" type="date" value-format="YYYY-MM-DD" :disabled-date="d => formatDate(d) < formatDate(new Date()) || formatDate(d) > dateMax" @change="loadSlots" /></div>
      <div v-loading="loading" class="slot-grid"><div v-for="slot in slots" :key="slot.slotId" class="slot-card" :class="{ unavailable: slot.status !== 'AVAILABLE' }"><div><b>{{ slot.startTime?.slice(0,5) }} — {{ slot.endTime?.slice(0,5) }}</b><small>标准 2 小时</small></div><el-tag :type="slot.status === 'AVAILABLE' ? 'success' : 'info'">{{ statusLabel[slot.status] || slot.status }}</el-tag><div v-if="slot.status === 'AVAILABLE'" class="slot-actions"><el-button type="primary" size="small" :loading="busy" @click="book(slot)">立即预约</el-button><el-button size="small" @click="addToBasket(slot)">加入特殊申请</el-button></div></div></div>
      <el-alert v-if="slotError" :title="slotError" type="error" show-icon :closable="false" />
      <el-empty v-else-if="!loading && !slots.length" description="该场地尚未配置标准时段，请检查开发数据库中的 slot 表" />
      <div v-if="basket.length" class="basket panel"><b>特殊申请 · 已选 {{ basket.length }} 个时段</b><div class="basket-items"><el-tag v-for="(item,i) in basket" :key="i" closable @close="basket.splice(i,1)">{{ item.courtName }} {{ item.bookingDate }} {{ item.time }}</el-tag></div><el-button type="primary" @click="openApplicationForm">填写书面申请</el-button></div>
    </section>
    <el-dialog v-model="applicationDialog" title="特殊场地预约申请书" width="min(640px, 96vw)">
      <p class="muted">请填写真实联系信息和申请理由，管理员将结合活动内容与所选时段审核。</p>
      <el-form ref="applicationFormRef" :model="applicationForm" :rules="applicationRules" label-position="top">
        <el-form-item label="申请人姓名" prop="applicantName"><el-input v-model.trim="applicationForm.applicantName" maxlength="50" /></el-form-item>
        <el-form-item label="联系电话" prop="contactPhone"><el-input v-model.trim="applicationForm.contactPhone" maxlength="11" /></el-form-item>
        <el-form-item label="所属单位（选填）" prop="organization"><el-input v-model.trim="applicationForm.organization" maxlength="100" placeholder="学院、社团或部门" /></el-form-item>
        <el-form-item label="活动名称" prop="activityName"><el-input v-model.trim="applicationForm.activityName" maxlength="100" /></el-form-item>
        <el-form-item label="参与人数" prop="participantCount"><el-input-number v-model="applicationForm.participantCount" :min="1" :max="100" /></el-form-item>
        <el-form-item label="申请理由" prop="applicationReason"><el-input v-model.trim="applicationForm.applicationReason" type="textarea" :rows="5" maxlength="1000" show-word-limit placeholder="说明活动目的、为何需要多个时段及相关安排（至少 10 字）" /></el-form-item>
      </el-form>
      <p><b>申请时段（{{ basket.length }}）</b></p>
      <div class="basket-items"><el-tag v-for="(item,i) in basket" :key="i">{{ item.courtName }} {{ item.bookingDate }} {{ item.time }}</el-tag></div>
      <template #footer><el-button @click="applicationDialog = false">继续修改</el-button><el-button type="primary" :loading="busy" @click="submitSpecial">提交申请</el-button></template>
    </el-dialog>
  </div>
</template>

<style scoped>
.hero-section{background:#112f36;color:#fff;overflow:hidden}.hero-inner{max-width:1240px;margin:auto;min-height:510px;display:grid;grid-template-columns:1fr 1fr;align-items:center;padding:65px 24px;gap:30px}.hero-copy{position:relative;z-index:1}.hero-copy .eyebrow{color:#b6dc8d}.hero-copy h1{color:#fff;font-size:clamp(48px,6vw,80px);line-height:1.1;letter-spacing:-.07em;margin:16px 0}.hero-copy h1 em{font-style:normal;color:#b8db91}.hero-copy>p:not(.eyebrow){color:#b9c9c6;max-width:440px;margin-bottom:28px}.hero-facts{display:flex;gap:38px;border-top:1px solid #365158;margin-top:46px;padding-top:23px;color:#a9bdba;font-size:12px}.hero-facts b{color:#fff;font-size:23px;margin-right:5px}.hero-visual{position:relative;min-height:340px;display:grid;place-items:center}.court-art{width:min(95%,490px);height:295px;border:3px solid #b4d391;transform:rotate(-13deg) skew(-9deg);background:linear-gradient(150deg,#277a68,#1a665d);box-shadow:25px 30px 0 #0c252d,35px 45px 50px #081d22;position:relative}.court-art:before,.court-art:after,.court-center,.court-net{content:'';position:absolute;border:2px solid #d5e8b5}.court-art:before{inset:18px}.court-art:after{inset:18px 48%}.court-center{top:50%;left:18px;right:18px;border:0;border-top:2px solid #d5e8b5}.court-net{left:0;right:0;top:50%;border:0;border-top:5px dotted #e7efe0}.shuttle{position:absolute;top:22%;right:25%;color:#fff;font-size:54px;transform:skew(9deg) rotate(13deg)}.visual-caption{position:absolute;bottom:-10px;right:15px;letter-spacing:.3em;color:#a8c6a7;font-size:10px}.court-card{background:#fff;border:1px solid #e0e9e5;border-radius:18px;overflow:hidden;cursor:pointer;transition:transform .2s,box-shadow .2s}.court-card:hover{transform:translateY(-4px);box-shadow:0 20px 35px #1e4d3d18}.court-card-art{height:150px;background:#c5ddd0;position:relative;overflow:hidden}.tone-1{background:#bdd5d8}.tone-2{background:#d5dec0}.court-number{position:absolute;top:14px;left:20px;color:#ffffffc9;font-size:54px;font-weight:700;letter-spacing:-.08em}.court-lines{position:absolute;width:190px;height:100px;border:2px solid #fff9;right:0;bottom:-15px;transform:rotate(-18deg);box-shadow:inset 0 0 0 18px #ffffff12}.court-lines:before{content:'';position:absolute;left:50%;height:100%;border-left:2px solid #fff9}.court-card-body{padding:20px}.court-title{display:flex;justify-content:space-between;align-items:center;gap:6px}.court-title h2{margin:0;font-size:17px}.court-card-body p{font-size:12px;margin:8px 0}.card-link{display:block;color:#25775c;font-size:12px;font-weight:700;margin-top:18px}.availability-section{padding-top:20px}.slot-grid{display:grid;grid-template-columns:repeat(3,1fr);gap:12px}.slot-card{background:#fff;border:1px solid #dce9e1;border-radius:14px;padding:19px;display:flex;flex-wrap:wrap;align-items:center;justify-content:space-between;gap:14px}.slot-card.unavailable{background:#f8faf9}.slot-card b{display:block;font-size:17px}.slot-card small{display:block;color:#9aaba5;margin-top:3px}.slot-actions{width:100%;display:flex;gap:6px}.slot-actions .el-button+.el-button{margin-left:0}.basket{margin-top:22px;display:flex;align-items:center;gap:15px;flex-wrap:wrap}.basket-items{display:flex;gap:6px;flex:1;flex-wrap:wrap}@media(max-width:800px){.hero-inner{grid-template-columns:1fr;min-height:auto;padding:55px 20px 60px}.hero-visual{min-height:230px}.court-art{height:200px}.hero-facts{gap:15px}.slot-grid{grid-template-columns:1fr}}
</style>
