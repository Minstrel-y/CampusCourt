import axios from 'axios'
import { ElMessage } from 'element-plus'

const api = axios.create({ baseURL: import.meta.env.VITE_API_BASE_URL || '/api', timeout: 10000 })
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('campuscourt-token')
  if (token) config.headers.satoken = token
  return config
})
api.interceptors.response.use(
  (response) => response.data.data,
  (error) => {
    if (error.response?.status === 401 && error.config?.headers?.satoken) {
      localStorage.removeItem('campuscourt-token')
      window.dispatchEvent(new Event('campuscourt-auth-expired'))
    }
    ElMessage.error(error.response?.data?.message || (error.response ? '请求失败' : '无法连接服务器'))
    return Promise.reject(error)
  },
)
export default api
