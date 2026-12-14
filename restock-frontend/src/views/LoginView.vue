<template>
  <div class="login">
    <div class="login__card">
      <div class="login__topbar">
        <LocaleSwitcher />
      </div>

      <div class="login__brand">
        <span class="login__logo">RB</span>
        <h1 class="login__title">{{ t('login.title') }}</h1>
        <p class="login__subtitle">{{ t('login.subtitle') }}</p>
      </div>

      <form class="login__form" @submit.prevent="submit">
        <label class="field">
          <span class="field__label">{{ t('login.username') }}</span>
          <input v-model.trim="form.username" class="field__input" type="text" autocomplete="username" placeholder="owner_alex" />
        </label>

        <label class="field">
          <span class="field__label">{{ t('login.password') }}</span>
          <input v-model="form.password" class="field__input" type="password" autocomplete="current-password" placeholder="123456" />
        </label>

        <button class="btn btn--primary btn--block" type="submit" :disabled="loading">
          {{ loading ? t('login.signingIn') : t('login.signin') }}
        </button>
      </form>

      <div class="login__demo">
        <div class="login__demo-head">
          <span>{{ t('login.demoAccounts') }}</span>
          <button class="btn btn--ghost btn--sm" type="button" @click="quickFill">{{ t('login.quickFill') }}</button>
        </div>
        <ul class="login__demo-list">
          <li v-for="acc in demoAccounts" :key="acc.username">
            <button class="login__demo-item" type="button" @click="fill(acc)">
              <strong>{{ acc.username }}</strong>
              <span>{{ t(acc.noteKey) }}</span>
            </button>
          </li>
        </ul>
        <p class="login__hint">{{ t('login.hint', apiBase) }}</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { authApi, API_BASE } from '../api'
import { session } from '../store/session'
import { toast } from '../store/toast'
import { t } from '../store/i18n'
import LocaleSwitcher from '../components/LocaleSwitcher.vue'

const router = useRouter()
const route = useRoute()
const apiBase = API_BASE

const form = reactive({ username: 'owner_alex', password: '123456' })
const loading = ref(false)

const demoAccounts = [
  { username: 'owner_alex', password: '123456', noteKey: 'login.note.gold', tier: 'GOLD' },
  { username: 'owner_bella', password: '123456', noteKey: 'login.note.silver', tier: 'SILVER' },
  { username: 'owner_dana', password: '123456', noteKey: 'login.note.goldLow', tier: 'GOLD' },
  { username: 'owner_chris', password: '123456', noteKey: 'login.note.disabled', tier: 'SILVER' }
]

function fill(acc) {
  form.username = acc.username
  form.password = acc.password
}

function quickFill() {
  fill(demoAccounts[0])
  toast.info(t('login.demoFilled'))
}

async function submit() {
  if (!form.username || !form.password) {
    toast.warn(t('login.needBoth'))
    return
  }
  loading.value = true
  try {
    const data = await authApi.login(form.username, form.password)
    session.setAuth(data.token, data.merchant)
    toast.success(t('login.welcome', data.merchant?.storeName || form.username))
    const redirect = route.query.redirect
    router.push(typeof redirect === 'string' && redirect ? redirect : '/dashboard')
  } catch (e) {
    // The HTTP layer already surfaced the message as a toast.
  } finally {
    loading.value = false
  }
}
</script>
