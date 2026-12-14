<template>
  <aside :class="['sidebar', { 'sidebar--open': workspace.sidebarOpen }]">
    <!-- Brand header -->
    <div class="sidebar__brand">
      <span class="sidebar__mark" aria-hidden="true">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">
          <path d="M5.5 8h13l-1 11.2a1.6 1.6 0 0 1-1.6 1.5H8.1a1.6 1.6 0 0 1-1.6-1.5z" />
          <path d="M9 8V6.5a3 3 0 0 1 6 0V8" />
        </svg>
      </span>
      <div class="sidebar__brand-text">
        <div class="sidebar__brand-name">{{ t('nav.brand') }}</div>
        <div class="sidebar__brand-sub">{{ t('nav.subtitle') }}</div>
        <div class="sidebar__brand-holiday">HOLIDAY EDITION</div>
      </div>
    </div>

    <!-- Navigation -->
    <nav class="sidebar__nav">
      <button
        v-for="item in items"
        :key="item.id"
        type="button"
        :class="['nav-item', { 'nav-item--active': isActive(item) }]"
        @click="go(item)"
      >
        <span class="nav-item__icon" aria-hidden="true">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" v-html="item.icon"></svg>
        </span>
        <span class="nav-item__label">{{ t(item.labelKey) }}</span>
      </button>
    </nav>

    <!-- Upgrade promo card -->
    <div v-if="showUpgrade" class="sidebar__promo">
      <span class="sidebar__promo-crown" aria-hidden="true">👑</span>
      <div class="sidebar__promo-title">{{ t('nav.upgradeTitle') }}</div>
      <p class="sidebar__promo-text">{{ t('nav.upgradeText') }}</p>
      <button class="btn btn--gold btn--sm btn--block" type="button" @click="upgrade">
        {{ t('nav.upgradeCta') }}
      </button>
    </div>

    <!-- Footer user chip -->
    <div class="sidebar__foot">
      <div class="sidebar__user">
        <span class="sidebar__avatar">{{ initials }}</span>
        <div class="sidebar__user-text">
          <div class="sidebar__user-name">{{ storeName }}</div>
          <div class="sidebar__user-tier">{{ tierLabel }} <span aria-hidden="true">👑</span></div>
        </div>
      </div>
      <button class="sidebar__logout" type="button" @click="logout">{{ t('nav.signout') }}</button>
    </div>
  </aside>
  <div v-if="workspace.sidebarOpen" class="sidebar-scrim" @click="closeSidebar"></div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { session } from '../store/session'
import { toast } from '../store/toast'
import { t } from '../store/i18n'
import { workspace, closeSidebar } from '../store/workspace'

const route = useRoute()
const router = useRouter()

const storeName = computed(() => session.merchant?.storeName || session.merchant?.username || t('nav.brand'))
const tier = computed(() => session.merchant?.tier || '—')
const tierLabel = computed(() => {
  const v = (session.merchant?.tier || '').toUpperCase()
  if (v === 'UNLIMITED PRO') return 'Unlimited Pro'
  if (v === 'GOLD') return t('nav.goldMember')
  return tier.value
})
const showUpgrade = computed(() => {
  const v = (session.merchant?.tier || '').toUpperCase()
  return v !== 'GOLD' && v !== 'UNLIMITED PRO'
})
const initials = computed(() => {
  const name = session.merchant?.storeName || session.merchant?.username || 'QHM'
  return name.split(/\s+/).map((w) => w[0]).join('').slice(0, 2).toUpperCase()
})

/** The ten sidebar destinations — each one is a genuine route/view. */
const items = [
  { id: 'dashboard', labelKey: 'nav.dashboard', route: '/dashboard', icon: '<rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/>' },
  { id: 'orders', labelKey: 'nav.orders', route: '/orders', icon: '<path d="M6 2.5h12v19l-3-1.8-3 1.8-3-1.8-3 1.8z"/><path d="M9 7.5h6M9 11.5h6"/>' },
  { id: 'inventory', labelKey: 'nav.inventory', route: '/inventory', icon: '<path d="M12 2.6l9 4.2-9 4.2-9-4.2z"/><path d="M3 6.8v10.6l9 4.2 9-4.2V6.8"/><path d="M12 11v10.6"/>' },
  { id: 'restock', labelKey: 'nav.restock', route: '/restock', icon: '<path d="M3.5 12a8.5 8.5 0 0 1 14.3-6.2L21 8.5"/><path d="M21 3.5v5h-5"/><path d="M20.5 12a8.5 8.5 0 0 1-14.3 6.2L3 15.5"/><path d="M3 20.5v-5h5"/>' },
  { id: 'catalog', labelKey: 'nav.catalog', route: '/catalog', icon: '<path d="M20.5 12.5l-8 8-9-9V3.5h8z"/><circle cx="7.5" cy="7.5" r="1.4"/>' },
  { id: 'suppliers', labelKey: 'nav.suppliers', route: '/suppliers', icon: '<path d="M2.5 5.5h11v9h-11z"/><path d="M13.5 9h4l3.5 3.5v2h-7.5z"/><circle cx="7" cy="18" r="1.8"/><circle cx="17" cy="18" r="1.8"/>' },
  { id: 'customers', labelKey: 'nav.customers', route: '/customers', icon: '<circle cx="9" cy="8" r="3.2"/><path d="M2.5 20a6.5 6.5 0 0 1 13 0"/><path d="M16.5 5.5a3.2 3.2 0 0 1 0 6.4"/><path d="M21.5 20a5.2 5.2 0 0 0-4-5"/>' },
  { id: 'analytics', labelKey: 'nav.reports', route: '/analytics', icon: '<path d="M3 20.5h18"/><path d="M6 20.5V11M11 20.5V4.5M16 20.5v-6M21 20.5V13"/>' },
  { id: 'membership', labelKey: 'nav.membership', route: '/membership', icon: '<path d="M3 8l4.2 3.2L12 4.5l4.8 6.7L21 8l-2 11.5H5z"/>' },
  { id: 'settings', labelKey: 'nav.settings', route: '/settings', icon: '<circle cx="12" cy="12" r="3"/><path d="M12 2.5v3M12 18.5v3M2.5 12h3M18.5 12h3M5.2 5.2l2.1 2.1M16.7 16.7l2.1 2.1M18.8 5.2l-2.1 2.1M7.3 16.7l-2.1 2.1"/>' }
]

function isActive(item) {
  return route.path === item.route
}

function go(item) {
  closeSidebar()
  if (route.path !== item.route) router.push(item.route)
}

function upgrade() {
  closeSidebar()
  router.push('/membership')
}

function logout() {
  closeSidebar()
  session.clear()
  toast.info(t('nav.signedOut'))
  router.push('/login')
}
</script>
