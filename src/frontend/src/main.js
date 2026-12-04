import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import './style.css'
import App from './App.vue'
import router from './router'
import { useAuthStore } from './stores/auth'

const pinia = createPinia()
window.addEventListener('campuscourt-auth-expired', () => {
  useAuthStore(pinia).clear()
  if (router.currentRoute.value.path !== '/auth') router.replace('/auth')
})
createApp(App).use(pinia).use(ElementPlus).use(router).mount('#app')
