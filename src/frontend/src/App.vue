<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from './stores/auth'

const auth = useAuthStore()
const router = useRouter()
const roleLabel = computed(() => ({ USER: '普通用户', INSPECTOR: '场地检查员', ADMIN: '管理员' })[auth.role] || '游客')
async function logout() {
  await auth.logout()
  router.push('/')
}
</script>

<template>
  <div class="site-shell">
    <header class="site-header">
      <router-link class="brand" to="/">
        <span class="brand-mark">C<span>·</span>C</span>
        <span><strong>CampusCourt</strong><small>校园羽毛球馆</small></span>
      </router-link>
      <nav class="main-nav" aria-label="主导航">
        <router-link to="/">探索场地</router-link>
        <router-link v-if="auth.role === 'USER'" to="/bookings">我的预约</router-link>
        <router-link v-if="auth.role !== 'GUEST'" to="/faults">故障处理</router-link>
        <router-link v-if="auth.role !== 'GUEST'" to="/messages">站内消息</router-link>
        <router-link v-if="auth.role === 'ADMIN'" to="/admin">管理后台</router-link>
        <router-link v-if="auth.role === 'ADMIN'" to="/admin/users">账号管理</router-link>
        <router-link v-if="auth.role === 'ADMIN'" to="/admin/bookings">预约管理</router-link>
      </nav>
      <div class="account">
        <template v-if="auth.user">
          <span class="account-name">{{ auth.user.userName }} <small>{{ roleLabel }}</small></span>
          <el-button text @click="logout">退出</el-button>
        </template>
        <router-link v-else to="/auth"><el-button type="primary">登录 / 注册</el-button></router-link>
      </div>
    </header>
    <main><router-view /></main>
    <footer class="site-footer">
      <span>CampusCourt · 让每一次上场都有序发生</span>
      <span>开放信息以实时查询结果为准</span>
    </footer>
  </div>
</template>
