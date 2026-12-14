<template>
  <div class="page dashboard">
    <!-- ============ Hero banner ============ -->
    <section class="hero-banner">
      <div class="hero-banner__media">
        <img
          v-if="!heroFailed"
          class="hero-banner__img"
          :src="heroImage"
          alt=""
          @error="heroFailed = true"
        />
        <div class="hero-banner__scrim"></div>
      </div>

      <span class="hero-banner__weather" aria-hidden="true">18°C {{ t('hero.weather') }} ☀️</span>

      <div class="hero-banner__content">
        <span class="holiday-badge">🎁 Holiday Bulk</span>
        <span class="hero-banner__eyebrow">{{ t('hero.welcome') }}</span>
        <h2 class="hero-banner__title">{{ storeName }} <span aria-hidden="true">👋</span></h2>
        <p class="hero-banner__subtitle">{{ t('hero.priority') }}</p>
        <div class="hero-banner__cta">
          <button class="btn btn--gold" type="button" @click="router.push('/catalog')">
            {{ t('hero.explore') }} →
          </button>
          <button class="btn btn--ghost" type="button" :disabled="loading" @click="loadAll">
            {{ loading ? t('dash.refreshing') : t('dash.refresh') }}
          </button>
        </div>
      </div>
    </section>

    <!-- ============ KPI cards ============ -->
    <section class="kpi-grid">
      <button class="kpi kpi-card kpi-card--link" type="button" :aria-label="t('kpi.openOrders')" @click="router.push('/orders')">
        <div class="kpi__top">
          <span class="kpi__label">{{ t('kpi.totalOrders') }}</span>
          <span class="kpi__icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">
              <path d="M3 4.5h2l2.2 11.2a1.6 1.6 0 0 0 1.6 1.3h8.6a1.6 1.6 0 0 0 1.6-1.3L21 8H6" />
              <circle cx="9.5" cy="20" r="1.3" /><circle cx="17.5" cy="20" r="1.3" />
            </svg>
          </span>
        </div>
        <div class="kpi__value">{{ orders.length }}</div>
        <div class="kpi__foot">
          <template v-if="deltaOrders">
            <span :class="['kpi__delta', deltaOrders.up ? 'kpi__delta--up' : 'kpi__delta--down']">{{ deltaOrders.text }}</span>
            <span>{{ t('kpi.vsPrev') }}</span>
          </template>
          <span v-else>{{ t('kpi.noChange') }}</span>
        </div>
        <svg class="kpi__spark" viewBox="0 0 108 32" preserveAspectRatio="none" aria-hidden="true">
          <path :d="sparkOrders" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
        </svg>
      </button>

      <div class="kpi kpi-card">
        <div class="kpi__top">
          <span class="kpi__label">{{ t('kpi.totalRevenue') }}</span>
          <span class="kpi__icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="12" r="9" /><path d="M14.5 9.2c-.5-.7-1.4-1.1-2.5-1.1-1.6 0-2.6.8-2.6 1.9 0 1.2 1 1.7 2.8 2.1 1.9.4 2.8 1 2.8 2.2 0 1.2-1.1 2-2.8 2-1.3 0-2.3-.5-2.8-1.3" /><path d="M12 6v12" />
            </svg>
          </span>
        </div>
        <div class="kpi__value">{{ money(totalRevenue) }}</div>
        <div class="kpi__foot">
          <template v-if="deltaRevenue">
            <span :class="['kpi__delta', deltaRevenue.up ? 'kpi__delta--up' : 'kpi__delta--down']">{{ deltaRevenue.text }}</span>
            <span>{{ t('kpi.vsPrev') }}</span>
          </template>
          <span v-else>{{ t('kpi.noChange') }}</span>
        </div>
        <svg class="kpi__spark" viewBox="0 0 108 32" preserveAspectRatio="none" aria-hidden="true">
          <path :d="sparkRevenue" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
        </svg>
      </div>

      <button class="kpi kpi-card kpi-card--link" type="button" :aria-label="t('kpi.openCustomers')" @click="router.push('/customers')">
        <div class="kpi__top">
          <span class="kpi__label">{{ t('kpi.totalCustomers') }}</span>
          <span class="kpi__icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="9" cy="8" r="3.2" /><path d="M3.5 20a5.5 5.5 0 0 1 11 0" /><path d="M16 5.2a3.2 3.2 0 0 1 0 6.1" /><path d="M17.5 20a5.6 5.6 0 0 0-2-4.3" />
            </svg>
          </span>
        </div>
        <div class="kpi__value">{{ totalCustomers }}</div>
        <div class="kpi__foot"><span>{{ t('kpi.customersSub') }}</span></div>
        <svg class="kpi__spark" viewBox="0 0 108 32" preserveAspectRatio="none" aria-hidden="true">
          <path :d="sparkOrders" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
        </svg>
      </button>

      <div class="kpi kpi-card kpi--tier">
        <div class="kpi__top">
          <span class="kpi__label">{{ t('dash.kpi.tier') }}</span>
          <span class="kpi__icon kpi__icon--gold" aria-hidden="true">👑</span>
        </div>
        <div class="kpi__value kpi__value--text">{{ activeTierLabel }}</div>
        <div class="kpi__foot"><span>{{ t('dash.kpi.tierFoot', tierDiscount.toFixed(2)) }}</span></div>
        <button class="btn btn--gold btn--sm" type="button" @click="router.push('/membership')">
          {{ t('kpi.viewBenefits') }}
        </button>
      </div>
    </section>

    <!-- ============ Sales overview + inventory status ============ -->
    <div class="dash-grid">
      <div class="dash-col">
        <SalesChartCard />
      </div>
      <div class="dash-col">
        <section class="card">
          <div class="card__head">
            <h3 class="card__title">{{ t('invStatus.title') }}</h3>
          </div>

          <div class="invstatus">
            <div class="invstatus__ring">
              <svg viewBox="0 0 130 130" class="invstatus__svg" aria-hidden="true">
                <circle class="invstatus__track" cx="65" cy="65" r="54" />
                <circle
                  class="invstatus__fill"
                  cx="65"
                  cy="65"
                  r="54"
                  :stroke-dasharray="radial.dash"
                  :stroke-dashoffset="radial.offset"
                />
              </svg>
              <div class="invstatus__center">
                <strong>{{ radial.pct }}%</strong>
                <span>{{ t('invStatus.inStock') }}</span>
              </div>
            </div>

            <ul class="invstatus__legend">
              <li class="invstatus__row">
                <span class="invstatus__dot invstatus__dot--ok"></span>
                <span class="invstatus__name">{{ t('invStatus.inStock') }}</span>
                <strong class="invstatus__val">{{ t('invStatus.items', inStockCount) }}</strong>
              </li>
              <li class="invstatus__row">
                <span class="invstatus__dot invstatus__dot--warn"></span>
                <span class="invstatus__name">{{ t('invStatus.low') }}</span>
                <strong class="invstatus__val">{{ t('invStatus.items', radial.low) }}</strong>
              </li>
              <li class="invstatus__row">
                <span class="invstatus__dot invstatus__dot--out"></span>
                <span class="invstatus__name">{{ t('invStatus.out') }}</span>
                <strong class="invstatus__val">{{ t('invStatus.items', radial.out) }}</strong>
              </li>
            </ul>
          </div>
        </section>
      </div>
    </div>

    <!-- ============ Top-selling + recent activity ============ -->
    <div class="dash-grid">
      <div class="dash-col">
        <section class="card">
          <div class="card__head">
            <h3 class="card__title">{{ t('topSelling.title') }}</h3>
            <span class="card__count">{{ topSelling.length }}</span>
          </div>
          <ol v-if="topSelling.length" class="topsell">
            <li v-for="(row, i) in topSelling" :key="row.key" class="topsell__row">
              <span class="topsell__rank">{{ i + 1 }}</span>
              <span class="topsell__media">
                <img v-if="!imgFailed['ts-' + row.key]" class="topsell__img" :src="row.image" :alt="row.name" loading="lazy" @error="markImgFailed('ts-' + row.key)" />
                <span v-else class="topsell__fallback">☕</span>
              </span>
              <span class="topsell__body">
                <span class="topsell__name">{{ row.name }}</span>
                <span class="topsell__sku"><code>{{ row.sku }}</code></span>
              </span>
              <span class="topsell__stats">
                <span class="topsell__units">{{ t('topSelling.units', row.units) }}</span>
                <span class="topsell__rev">{{ money(row.revenue) }}</span>
              </span>
            </li>
          </ol>
          <p v-else class="muted">{{ t('topSelling.empty') }}</p>
        </section>
      </div>

      <div class="dash-col">
        <section class="card">
          <div class="card__head">
            <h3 class="card__title">{{ t('activity.title') }}</h3>
            <span class="card__count">{{ recentActivity.length }}</span>
          </div>
          <ul v-if="recentActivity.length" class="activity">
            <li v-for="(a, i) in recentActivity" :key="i" class="activity__row">
              <span :class="['activity__dot', 'activity__dot--' + a.tone]" aria-hidden="true"></span>
              <span class="activity__body">
                <span class="activity__text">{{ a.text }}</span>
                <span v-if="a.time" class="activity__time">{{ a.time }}</span>
              </span>
            </li>
          </ul>
          <p v-else class="muted">{{ t('activity.empty') }}</p>
        </section>
      </div>
    </div>

    <!-- ============ Recent orders + special offer ============ -->
    <div class="dash-grid">
      <div class="dash-col">
        <section class="card">
          <div class="card__head">
            <h3 class="card__title">{{ t('recent.title') }}</h3>
            <div class="card__head-tools">
              <span v-if="searchActive" class="card__count">{{ t('search.matches', matchedOrders.length) }}</span>
              <router-link class="card__count" to="/orders">{{ t('recent.viewAll') }}</router-link>
            </div>
          </div>

          <div class="table-wrap">
            <table class="table">
              <thead>
                <tr>
                  <th>{{ t('orders.col.orderNo') }}</th>
                  <th>{{ t('recent.col.customer') }}</th>
                  <th>{{ t('orders.col.product') }}</th>
                  <th>{{ t('recent.col.date') }}</th>
                  <th class="num">{{ t('orders.col.total') }}</th>
                  <th>{{ t('orders.col.status') }}</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="o in visibleOrders" :key="o.id" :class="rowClass(o)">
                  <td><code>{{ o.orderNo }}</code></td>
                  <td>{{ o.merchant?.storeName || o.merchant?.username || '—' }}</td>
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
                <tr v-if="!visibleOrders.length">
                  <td colspan="6" class="empty">{{ searchActive ? t('search.noOrders', workspace.search) : t('recent.empty') }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>
      </div>

      <div class="dash-col">
        <section class="card promo-special">
          <div class="promo-special__gift" aria-hidden="true">
            <svg viewBox="0 0 64 64" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round">
              <rect x="10" y="22" width="44" height="32" rx="3" />
              <path d="M10 32h44" /><path d="M32 22v32" />
              <path d="M32 22c-6-12-18-12-18-4 0 6 8 4 18 4 10 0 18 2 18-4 0-8-12-8-18 4Z" />
            </svg>
          </div>
          <div class="promo-special__body">
            <span class="promo-special__tag">{{ t('promoSpecial.title') }}</span>
            <p class="promo-special__text">{{ t('promoSpecial.text', offPct) }}</p>
          </div>
          <button class="btn btn--gold" type="button" @click="router.push('/catalog')">
            {{ t('promoSpecial.cta') }}
          </button>
        </section>
      </div>
    </div>

    <!-- ============ Modals ============ -->
    <QuickRestockModal />
    <StoreProfileModal />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { t } from '../store/i18n'
import { workspace } from '../store/workspace'
import catalog from '../store/catalog'
import SalesChartCard from '../components/SalesChartCard.vue'
import QuickRestockModal from '../components/QuickRestockModal.vue'
import StoreProfileModal from '../components/StoreProfileModal.vue'

const router = useRouter()

const {
  storeName,
  products,
  orders,
  loading,
  alerts,
  inStockCount,
  totalRevenue,
  totalCustomers,
  topSelling,
  recentActivity,
  visibleOrders,
  matchedOrders,
  searchActive,
  imgFailed,
  markImgFailed,
  activeTierLabel,
  tierDiscount,
  deltaOrders,
  deltaRevenue,
  series,
  promoRate,
  statusKey,
  statusTone,
  rowClass,
  downloadReport,
  openStoreProfile,
  loadAll,
  ensureLoaded,
  money,
  formatTime
} = catalog

/** Hero image + a guard so a failed request falls back to the gradient banner. */
const heroFailed = ref(false)
/** Real static asset (Qingdao harbor / May Fourth Square sunset skyline). */
const heroImage = '/images/qingdao-harbor.jpg'

/** Builds a small sparkline path from a numeric series (viewBox 108 x 32). */
function sparkPath(values, w = 108, h = 32) {
  const nums = (values || []).map((v) => Number(v) || 0)
  if (nums.length < 2) return ''
  const min = Math.min(...nums)
  const span = Math.max(...nums) - min || 1
  const stepX = w / (nums.length - 1)
  return nums
    .map((n, i) => `${i === 0 ? 'M' : 'L'}${(i * stepX).toFixed(1)} ${(h - ((n - min) / span) * (h - 4) - 2).toFixed(1)}`)
    .join(' ')
}
const sparkOrders = computed(() => sparkPath(series.value.map((s) => s.orders)))
const sparkRevenue = computed(() => sparkPath(series.value.map((s) => s.revenue)))

/** Real inventory breakdown + radial geometry for the status card. */
const radial = computed(() => {
  const total = products.value.length || 0
  const out = products.value.filter((p) => Number(p.availableStock) === 0).length
  const low = Math.max(0, alerts.value.length - out)
  const inStock = inStockCount.value
  const pct = total ? Math.round((inStock / total) * 100) : 0
  const c = 2 * Math.PI * 54
  return { total, low, out, pct, dash: `${c}`, offset: `${c * (1 - pct / 100)}` }
})

/** Real promo percentage, e.g. "5%". */
const offPct = computed(() => {
  const r = Number(promoRate.value)
  if (!r || Number.isNaN(r)) return '—'
  return `${Math.round((1 - r) * 100)}%`
})

onMounted(ensureLoaded)
</script>
