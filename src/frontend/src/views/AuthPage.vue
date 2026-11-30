<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '../api'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const router = useRouter()
const mode = ref('login')
const loading = ref(false)
const form = reactive({ userName: '', password: '', phone: '' })
async function submit() {
  if (!form.userName || !form.password) return ElMessage.warning('请填写用户名和密码')
  loading.value = true
  try {
    if (mode.value === 'register') {
      await api.post('/auth/register', form)
      ElMessage.success('注册成功，请登录')
      mode.value = 'login'
      form.password = ''
    } else {
      await auth.login({ userName: form.userName, password: form.password })
      ElMessage.success('欢迎回来')
      router.push(auth.role === 'ADMIN' ? '/admin' : auth.role === 'INSPECTOR' ? '/faults' : '/bookings')
    }
  } finally { loading.value = false }
}
</script>

<template>
  <div class="auth-wrap"><div class="auth-story"><p class="eyebrow">WELCOME TO CAMPUSCOURT</p><h1>每一次挥拍，<br />都有一个好开始。</h1><p>预约属于你的上场时刻，和校园里的伙伴一起，把热爱延续下去。</p><div class="story-decoration">✦</div></div><div class="auth-form panel"><p class="eyebrow">{{ mode === 'login' ? 'SIGN IN' : 'CREATE ACCOUNT' }}</p><h2>{{ mode === 'login' ? '登录账号' : '创建新账号' }}</h2><p class="muted">{{ mode === 'login' ? '继续查看你的预约与场地消息。' : '注册后即可预约开放时段。' }}</p><el-form label-position="top" @submit.prevent="submit"><el-form-item label="用户名"><el-input v-model.trim="form.userName" placeholder="请输入用户名" maxlength="50" /></el-form-item><el-form-item label="密码"><el-input v-model="form.password" type="password" show-password placeholder="至少 8 位" /></el-form-item><el-form-item v-if="mode === 'register'" label="手机号（选填）"><el-input v-model.trim="form.phone" placeholder="用于联系" /></el-form-item><el-button type="primary" size="large" native-type="submit" :loading="loading" style="width:100%">{{ mode === 'login' ? '登录' : '注册' }}</el-button></el-form><p class="switch-mode">{{ mode === 'login' ? '还没有账号？' : '已有账号？' }} <a href="#" @click.prevent="mode = mode === 'login' ? 'register' : 'login'">{{ mode === 'login' ? '立即注册' : '返回登录' }}</a></p></div></div>
</template>

<style scoped>.auth-wrap{max-width:1120px;margin:60px auto;padding:0 24px;min-height:570px;display:grid;grid-template-columns:1fr 450px;align-items:center;gap:80px}.auth-story{background:#173b3a;color:white;border-radius:28px;min-height:480px;padding:55px;position:relative;overflow:hidden}.auth-story h1{color:#fff;font-size:clamp(36px,4vw,58px);line-height:1.2;margin:25px 0}.auth-story p:not(.eyebrow){color:#bcd5cd;max-width:350px}.auth-story .eyebrow{color:#b2d987}.story-decoration{position:absolute;bottom:-125px;right:-30px;font-size:440px;line-height:1;color:#ffffff18}.auth-form{padding:40px}.auth-form h2{font-size:32px;margin:0}.auth-form .muted{margin:4px 0 25px}.switch-mode{text-align:center;font-size:13px;color:#82938e;margin:22px 0 0}.switch-mode a{color:#267a5f;font-weight:700}@media(max-width:850px){.auth-wrap{grid-template-columns:1fr;gap:20px;margin:20px auto 40px}.auth-story{min-height:230px;padding:30px}.auth-form{padding:26px}}</style>
