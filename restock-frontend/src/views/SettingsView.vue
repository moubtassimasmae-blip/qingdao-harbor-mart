<template>
  <div class="page">
    <section class="card">
      <div class="card__head">
        <h3 class="card__title">{{ t('settings.title') }}</h3>
        <span class="card__count">{{ t('settings.savedHint') }}</span>
      </div>
      <div class="settings-grid">
        <div class="settings-block">
          <h4 class="settings-block__title">{{ t('settings.preferences') }}</h4>

          <div class="settings-field">
            <span class="settings-field__label">{{ t('settings.threshold') }}</span>
            <div class="seg">
              <button
                v-for="v in THRESHOLDS"
                :key="v"
                type="button"
                :class="['seg__btn', { 'seg__btn--active': settings.lowStockThreshold === v }]"
                @click="setThreshold(v)"
              >{{ t('settings.units', v) }}</button>
            </div>
            <p class="settings-hint">{{ t('settings.thresholdHint') }}</p>
          </div>

          <div class="settings-field">
            <span class="settings-field__label">{{ t('settings.density') }}</span>
            <div class="seg">
              <button
                type="button"
                :class="['seg__btn', { 'seg__btn--active': settings.density === 'comfortable' }]"
                @click="setDensity('comfortable')"
              >{{ t('settings.densityComfortable') }}</button>
              <button
                type="button"
                :class="['seg__btn', { 'seg__btn--active': settings.density === 'compact' }]"
                @click="setDensity('compact')"
              >{{ t('settings.densityCompact') }}</button>
            </div>
          </div>

          <div class="settings-row">
            <label class="switch">
              <input type="checkbox" :checked="settings.notifBadge" @change="setNotifBadge($event.target.checked)" />
              <span>{{ t('settings.notifBadge') }}</span>
            </label>
          </div>

          <div class="settings-row">
            <span>{{ t('settings.markAllRead') }}</span>
            <button class="btn btn--ghost btn--sm" type="button" :disabled="!workspace.notifications.length" @click="markAllRead">
              {{ t('settings.markAllRead') }}
            </button>
          </div>

          <div class="settings-actions">
            <button class="btn btn--ghost btn--sm" type="button" @click="resetPrefs">{{ t('settings.reset') }}</button>
          </div>
        </div>

        <div class="settings-block">
          <h4 class="settings-block__title">{{ t('settings.language') }}</h4>
          <div class="settings-row"><span>{{ t('settings.languageHint') }}</span></div>
          <LocaleSwitcher />
        </div>

        <div class="settings-block">
          <h4 class="settings-block__title">{{ t('settings.account') }}</h4>
          <div class="settings-row"><span>{{ t('dash.kpi.storeName') }}</span><strong>{{ storeName }}</strong></div>
          <div class="settings-row"><span>{{ t('dash.kpi.tier') }}</span><strong>{{ activeTierLabel }}</strong></div>
          <div class="settings-row"><span>{{ t('dash.kpi.credit') }}</span><strong>{{ money(merchant?.creditBalance) }}</strong></div>
          <div class="settings-actions">
            <button class="btn btn--ghost btn--sm" type="button" @click="logout">{{ t('settings.signout') }}</button>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { session } from '../store/session'
import { toast } from '../store/toast'
import { t } from '../store/i18n'
import { workspace, markNotificationsRead } from '../store/workspace'
import { settings, setThreshold, setDensity, setNotifBadge, resetSettings, THRESHOLDS } from '../store/settings'
import catalog from '../store/catalog'
import LocaleSwitcher from '../components/LocaleSwitcher.vue'

const router = useRouter()
const { storeName, activeTierLabel, merchant, money, ensureLoaded } = catalog

function markAllRead() {
  markNotificationsRead()
  toast.info(t('settings.markAllReadDone'))
}

function resetPrefs() {
  resetSettings()
  toast.info(t('settings.resetDone'))
}

function logout() {
  session.clear()
  toast.info(t('nav.signedOut'))
  router.push('/login')
}

onMounted(ensureLoaded)
</script>
