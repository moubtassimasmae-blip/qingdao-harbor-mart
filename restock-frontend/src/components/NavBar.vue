<template>
  <header class="navbar">
    <div class="navbar__brand">
      <span class="navbar__logo">RB</span>
      <div>
        <div class="navbar__title">{{ t('nav.brand') }}</div>
        <div class="navbar__subtitle">{{ t('nav.subtitle') }}</div>
      </div>
    </div>

    <nav class="navbar__links">
      <router-link to="/dashboard" class="navbar__link">{{ t('nav.dashboard') }}</router-link>
      <router-link to="/orders" class="navbar__link">{{ t('nav.orders') }}</router-link>
    </nav>

    <div class="navbar__account">
      <LocaleSwitcher />
      <div class="navbar__store">
        <div class="navbar__store-name">{{ storeName }}</div>
        <div class="navbar__store-tier" :class="'navbar__store-tier--' + tierKey">{{ tier }}</div>
      </div>
      <button class="btn btn--ghost" type="button" @click="logout">{{ t('nav.signout') }}</button>
    </div>
  </header>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { session } from '../store/session'
import { toast } from '../store/toast'
import { t } from '../store/i18n'
import LocaleSwitcher from './LocaleSwitcher.vue'

const router = useRouter()
const storeName = computed(() => session.merchant?.storeName || session.merchant?.username || t('nav.guest'))
const tier = computed(() => session.merchant?.tier || '—')
const tierKey = computed(() => {
  const value = (session.merchant?.tier || '').toUpperCase()
  if (value === 'UNLIMITED PRO') return 'pro'
  return value === 'GOLD' ? 'gold' : 'silver'
})

function logout() {
  session.clear()
  toast.info(t('nav.signedOut'))
  router.push('/login')
}
</script>
