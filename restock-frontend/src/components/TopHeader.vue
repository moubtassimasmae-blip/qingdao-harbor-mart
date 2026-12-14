<template>
  <header class="topbar">
    <div class="topbar__row">
    <button class="topbar__burger" type="button" :aria-label="t('nav.dashboard')" @click="toggleSidebar">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><path d="M3 6h18M3 12h18M3 18h18" /></svg>
    </button>

    <label class="topbar__search">
      <svg class="topbar__search-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" aria-hidden="true">
        <circle cx="11" cy="11" r="7" /><path d="M20 20l-3.2-3.2" />
      </svg>
      <input
        v-model="workspace.search"
        class="topbar__search-input"
        type="search"
        :placeholder="t('app.search')"
        :aria-label="t('app.search')"
      />
      <span v-if="workspace.search" class="topbar__search-count">{{ t('search.matches', workspace.searchMatches) }}</span>
      <button
        v-if="workspace.search"
        class="topbar__search-clear"
        type="button"
        :aria-label="t('search.clear')"
        @click.prevent="clearSearch"
      >×</button>
    </label>

    <div class="topbar__actions">
      <!-- Notification bell -->
      <div class="pop-anchor">
        <button class="topbar__icon-btn" type="button" :aria-label="t('app.notifications')" @click="openMenu('notif')">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
            <path d="M6 9a6 6 0 0 1 12 0c0 5 1.5 6 1.5 6H4.5S6 14 6 9z" /><path d="M10 19a2 2 0 0 0 4 0" />
          </svg>
          <span v-if="showBadge" class="topbar__badge">{{ notifications.length }}</span>
        </button>
        <div v-if="menu === 'notif'" class="popover popover--notif">
          <div class="popover__head popover__head--row">
            <span>{{ t('app.notifications') }}</span>
            <button v-if="notifications.length" class="popover__link" type="button" @click="markAllRead">
              {{ t('settings.markAllRead') }}
            </button>
          </div>
          <ul v-if="notifications.length" class="notif__list">
            <li v-for="(n, i) in notifications" :key="i" class="notif__item" @click="openNotification(n)">
              <span :class="['notif__dot', 'notif__dot--' + n.tone]"></span>
              <span class="notif__text">{{ n.text }}</span>
            </li>
          </ul>
          <p v-else class="popover__empty">{{ t('app.noNotifications') }}</p>
        </div>
      </div>

      <LocaleSwitcher />

      <!-- Store indicator -->
      <div class="topbar__store">
        <span class="topbar__store-name">{{ storeName }}</span>
        <span class="topbar__store-tier" :class="'topbar__store-tier--' + tierKey">{{ tier }}</span>
      </div>

      <!-- Account menu -->
      <div class="pop-anchor">
        <button class="topbar__avatar" type="button" :aria-label="t('app.account')" @click="openMenu('account')">{{ initials }}</button>
        <div v-if="menu === 'account'" class="popover popover--account">
          <div class="popover__head popover__head--account">
            <strong>{{ storeName }}</strong>
            <span>{{ session.merchant?.username }}</span>
          </div>
          <button class="popover__item" type="button" @click="goSettings">{{ t('nav.settings') }}</button>
          <button class="popover__item popover__item--danger" type="button" @click="logout">{{ t('nav.signout') }}</button>
        </div>
      </div>
    </div>

    </div>

    <!-- Breadcrumb -->
    <nav class="topbar__crumbs" :aria-label="t('crumbs.home')">
      <router-link class="topbar__crumb-home" to="/dashboard" :aria-label="t('crumbs.home')">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
          <path d="M3.5 10.5 12 3.5l8.5 7" /><path d="M5.5 9.5v10h13v-10" />
        </svg>
      </router-link>
      <span class="topbar__crumb-sep" aria-hidden="true">/</span>
      <span class="topbar__crumb-current">{{ t(crumbKey) }}</span>
    </nav>

    <div v-if="menu" class="pop-backdrop" @click="menu = null"></div>
  </header>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { session } from '../store/session'
import { toast } from '../store/toast'
import { t } from '../store/i18n'
import { settings } from '../store/settings'
import {
  workspace,
  toggleSidebar,
  closeSidebar,
  clearSearch,
  markNotificationsRead
} from '../store/workspace'
import LocaleSwitcher from './LocaleSwitcher.vue'

const router = useRouter()
const route = useRoute()

/** Maps the active route to the breadcrumb label so the current page is always named. */
const crumbKey = computed(() => {
  const map = {
    '/dashboard': 'nav.dashboard',
    '/orders': 'nav.orders',
    '/inventory': 'nav.inventory',
    '/restock': 'nav.restock',
    '/catalog': 'nav.catalog',
    '/suppliers': 'nav.suppliers',
    '/customers': 'nav.customers',
    '/analytics': 'nav.reports',
    '/reports': 'nav.reports',
    '/membership': 'nav.membership',
    '/settings': 'nav.settings'
  }
  return map[route.path] || 'nav.dashboard'
})

const menu = ref(null)
const notifications = computed(() => workspace.notifications)
const showBadge = computed(
  () => settings.notifBadge && notifications.value.length > 0 && !workspace.notificationsRead
)
const storeName = computed(() => session.merchant?.storeName || session.merchant?.username || t('nav.brand'))
const tier = computed(() => session.merchant?.tier || '—')
const tierKey = computed(() => {
  const value = (session.merchant?.tier || '').toUpperCase()
  if (value === 'UNLIMITED PRO') return 'pro'
  return value === 'GOLD' ? 'gold' : 'silver'
})
const initials = computed(() => {
  const name = session.merchant?.storeName || session.merchant?.username || 'QHM'
  return name.split(/\s+/).map((w) => w[0]).join('').slice(0, 2).toUpperCase()
})

function openMenu(name) {
  menu.value = menu.value === name ? null : name
}

function openNotification(n) {
  menu.value = null
  closeSidebar()
  router.push('/' + (n.section || 'inventory'))
}

function markAllRead() {
  markNotificationsRead()
}

function goSettings() {
  menu.value = null
  router.push('/settings')
}

function logout() {
  menu.value = null
  session.clear()
  toast.info(t('nav.signedOut'))
  router.push('/login')
}
</script>
