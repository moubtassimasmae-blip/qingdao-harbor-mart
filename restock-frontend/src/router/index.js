import { createRouter, createWebHistory } from 'vue-router'
import { session } from '../store/session'
import LoginView from '../views/LoginView.vue'
import DashboardView from '../views/DashboardView.vue'
import OrdersView from '../views/OrdersView.vue'
import InventoryView from '../views/InventoryView.vue'
import RestockView from '../views/RestockView.vue'
import CatalogView from '../views/CatalogView.vue'
import SuppliersView from '../views/SuppliersView.vue'
import CustomersView from '../views/CustomersView.vue'
import ReportsView from '../views/ReportsView.vue'
import MembershipView from '../views/MembershipView.vue'
import SettingsView from '../views/SettingsView.vue'

const routes = [
  { path: '/', redirect: '/dashboard' },
  { path: '/login', name: 'login', component: LoginView },
  { path: '/dashboard', name: 'dashboard', component: DashboardView, meta: { requiresAuth: true } },
  { path: '/orders', name: 'orders', component: OrdersView, meta: { requiresAuth: true } },
  { path: '/inventory', name: 'inventory', component: InventoryView, meta: { requiresAuth: true } },
  { path: '/restock', name: 'restock', component: RestockView, meta: { requiresAuth: true } },
  { path: '/catalog', name: 'catalog', component: CatalogView, meta: { requiresAuth: true } },
  { path: '/suppliers', name: 'suppliers', component: SuppliersView, meta: { requiresAuth: true } },
  { path: '/customers', name: 'customers', component: CustomersView, meta: { requiresAuth: true } },
  { path: '/analytics', alias: '/reports', name: 'analytics', component: ReportsView, meta: { requiresAuth: true } },
  { path: '/membership', name: 'membership', component: MembershipView, meta: { requiresAuth: true } },
  { path: '/settings', name: 'settings', component: SettingsView, meta: { requiresAuth: true } },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// Client-side guard: protected routes require a stored JWT.
router.beforeEach((to) => {
  if (to.meta.requiresAuth && !session.isAuthenticated()) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.name === 'login' && session.isAuthenticated()) {
    return { name: 'dashboard' }
  }
  return true
})

export default router
