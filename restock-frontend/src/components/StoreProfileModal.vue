<template>
  <div v-if="storeProfileOpen" class="modal" @click.self="storeProfileOpen = false">
    <div class="modal__panel">
      <div class="modal__head">
        <h3>{{ t('store.title') }}</h3>
        <button class="modal__close" type="button" @click="storeProfileOpen = false">×</button>
      </div>
      <div class="modal__body">
        <p class="card__note" style="margin-top: -4px;">{{ t('store.subtitle') }}</p>
        <div class="summary-row"><span>{{ t('store.name') }}</span><strong>{{ storeName }}</strong></div>
        <div class="summary-row"><span>{{ t('store.owner') }}</span><strong>{{ merchant?.username || '—' }}</strong></div>
        <div class="summary-row"><span>{{ t('store.tier') }}</span><strong>{{ activeTierLabel }}</strong></div>
        <div class="summary-row"><span>{{ t('store.credit') }}</span><strong>{{ money(merchant?.creditBalance) }}</strong></div>
        <div class="summary-row">
          <span>{{ t('store.status') }}</span>
          <strong>{{ merchantActive ? t('store.active') : t('store.inactive') }}</strong>
        </div>
      </div>
      <div class="modal__foot">
        <button class="btn btn--ghost" type="button" @click="storeProfileOpen = false">{{ t('dash.modal.close') }}</button>
        <button class="btn btn--primary" type="button" @click="openSettings">{{ t('store.openSettings') }}</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { t } from '../store/i18n'
import catalog from '../store/catalog'

const { storeProfileOpen, storeName, merchant, activeTierLabel, merchantActive, money } = catalog
const router = useRouter()

function openSettings() {
  storeProfileOpen.value = false
  router.push('/settings')
}
</script>
