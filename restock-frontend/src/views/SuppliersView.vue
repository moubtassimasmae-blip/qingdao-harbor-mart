<template>
  <div class="page">
    <section class="card">
      <div class="card__head">
        <h3 class="card__title">{{ t('vendor.title') }}</h3>
        <div class="card__head-tools">
          <span class="badge badge--warn">{{ t('vendor.demo') }}</span>
          <span class="card__count">{{ t('vendor.subtitle') }}</span>
        </div>
      </div>

      <div class="vendor-grid">
        <article v-for="s in suppliers" :key="s.id" class="vendor">
          <div class="vendor__top">
            <div>
              <div class="vendor__name">{{ s.name }}</div>
              <div class="vendor__port">{{ t('suppliers.node') }} {{ s.node }} · :{{ s.port }}</div>
            </div>
            <span class="node__status"><span class="node__dot"></span>{{ t('suppliers.online') }}</span>
          </div>
          <div class="vendor__meta">
            <div class="vendor__meta-item"><span>{{ t('vendor.contact') }}</span><strong>{{ s.contact }}</strong></div>
            <div class="vendor__meta-item"><span>{{ t('vendor.leadTime') }}</span><strong>{{ t('vendor.leadDays', s.leadDays) }}</strong></div>
            <div class="vendor__meta-item"><span>{{ t('vendor.rating') }}</span><strong>★ {{ s.rating.toFixed(1) }}</strong></div>
            <div class="vendor__meta-item"><span>{{ t('vendor.products') }}</span><strong>{{ s.products.length }}</strong></div>
          </div>
          <div class="vendor__products">
            <span v-for="p in s.products.slice(0, 6)" :key="p.id" class="tag">{{ p.skuCode }}</span>
            <span v-if="s.products.length > 6" class="tag">+{{ s.products.length - 6 }}</span>
            <span v-if="!s.products.length" class="muted">{{ t('vendor.empty') }}</span>
          </div>
        </article>
      </div>

      <div class="card__head" style="margin: 22px 0 12px;">
        <h3 class="card__title">{{ t('dash.telemetry.title') }}</h3>
        <button class="btn btn--ghost btn--sm" type="button" @click="loadTelemetry">{{ t('dash.refresh') }}</button>
      </div>
      <div class="telemetry">
        <div class="telemetry__item">
          <div class="telemetry__label">{{ t('dash.telemetry.jwt') }}</div>
          <div :class="['telemetry__value', 'telemetry__value--' + telemetry.jwt.tone]">{{ telemetry.jwt.text }}</div>
        </div>
        <div class="telemetry__item">
          <div class="telemetry__label">{{ t('dash.telemetry.lb') }}</div>
          <div :class="['telemetry__value', 'telemetry__value--' + telemetry.lb.tone]">{{ telemetry.lb.text }}</div>
        </div>
        <div class="telemetry__item">
          <div class="telemetry__label">{{ t('dash.telemetry.sentinel') }}</div>
          <div :class="['telemetry__value', 'telemetry__value--' + telemetry.sentinel.tone]">{{ telemetry.sentinel.text }}</div>
        </div>
        <div class="telemetry__item">
          <div class="telemetry__label">{{ t('dash.telemetry.nacos') }}</div>
          <div :class="['telemetry__value', 'telemetry__value--' + telemetry.nacos.tone]">{{ telemetry.nacos.text }}</div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { t } from '../store/i18n'
import catalog from '../store/catalog'

const { suppliers, telemetry, loadTelemetry, ensureLoaded } = catalog

onMounted(ensureLoaded)
</script>
