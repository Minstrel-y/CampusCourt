import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from './stores/auth'
import CourtsPage from './views/CourtsPage.vue'
import AuthPage from './views/AuthPage.vue'
import BookingsPage from './views/BookingsPage.vue'
import MessagesPage from './views/MessagesPage.vue'
import FaultsPage from './views/FaultsPage.vue'
import AdminPage from './views/AdminPage.vue'
import AdminUsersPage from './views/AdminUsersPage.vue'
import AdminBookingsPage from './views/AdminBookingsPage.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', component: CourtsPage },
    { path: '/auth', component: AuthPage },
    { path: '/bookings', component: BookingsPage, meta: { roles: ['USER'] } },
    { path: '/messages', component: MessagesPage, meta: { roles: ['USER', 'INSPECTOR', 'ADMIN'] } },
    { path: '/faults', component: FaultsPage, meta: { roles: ['USER', 'INSPECTOR', 'ADMIN'] } },
    { path: '/admin', component: AdminPage, meta: { roles: ['ADMIN'] } },
    { path: '/admin/users', component: AdminUsersPage, meta: { roles: ['ADMIN'] } },
    { path: '/admin/bookings', component: AdminBookingsPage, meta: { roles: ['ADMIN'] } },
  ],
})
router.beforeEach(async (to) => {
  const auth = useAuthStore()
  if (auth.token && !auth.user) await auth.load()
  if (to.meta.roles && !to.meta.roles.includes(auth.role)) {
    return auth.role === 'GUEST' ? '/auth' : '/'
  }
})
export default router
