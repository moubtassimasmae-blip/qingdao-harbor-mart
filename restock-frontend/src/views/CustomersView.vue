<template>
  <div class="page">
    <section class="card">
      <div class="card__head">
        <h3 class="card__title">{{ t('buyer.title') }}</h3>
        <div class="card__head-tools">
          <span class="badge badge--ok">{{ t('buyer.live') }}</span>
          <span class="card__count">{{ t('buyer.subtitle') }}</span>
        </div>
      </div>

      <div v-if="customers.length" class="buyer-grid">
        <article v-for="c in customers" :key="c.key" class="buyer">
          <div class="buyer__top">
            <span class="buyer__avatar" aria-hidden="true">{{ buyerInitials(c) }}</span>
            <div class="buyer__id">
              <div class="buyer__name">{{ c.storeName }}</div>
              <div class="buyer__handle">@{{ c.username }}</div>
            </div>
            <span class="badge badge--info">{{ c.tier }}</span>
          </div>
          <div class="buyer__stats">
            <div class="buyer__stat"><span>{{ t('buyer.orders') }}</span><strong>{{ c.orders }}</strong></div>
            <div class="buyer__stat"><span>{{ t('buyer.spend') }}</span><strong>{{ money(c.spend) }}</strong></div>
            <div class="buyer__stat"><span>{{ t('buyer.avgOrder') }}</span><strong>{{ money(c.avgOrder) }}</strong></div>
          </div>
          <div class="buyer__last">
            <span>{{ t('buyer.lastOrder') }}</span>
            <strong>{{ lastOrderLabel(c) }}</strong>
          </div>
          <div class="buyer__history">
            <div class="buyer__history-title">{{ t('buyer.history') }}</div>
            <div v-for="o in c.orderList" :key="o.id" class="buyer__order">
              <code>{{ o.orderNo }}</code>
              <span class="buyer__order-item">{{ o.product?.productName }}</span>
              <span :class="['badge', 'badge--' + statusTone(o.orderStatus)]">{{ t('status.' + statusKey(o.orderStatus)) }}</span>
              <strong>{{ money(o.totalAmount) }}</strong>
            </div>
          </div>
        </article>
      </div>
      <p v-else class="muted">{{ t('buyer.empty') }}</p>
    </section>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { t } from '../store/i18n'
import catalog from '../store/catalog'

const { customers, buyerInitials, lastOrderLabel, statusTone, statusKey, money, ensureLoaded } = catalog

onMounted(ensureLoaded)
</script>
