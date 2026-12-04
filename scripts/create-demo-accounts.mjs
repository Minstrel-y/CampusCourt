// 仅在独立开发数据库中运行；通过正常接口创建用户，并由管理员授予检查员身份。
const baseUrl = process.env.CAMPUSCOURT_DEMO_API_URL || 'http://127.0.0.1:8080'
const adminName = process.env.CAMPUSCOURT_DEMO_ADMIN_USERNAME
const adminPassword = process.env.CAMPUSCOURT_DEMO_ADMIN_PASSWORD
const userPassword = process.env.CAMPUSCOURT_DEMO_USER_PASSWORD
const inspectorPassword = process.env.CAMPUSCOURT_DEMO_INSPECTOR_PASSWORD

if ([adminName, adminPassword, userPassword, inspectorPassword].some(value => !value)) {
  throw new Error('请设置 CAMPUSCOURT_DEMO_ADMIN_USERNAME、CAMPUSCOURT_DEMO_ADMIN_PASSWORD、CAMPUSCOURT_DEMO_USER_PASSWORD、CAMPUSCOURT_DEMO_INSPECTOR_PASSWORD')
}

async function request(path, body, token) {
  const response = await fetch(`${baseUrl}${path}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', ...(token ? { satoken: token } : {}) },
    body: JSON.stringify(body),
  })
  const result = await response.json()
  if (!response.ok) throw new Error(`${path}: ${response.status} ${result.message || '请求失败'}`)
  return result.data
}

async function ensureUser(userName, password) {
  try {
    const login = await request('/api/auth/login', { userName, password })
    return login.user
  } catch (error) {
    if (!error.message.startsWith('/api/auth/login: 401 ')) throw error
  }
  const created = await request('/api/auth/register', { userName, password })
  return { userId: created.userId, role: 'USER' }
}

const admin = await request('/api/auth/login', { userName: adminName, password: adminPassword })
if (admin.user.role !== 'ADMIN') throw new Error('提供的账号不是管理员')

const user = await ensureUser('demo_user', userPassword)
if (user.role !== 'USER') throw new Error('demo_user 已存在且不是普通用户')

const inspector = await ensureUser('demo_inspector', inspectorPassword)
if (inspector.role !== 'USER' && inspector.role !== 'INSPECTOR') {
  throw new Error('demo_inspector 已存在且身份不符合预期')
}
if (inspector.role === 'USER') {
  await request(`/api/admin/users/${inspector.userId}/role`, { role: 'INSPECTOR' }, admin.token)
}

console.log('演示账号已就绪：demo_user（USER）、demo_inspector（INSPECTOR）。管理员账号沿用首次启动时设置的账号。')
