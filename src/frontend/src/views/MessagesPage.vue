<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api'
const messages = ref([])
const loading = ref(false)
async function load() { loading.value = true; try { messages.value = await api.get('/notifications/mine') } finally { loading.value = false } }
async function mark(row) { await api.post(`/notifications/${row.notificationId}/read`); row.isRead = true; ElMessage.success('已标记为已读') }
onMounted(load)
</script>

<template><div class="page"><div class="page-heading"><div><p class="eyebrow">INBOX</p><h1>站内消息</h1><p class="muted">预约、审核和场地维护的最新动态。</p></div><el-button @click="load">刷新消息</el-button></div><div v-loading="loading" class="stack"><article v-for="row in messages" :key="row.notificationId" class="panel message" :class="{ unread: !row.isRead }"><div><span v-if="!row.isRead" class="unread-dot"></span><b>{{ row.title }}</b><small>{{ row.createdAt }}</small></div><p>{{ row.content }}</p><el-button v-if="!row.isRead" link type="primary" @click="mark(row)">标记已读</el-button></article><el-empty v-if="!loading && !messages.length" description="暂无消息" /></div></div></template>
<style scoped>.message{padding:20px 25px}.message.unread{border-left:4px solid #69a783}.message>div{display:flex;align-items:center;gap:8px}.message small{margin-left:auto;color:#91a29c}.message p{margin:10px 0 0;color:#607772;font-size:13px}.unread-dot{height:8px;width:8px;border-radius:50%;background:#3e9a68}</style>
