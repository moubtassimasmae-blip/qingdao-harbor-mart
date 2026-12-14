<template>
  <section class="card">
    <div class="card__head">
      <h3 class="card__title">{{ t('alerts.title') }}</h3>
      <span class="badge" :class="alerts.length ? 'badge--warn' : 'badge--ok'">{{ alerts.length }}</span>
    </div>
    <p class="card__note" style="margin-top: -6px;">{{ t('alerts.subtitle') }}</p>

    <div v-if="alerts.length" class="alerts" style="margin-top: 14px;">
      <article
        v-for="p in alerts"
        :key="p.id"
        :class="['alert-row', isCritical(p) ? 'alert-row--critical' : 'alert-row--low']"
      >
        <div class="alert-row__media">
          <img v-if="!imgFailed[p.id]" class="alert-row__img" :src="productImage(p)" :alt="p.productName" @error="markImgFailed(p.id)" />
          <span v-else>☕</span>
        </div>
        <div class="alert-row__info">
          <div class="alert-row__name">{{ p.productName }}</div>
          <div class="alert-row__sub">
            {{ t('alerts.remaining', p.availableStock) }} · {{ stockPercent(p) }}%
          </div>
          <div class="alert-row__meter">
            <div
              :class="['alert-row__meter-fill', isCritical(p) ? 'alert-row__meter-fill--critical' : 'alert-row__meter-fill--low']"
              :style="{ width: Math.max(4, stockPercent(p)) + '%' }"
            ></div>
          </div>
        </div>
        <span v-if="isCritical(p)" class="alert-row__badge alert-row__badge--critical">{{ t('alerts.critical') }}</span>
        <button class="btn btn--primary btn--sm" type="button" @click="openRestock(p)">{{ t('alerts.plan') }}</button>
      </article>
    </div>
    <p v-else class="muted" style="margin-top: 14px;">{{ t('alerts.empty') }}</p>
  </section>
</template>

<script setup>
import { t } from '../store/i18n'
import catalog from '../store/catalog'

const { alerts, isCritical, imgFailed, productImage, markImgFailed, stockPercent, openRestock } = catalog
</script>
