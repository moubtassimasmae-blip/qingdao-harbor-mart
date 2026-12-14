<template>
  <div class="page">
    <!-- ============ Membership plans ============ -->
    <section class="card">
      <div class="card__head">
        <h3 class="card__title">{{ t('membership.title') }}</h3>
        <span class="card__count">{{ t('plans.current', activeTierLabel) }}</span>
      </div>
      <p class="card__note" style="margin-top: -6px;">{{ t('membership.lead') }}</p>

      <div class="plans" style="margin-top: 14px;">
        <article
          v-for="plan in plans"
          :key="plan.key"
          :class="['plan', 'plan--' + plan.key, { 'plan--active': plan.key === activeTierKey }]"
        >
          <div class="plan__head">
            <span class="plan__name">
              <span class="plan__dot"></span>{{ t(plan.nameKey) }}
            </span>
            <span v-if="plan.key === activeTierKey" class="plan__tag">{{ t('plans.active') }}</span>
          </div>
          <span class="plan__discount">−{{ plan.offPct }}%</span>
          <span class="plan__perk">{{ t(plan.perkKey) }}</span>
          <div class="plan__benefits">
            <span class="plan__benefits-label">{{ t('plans.benefitsLabel') }}</span>
            <p class="plan__benefit">{{ t(plan.benefitKey) }}</p>
          </div>
          <div class="plan__credit">
            <span class="plan__credit-label">{{ t('plans.creditLabel') }}</span>
            <strong class="plan__credit-value">{{ money(plan.credit) }}</strong>
          </div>
          <button
            class="btn btn--block plan__cta"
            :class="plan.key === activeTierKey ? 'btn--ghost' : 'btn--primary'"
            type="button"
            :disabled="switchingTier || plan.key === activeTierKey"
            @click="selectTier(plan)"
          >
            {{ plan.key === activeTierKey ? t('plans.currentBadge') : t('plans.upgrade') }}
          </button>
        </article>
      </div>
    </section>

    <!-- ============ Live promotion ============ -->
    <section class="card card--promo">
      <div class="card__head">
        <h3 class="card__title">{{ t('dash.promo.title') }}</h3>
        <span class="badge badge--info">{{ t('dash.promo.badge') }}</span>
      </div>
      <div class="promo">
        <div class="promo__item">
          <span class="promo__label">{{ t('dash.promo.rate') }}</span>
          <span class="promo__value">{{ promoRate ?? '—' }}</span>
        </div>
        <div class="promo__item">
          <span class="promo__label">{{ t('dash.promo.saving') }}</span>
          <span class="promo__value">{{ promoOff }}</span>
        </div>
        <div class="promo__item">
          <span class="promo__label">{{ t('dash.promo.source') }}</span>
          <span class="promo__value"><code>bulk.discount.rate</code></span>
        </div>
      </div>
      <p class="card__note" v-html="t('dash.promo.note')"></p>
    </section>

    <!-- ============ Credit & billing ============ -->
    <section class="card">
      <div class="card__head">
        <h3 class="card__title">{{ t('billing.title') }}</h3>
        <span class="card__count">{{ t('billing.lead') }}</span>
      </div>

      <div class="billing-grid">
        <div class="billing-balance">
          <div class="billing-balance__label">{{ t('billing.available') }}</div>
          <div class="billing-balance__value">{{ money(merchant?.creditBalance) }}</div>
          <div class="billing-balance__meta">
            <span>{{ t('billing.tier') }}: <strong>{{ activeTierLabel }}</strong></span>
            <span>{{ t('billing.tierBenefit', tierDiscount.toFixed(2)) }}</span>
          </div>
          <div class="billing-stats">
            <div class="billing-stat">
              <span class="billing-stat__label">{{ t('billing.spent') }}</span>
              <span class="billing-stat__value">{{ money(totalRevenue) }}</span>
            </div>
            <div class="billing-stat">
              <span class="billing-stat__label">{{ t('billing.orders') }}</span>
              <span class="billing-stat__value">{{ orders.length }}</span>
            </div>
            <div class="billing-stat">
              <span class="billing-stat__label">{{ t('billing.pending') }}</span>
              <span class="billing-stat__value">{{ pendingRestock }}</span>
            </div>
          </div>
        </div>

        <div class="billing-topup">
          <h4 class="settings-block__title">{{ t('billing.topup') }}</h4>
          <p class="card__note" style="margin-top: -4px;">{{ t('billing.topupHint') }}</p>

          <div class="field">
            <span class="field__label">{{ t('billing.topupAmount') }}</span>
            <div class="seg">
              <button
                v-for="amt in TOPUP_AMOUNTS"
                :key="amt"
                type="button"
                :class="['seg__btn', { 'seg__btn--active': topupAmount === amt }]"
                @click="topupAmount = amt"
              >{{ money(amt) }}</button>
            </div>
          </div>

          <div class="field" style="margin-top: 12px;">
            <span class="field__label">{{ t('payment.title') }}</span>
            <PaymentSelector v-model="billingMethod" />
          </div>

          <PaymentPanel
            style="margin-top: 14px;"
            :method="billingMethod"
            :amount="topupAmount"
            :amount-label="money(topupAmount)"
            currency="USD"
            :merchant-id="session.merchant?.id"
            @completed="onTopupCompleted"
            @demo-completed="onDemoCompleted"
          />
        </div>
      </div>

      <div class="card__head" style="margin: 22px 0 12px;">
        <h3 class="card__title">{{ t('billing.ledger') }}</h3>
        <router-link class="card__count" to="/orders">{{ t('recent.viewAll') }}</router-link>
      </div>
      <div class="table-wrap">
        <table class="table">
          <thead>
            <tr>
              <th>{{ t('orders.col.orderNo') }}</th>
              <th>{{ t('orders.col.product') }}</th>
              <th>{{ t('recent.col.date') }}</th>
              <th class="num">{{ t('orders.col.total') }}</th>
              <th>{{ t('orders.col.status') }}</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="o in sortedOrders.slice(0, 5)" :key="o.id">
              <td><code>{{ o.orderNo }}</code></td>
              <td>
                <span class="muted">{{ o.product?.skuCode }}</span>
                {{ o.product?.productName || '' }}
              </td>
              <td>{{ formatTime(o.createdAt) }}</td>
              <td class="num">{{ money(o.totalAmount) }}</td>
              <td>
                <span :class="['badge', 'badge--' + statusTone(o.orderStatus)]">{{ t('status.' + statusKey(o.orderStatus)) }}</span>
              </td>
            </tr>
            <tr v-if="!orders.length">
              <td colspan="5" class="empty">{{ t('billing.ledgerEmpty') }}</td>
            </tr>
          </tbody>
        </table>
      </div>

      <div class="card__head" style="margin: 22px 0 12px;">
        <h3 class="card__title">{{ t('pay.history') }}</h3>
        <span class="card__count">{{ paymentLedger.items.length }}</span>
      </div>
      <div class="table-wrap">
        <table class="table">
          <thead>
            <tr>
              <th>{{ t('pay.transactionId') }}</th>
              <th>{{ t('pay.method') }}</th>
              <th>{{ t('recent.col.date') }}</th>
              <th class="num">{{ t('pay.totalPayable') }}</th>
              <th>{{ t('orders.col.status') }}</th>
              <th class="num"></th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in paymentLedger.items" :key="row.intentNo">
              <td><code>{{ row.intentNo }}</code></td>
              <td>{{ row.provider }}</td>
              <td>{{ formatTime(row.createdAt) }}</td>
              <td class="num">{{ money(row.total) }}</td>
              <td>
                <span v-if="row.demo" class="badge badge--warn">{{ t('pay.sandbox') }}</span>
                <span v-else class="badge badge--ok">{{ t('payment.status.paid') }}</span>
              </td>
              <td class="num">
                <button class="btn btn--ghost btn--sm" type="button" @click="onDownloadReceipt(row)">
                  {{ t('pay.downloadReceipt') }}
                </button>
              </td>
            </tr>
            <tr v-if="!paymentLedger.items.length">
              <td colspan="6" class="empty">{{ t('pay.historyEmpty') }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { session } from '../store/session'
import { t } from '../store/i18n'
import catalog from '../store/catalog'
import PaymentSelector from '../components/PaymentSelector.vue'
import PaymentPanel from '../components/PaymentPanel.vue'

const {
  plans,
  activeTierKey,
  activeTierLabel,
  tierDiscount,
  switchingTier,
  selectTier,
  promoRate,
  promoOff,
  merchant,
  totalRevenue,
  orders,
  pendingRestock,
  sortedOrders,
  statusTone,
  statusKey,
  billingMethod,
  topupAmount,
  TOPUP_AMOUNTS,
  paymentLedger,
  onTopupCompleted,
  onDemoCompleted,
  onDownloadReceipt,
  money,
  formatTime,
  ensureLoaded
} = catalog

onMounted(ensureLoaded)
</script>
