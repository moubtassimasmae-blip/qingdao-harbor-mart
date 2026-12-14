<template>
  <div class="page">
    <header class="page__head">
      <div>
        <h2 class="page__title">{{ t('orders.title') }}</h2>
        <p class="page__lead">{{ t('orders.lead') }}</p>
      </div>
      <button class="btn btn--ghost" type="button" :disabled="loading" @click="loadOrders">
        {{ loading ? t('orders.refreshing') : t('orders.refresh') }}
      </button>
    </header>

    <!-- Orders -->
    <section class="card">
      <div class="card__head">
        <h3 class="card__title">{{ t('orders.card.title') }}</h3>
        <span class="card__count">{{ t('orders.count', orders.length) }}</span>
      </div>

      <div class="table-wrap">
        <table class="table">
          <thead>
            <tr>
              <th>{{ t('orders.col.orderNo') }}</th>
              <th>{{ t('ordr.customer') }}</th>
              <th>{{ t('orders.col.product') }}</th>
              <th class="num">{{ t('orders.col.qty') }}</th>
              <th class="num">{{ t('orders.col.total') }}</th>
              <th>{{ t('orders.col.status') }}</th>
              <th class="num">{{ t('orders.col.node') }}</th>
              <th class="right">{{ t('orders.col.actions') }}</th>
            </tr>
          </thead>
          <tbody>
            <template v-for="o in orders" :key="o.id">
              <tr>
                <td><code>{{ o.orderNo }}</code></td>
                <td>
                  <button class="linkbtn" type="button" @click="openCustomer(o)" :title="t('ordr.viewCustomer')">
                    {{ customerName(o) }}
                  </button>
                </td>
                <td>
                  <span class="muted">{{ o.product?.skuCode }}</span>
                  {{ o.product?.productName || '' }}
                </td>
                <td class="num">{{ o.quantity }}</td>
                <td class="num">{{ money(o.totalAmount) }}</td>
                <td><span :class="['badge', 'badge--' + statusTone(o.orderStatus)]">{{ t('status.' + statusKey(o.orderStatus)) }}</span></td>
                <td class="num">{{ o.warehouseNode ?? '—' }}</td>
                <td class="right">
                  <button
                    class="btn btn--ghost btn--sm"
                    type="button"
                    @click="toggleTimeline(o)"
                  >{{ expandedId === o.id ? t('orders.hide') : t('ordr.details') }}</button>
                  <button
                    class="btn btn--primary btn--sm"
                    type="button"
                    :disabled="o.orderStatus !== 'APPROVED' || busyId === o.id"
                    @click="dispatchOrder(o)"
                  >{{ t('orders.dispatch') }}</button>
                  <button
                    class="btn btn--danger btn--sm"
                    type="button"
                    :disabled="o.orderStatus !== 'APPROVED' || busyId === o.id"
                    @click="cancelOrder(o)"
                  >{{ t('orders.cancel') }}</button>
                </td>
              </tr>
              <tr v-if="expandedId === o.id" class="timeline-row">
                <td colspan="8">
                  <div class="order-detail">
                    <div class="order-detail__col">
                      <div class="order-detail__title">{{ t('ordr.details') }}</div>
                      <div class="order-detail__product">
                        <span class="order-detail__thumb">{{ o.product?.skuCode || '☕' }}</span>
                        <div>
                          <div class="order-detail__name">{{ o.product?.productName || '—' }}</div>
                          <div class="muted"><code>{{ o.product?.skuCode || '—' }}</code></div>
                        </div>
                      </div>
                      <div class="summary-row"><span>{{ t('dash.modal.wholesalePrice') }}</span><strong>{{ money(o.product?.wholesalePrice) }}</strong></div>
                      <div class="summary-row"><span>{{ t('dash.modal.quantity') }}</span><strong>{{ o.quantity }}</strong></div>
                      <div class="summary-row"><span>{{ t('orders.col.total') }}</span><strong>{{ money(o.totalAmount) }}</strong></div>
                      <div class="summary-row"><span>{{ t('dash.modal.node') }}</span><strong>{{ o.warehouseNode ?? '—' }}</strong></div>
                      <div class="summary-row"><span>{{ t('dash.modal.created') }}</span><strong>{{ formatTime(o.createdAt) }}</strong></div>
                    </div>

                    <div class="order-detail__col">
                      <div class="order-detail__title">{{ t('ordr.customerInfo') }}</div>
                      <div class="summary-row"><span>{{ t('dash.kpi.storeName') }}</span><strong>{{ customerName(o) }}</strong></div>
                      <div class="summary-row"><span>{{ t('store.owner') }}</span><strong>{{ o.merchant?.username || '—' }}</strong></div>
                      <div class="summary-row"><span>{{ t('dash.kpi.tier') }}</span><strong>{{ o.merchant?.tier || '—' }}</strong></div>
                      <div class="summary-row"><span>{{ t('dash.kpi.credit') }}</span><strong>{{ money(o.merchant?.creditBalance) }}</strong></div>
                      <button class="btn btn--ghost btn--sm" type="button" @click="openCustomer(o)">{{ t('ordr.viewCustomer') }}</button>
                    </div>

                    <div class="order-detail__col order-detail__col--wide">
                      <div class="timeline" style="padding: 0;">
                        <div class="timeline__title">{{ t('ordr.tracking') }}</div>
                        <ol v-if="o.events?.length" class="timeline__list">
                          <li v-for="(ev, i) in o.events" :key="i" class="timeline__item">
                            <span class="timeline__dot" :class="'timeline__dot--' + eventTone(ev.eventType)"></span>
                            <div class="timeline__body">
                              <div class="timeline__head">
                                <span class="timeline__type">{{ ev.eventType }}</span>
                                <span :class="['badge', 'badge--' + statusTone(ev.status)]">{{ t('status.' + statusKey(ev.status)) }}</span>
                                <span class="timeline__time">{{ formatTime(ev.createdAt) }}</span>
                              </div>
                              <div class="timeline__detail">{{ ev.detail }}</div>
                              <div v-if="ev.warehouseNode" class="timeline__meta">{{ t('orders.timeline.node', ev.warehouseNode) }}</div>
                            </div>
                          </li>
                        </ol>
                        <p v-else class="muted">{{ t('orders.timeline.noEvents') }}</p>
                      </div>
                    </div>
                  </div>
                </td>
              </tr>
            </template>
            <tr v-if="!orders.length">
              <td colspan="8" class="empty">{{ t('orders.empty') }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- Restock planning -->
    <section class="card">
      <div class="card__head">
        <h3 class="card__title">{{ t('ordr.plan.title') }}</h3>
        <span class="badge badge--warn">{{ t('vendor.demo') }}</span>
      </div>
      <p class="card__note" style="margin-top: -6px;">{{ t('ordr.plan.hint') }}</p>

      <div class="plan-layout">
        <div class="plan-form">
          <label class="field">
            <span class="field__label">{{ t('dash.modal.product') }}</span>
            <select v-model="plan.productId" class="field__input">
              <option value="">{{ t('ordr.plan.selectProduct') }}</option>
              <option v-for="p in products" :key="p.id" :value="p.id">
                {{ p.productName }} ({{ p.availableStock }})
              </option>
            </select>
          </label>

          <label class="field">
            <span class="field__label">{{ t('ordr.plan.supplier') }}</span>
            <select v-model="plan.supplierId" class="field__input">
              <option v-for="s in SUPPLIERS" :key="s.id" :value="s.id">{{ s.name }}</option>
            </select>
          </label>

          <label class="field">
            <span class="field__label">{{ t('dash.modal.quantity') }}</span>
            <input v-model.number="plan.quantity" class="field__input" type="number" min="1" />
          </label>

          <div class="plan-summary">
            <div class="summary-row"><span>{{ t('dash.modal.wholesalePrice') }}</span><strong>{{ money(planUnitPrice) }}</strong></div>
            <div class="summary-row"><span>{{ t('billing.tier') }}</span><strong>×{{ tierDiscount.toFixed(2) }}</strong></div>
            <div class="summary-row"><span>{{ t('ordr.plan.estCost') }}</span><strong class="plan-summary__total">{{ money(planEstCost) }}</strong></div>
          </div>

          <p v-if="planMessage" :class="['payment-status', 'payment-status--' + planMessage.tone]">{{ planMessage.text }}</p>

          <button class="btn btn--primary btn--block" type="button" :disabled="!planValid || planning" @click="confirmPlan">
            {{ planning ? t('dash.batch.submitting') : t('ordr.plan.confirm') }}
          </button>
        </div>

        <div class="plan-suggest">
          <div class="plan-suggest__head">{{ t('ordr.plan.suggest') }}</div>
          <button
            v-for="p in lowStockProducts"
            :key="p.id"
            type="button"
            :class="['plan-suggest__item', { 'plan-suggest__item--active': plan.productId === p.id }]"
            @click="pickPlanProduct(p)"
          >
            <span class="plan-suggest__name">{{ p.productName }}</span>
            <span class="plan-suggest__sku"><code>{{ p.skuCode }}</code></span>
            <span :class="['badge', p.availableStock <= 0 ? 'badge--danger' : 'badge--warn']">
              {{ t('alerts.remaining', p.availableStock) }}
            </span>
          </button>
          <p v-if="!lowStockProducts.length" class="muted">{{ t('ordr.plan.none') }}</p>
        </div>
      </div>
    </section>

    <!-- Restock history -->
    <section class="card">
      <div class="card__head">
        <h3 class="card__title">{{ t('ordr.history.title') }}</h3>
        <div class="card__head-tools">
          <span class="card__count">{{ planHistory.length }}</span>
          <button v-if="planHistory.length" class="btn btn--ghost btn--sm" type="button" @click="clearPlanHistory">
            {{ t('dash.batch.clear') }}
          </button>
        </div>
      </div>
      <div v-if="planHistory.length" class="table-wrap">
        <table class="table">
          <thead>
            <tr>
              <th>{{ t('ordr.history.planned') }}</th>
              <th>{{ t('dash.modal.product') }}</th>
              <th>{{ t('ordr.history.supplier') }}</th>
              <th class="num">{{ t('ordr.history.qty') }}</th>
              <th class="num">{{ t('ordr.history.cost') }}</th>
              <th>{{ t('ordr.history.status') }}</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in planHistory" :key="row.id">
              <td>{{ formatTime(row.plannedAt) }}</td>
              <td>
                <span class="muted">{{ row.skuCode }}</span>
                {{ row.productName }}
              </td>
              <td>{{ row.supplier }}</td>
              <td class="num">{{ row.quantity }}</td>
              <td class="num">{{ money(row.estCost) }}</td>
              <td><span class="badge badge--ok">{{ row.status }}</span></td>
            </tr>
          </tbody>
        </table>
      </div>
      <p v-else class="muted">{{ t('ordr.history.empty') }}</p>
    </section>

    <!-- Governance demos -->
    <section class="card">
      <div class="card__head">
        <h3 class="card__title">{{ t('orders.gov.title') }}</h3>
        <span class="badge badge--info">{{ t('orders.gov.badge') }}</span>
      </div>

      <div class="demo-grid">
        <!-- Sentinel -->
        <article class="demo">
          <h4 class="demo__title">{{ t('orders.sentinel.title') }}</h4>
          <p class="demo__desc" v-html="t('orders.sentinel.desc')"></p>
          <div class="demo__actions">
            <button class="btn btn--primary btn--sm" type="button" :disabled="busy.sentinel" @click="runSentinelBurst">
              {{ busy.sentinel ? t('orders.sentinel.running') : t('orders.sentinel.run') }}
            </button>
            <button class="btn btn--ghost btn--sm" type="button" :disabled="busy.degrade" @click="runDegradeDemo">
              {{ busy.degrade ? t('orders.sentinel.running') : t('orders.sentinel.single') }}
            </button>
          </div>
          <div v-if="sentinel" class="tally">
            <span class="tally__item tally__item--ok">200 × {{ sentinel.ok }}</span>
            <span class="tally__item tally__item--warn">429 × {{ sentinel.throttled }}</span>
            <span class="tally__item tally__item--degraded">503 × {{ sentinel.degraded }}</span>
            <span class="tally__item">other × {{ sentinel.other }}</span>
          </div>
          <p v-if="sentinel?.sample" class="demo__sample">{{ sentinel.sample }}</p>
          <div v-if="degradeResult" class="tally">
            <span class="tally__item tally__item--degraded">{{ t('orders.single.call', degradeResult.code) }}</span>
          </div>
          <p v-if="degradeResult" class="demo__sample">{{ degradeResult.msg }}</p>
        </article>

        <!-- LoadBalancer -->
        <article class="demo">
          <h4 class="demo__title">{{ t('orders.lb.title') }}</h4>
          <p class="demo__desc" v-html="t('orders.lb.desc')"></p>
          <div class="demo__actions">
            <button class="btn btn--primary btn--sm" type="button" :disabled="busy.lb" @click="runLbPing">
              {{ busy.lb ? t('orders.lb.pinging') : t('orders.lb.ping') }}
            </button>
          </div>
          <div v-if="lbPings.length" class="tally">
            <span v-for="(count, port) in lbCounts" :key="port" class="tally__item tally__item--ok">
              :{{ port }} × {{ count }}
            </span>
          </div>
          <p v-if="lbPings.length" class="demo__sample">
            {{ t('orders.lb.sequence', lbPings.join(' → ')) }}
          </p>
        </article>

        <!-- 401 -->
        <article class="demo">
          <h4 class="demo__title">{{ t('orders.auth.title') }}</h4>
          <p class="demo__desc" v-html="t('orders.auth.desc')"></p>
          <div class="demo__actions">
            <button class="btn btn--primary btn--sm" type="button" :disabled="busy.unauth" @click="runUnauthorizedTest">
              {{ busy.unauth ? t('orders.auth.sending') : t('orders.auth.send') }}
            </button>
          </div>
          <div v-if="unauthorized" class="tally">
            <span :class="['tally__item', unauthorized.status === 401 ? 'tally__item--degraded' : 'tally__item--warn']">
              HTTP {{ unauthorized.status }}
            </span>
            <span class="tally__item">{{ unauthorized.code }}</span>
          </div>
          <p v-if="unauthorized" class="demo__sample">{{ unauthorized.message }}</p>
        </article>
      </div>
    </section>

    <!-- Customer profile modal -->
    <div v-if="customer" class="modal" @click.self="customer = null">
      <div class="modal__panel">
        <div class="modal__head">
          <h3>{{ t('ordr.customerInfo') }}</h3>
          <button class="modal__close" type="button" @click="customer = null">×</button>
        </div>
        <div class="modal__body">
          <div class="summary-row"><span>{{ t('dash.kpi.storeName') }}</span><strong>{{ customerName(customer) }}</strong></div>
          <div class="summary-row"><span>{{ t('store.owner') }}</span><strong>{{ customer.merchant?.username || '—' }}</strong></div>
          <div class="summary-row"><span>{{ t('dash.kpi.tier') }}</span><strong>{{ customer.merchant?.tier || '—' }}</strong></div>
          <div class="summary-row"><span>{{ t('dash.kpi.credit') }}</span><strong>{{ money(customer.merchant?.creditBalance) }}</strong></div>
          <div class="summary-row">
            <span>{{ t('store.status') }}</span>
            <strong>{{ isActive(customer.merchant) ? t('store.active') : t('store.inactive') }}</strong>
          </div>
        </div>
        <div class="modal__foot">
          <button class="btn btn--ghost" type="button" @click="customer = null">{{ t('dash.modal.close') }}</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { procurementApi, warehouseApi, probe, anon } from '../api'
import { session } from '../store/session'
import { toast } from '../store/toast'
import { agentRefresh } from '../store/agentRefresh'
import { t } from '../store/i18n'

const orders = ref([])
const products = ref([])
const loading = ref(false)
const busyId = ref(null)
const expandedId = ref(null)
const customer = ref(null)

const busy = reactive({ sentinel: false, degrade: false, lb: false, unauth: false })
const sentinel = ref(null)
const degradeResult = ref(null)
const lbPings = ref([])
const unauthorized = ref(null)

const lbCounts = computed(() => {
  const counts = {}
  for (const port of lbPings.value) counts[port] = (counts[port] || 0) + 1
  return counts
})

function money(value) {
  const n = Number(value)
  if (value === null || value === undefined || Number.isNaN(n)) return '—'
  return '$' + n.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function round2(n) {
  return Math.round((Number(n) + Number.EPSILON) * 100) / 100
}

function customerName(o) {
  return o?.merchant?.storeName || o?.merchant?.username || '—'
}
function isActive(m) {
  return m?.status === undefined || Number(m.status) === 1
}
function openCustomer(o) {
  customer.value = o
}

function statusTone(status) {
  switch (status) {
    case 'APPROVED': return 'info'
    case 'DISPATCHED': return 'ok'
    case 'CANCELLED': return 'danger'
    default: return 'muted'
  }
}

function statusKey(status) {
  switch (status) {
    case 'DISPATCHED': return 'completed'
    case 'APPROVED': return 'processing'
    case 'CANCELLED': return 'cancelled'
    default: return 'pending'
  }
}

/** Colour the timeline dot by lifecycle event type. */
function eventTone(eventType) {
  switch (eventType) {
    case 'CREATED_APPROVED': return 'info'
    case 'DISPATCHED': return 'ok'
    case 'CANCELLED_REFUNDED': return 'danger'
    default: return 'muted'
  }
}

/** Render an ISO LocalDateTime as a compact "YYYY-MM-DD HH:mm:ss" string. */
function formatTime(value) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 19)
}

function toggleTimeline(order) {
  expandedId.value = expandedId.value === order.id ? null : order.id
}

/* ------------------------------------------------------------ restock plan */
/**
 * There is no supplier entity in the backend, so suppliers are clearly-labelled
 * SAMPLE data mapped onto the two warehouse nodes that actually fulfil the stock.
 */
const SUPPLIERS = [
  { id: 'sup-a', name: 'Harbor Wholesale Depot A · :8081', node: '8081', leadDays: 2, rating: 4.8 },
  { id: 'sup-b', name: 'Harbor Wholesale Depot B · :8082', node: '8082', leadDays: 3, rating: 4.6 }
]

const TIER_DISCOUNT = { SILVER: 0.95, GOLD: 0.9, 'UNLIMITED PRO': 0.82 }
const tierDiscount = computed(
  () => TIER_DISCOUNT[(session.merchant?.tier || 'SILVER').toUpperCase()] ?? 0.95
)

const PLAN_KEY = 'restock.planHistory'
const LOW_STOCK = 50

const plan = reactive({ productId: '', supplierId: SUPPLIERS[0].id, quantity: 30 })
const planning = ref(false)
const planMessage = ref(null)

const planHistory = ref(loadPlanHistory())

function loadPlanHistory() {
  try {
    const raw = JSON.parse(localStorage.getItem(PLAN_KEY) || '[]')
    return Array.isArray(raw) ? raw : []
  } catch (e) {
    return []
  }
}
function persistPlanHistory() {
  try {
    localStorage.setItem(PLAN_KEY, JSON.stringify(planHistory.value))
  } catch (e) {
    /* storage unavailable — the history simply won't persist */
  }
}
function clearPlanHistory() {
  planHistory.value = []
  persistPlanHistory()
  toast.info(t('ordr.history.cleared'))
}

const planProduct = computed(() => products.value.find((p) => Number(p.id) === Number(plan.productId)))
const planPromo = computed(() => Number(planProduct.value?.promoRate) || 1)
const planUnitPrice = computed(() => {
  if (!planProduct.value) return 0
  return round2(Number(planProduct.value.wholesalePrice) * tierDiscount.value * planPromo.value)
})
const planEstCost = computed(() => round2(planUnitPrice.value * (Number(plan.quantity) || 0)))
const planValid = computed(() => !!planProduct.value && Number(plan.quantity) > 0)

const lowStockProducts = computed(() =>
  products.value
    .filter((p) => Number(p.availableStock) <= LOW_STOCK)
    .sort((a, b) => Number(a.availableStock) - Number(b.availableStock))
    .slice(0, 6)
)

function pickPlanProduct(p) {
  plan.productId = p.id
  plan.quantity = p.minOrderQty || 1
}

function newIdempotencyKey() {
  const c = window.crypto
  if (c && typeof c.randomUUID === 'function') return c.randomUUID()
  return 'rk-' + Date.now().toString(36) + '-' + Math.random().toString(36).slice(2, 10)
}

async function confirmPlan() {
  const merchantId = session.merchant?.id
  if (!merchantId || !planValid.value) return
  const product = planProduct.value
  const supplier = SUPPLIERS.find((s) => s.id === plan.supplierId) || SUPPLIERS[0]
  planning.value = true
  planMessage.value = null
  try {
    const result = await procurementApi.restock(
      { merchantId, productId: product.id, quantity: Number(plan.quantity) },
      newIdempotencyKey()
    )
    const orderNo = result?.orderNo || '—'
    planMessage.value = { tone: 'ok', text: t('ordr.plan.confirmed', orderNo) }
    toast.success(t('ordr.plan.confirmed', orderNo))
    planHistory.value = [
      {
        id: 'PL-' + Date.now(),
        plannedAt: new Date().toISOString(),
        productName: product.productName,
        skuCode: product.skuCode,
        supplier: supplier.name,
        quantity: Number(plan.quantity),
        estCost: planEstCost.value,
        status: result?.orderStatus || 'APPROVED',
        orderNo
      },
      ...planHistory.value
    ]
    persistPlanHistory()
    await Promise.all([loadOrders(), loadProducts()])
  } catch (e) {
    planMessage.value = { tone: 'danger', text: e?.message || t('payment.failed', 'restock', '') }
  } finally {
    planning.value = false
  }
}

/** Classify a probe response by its unified Result code (falls back to HTTP status). */
function classify(res) {
  const body = res?.data || {}
  const code = typeof body.code === 'number' ? body.code : res?.status
  if (code === 200) return { kind: 'ok', code, msg: body.msg || 'ok' }
  if (code === 429) return { kind: 'throttled', code, msg: body.msg }
  if (code === 503) return { kind: 'degraded', code, msg: body.msg }
  return { kind: 'other', code, msg: body.msg || ('HTTP ' + res?.status) }
}

async function loadOrders() {
  loading.value = true
  try {
    orders.value = (await procurementApi.listOrders()) || []
  } catch (e) {
    /* handled globally */
  } finally {
    loading.value = false
  }
}

async function loadProducts() {
  try {
    products.value = (await warehouseApi.listProducts()) || []
  } catch (e) {
    /* handled globally */
  }
}

async function dispatchOrder(order) {
  busyId.value = order.id
  try {
    await procurementApi.dispatch(order.id)
    toast.success(t('orders.dispatched', order.orderNo))
    await loadOrders()
  } catch (e) {
    /* handled globally */
  } finally {
    busyId.value = null
  }
}

async function cancelOrder(order) {
  if (!window.confirm(t('orders.confirmCancel', order.orderNo))) return
  busyId.value = order.id
  try {
    await procurementApi.cancel(order.id)
    toast.success(t('orders.cancelled', order.orderNo))
    await loadOrders()
  } catch (e) {
    /* handled globally */
  } finally {
    busyId.value = null
  }
}

async function runSentinelBurst() {
  busy.sentinel = true
  const tally = { ok: 0, throttled: 0, degraded: 0, other: 0 }
  let sample = ''
  try {
    const calls = []
    for (let i = 0; i < 30; i++) {
      calls.push(probe.get('/api/procurement/degrade/test', { params: { fail: i % 2 === 1 } }))
    }
    const results = await Promise.allSettled(calls)
    for (const r of results) {
      if (r.status !== 'fulfilled') {
        tally.other++
        continue
      }
      const c = classify(r.value)
      tally[c.kind]++
      if (!sample && c.kind !== 'ok') sample = c.code + ' · ' + c.msg
    }
    sentinel.value = { ...tally, sample }
    toast.info(t('orders.sentinel.toast', tally.ok, tally.throttled, tally.degraded, tally.other))
  } finally {
    busy.sentinel = false
  }
}

async function runDegradeDemo() {
  busy.degrade = true
  try {
    const res = await probe.get('/api/procurement/degrade/test', { params: { fail: true } })
    const c = classify(res)
    degradeResult.value = c
    if (c.code === 503) toast.warn(t('orders.degrade.warn', c.msg))
    else toast.info(t('orders.degrade.info', c.code, c.msg))
  } finally {
    busy.degrade = false
  }
}

async function runLbPing() {
  busy.lb = true
  try {
    const calls = []
    for (let i = 0; i < 10; i++) calls.push(probe.get('/api/warehouse/lb/port'))
    const results = await Promise.allSettled(calls)
    const ports = []
    for (const r of results) {
      if (r.status === 'fulfilled') {
        const body = r.value.data || {}
        const served = body.data?.servedByPort
        if (served) ports.push(served)
      }
    }
    lbPings.value = ports
    const distinct = [...new Set(ports)]
    if (distinct.length > 1) toast.success(t('orders.lb.ok', distinct.join(', ')))
    else toast.warn(t('orders.lb.same', distinct[0] ?? '—'))
  } finally {
    busy.lb = false
  }
}

async function runUnauthorizedTest() {
  busy.unauth = true
  try {
    const res = await anon.get('/api/warehouse/lb/port')
    const body = res.data || {}
    unauthorized.value = {
      status: res.status,
      code: body.code ?? '—',
      message: body.msg || JSON.stringify(body)
    }
    if (res.status === 401) toast.success(t('orders.auth.ok'))
    else toast.warn(t('orders.auth.bad', res.status))
  } catch (e) {
    unauthorized.value = { status: 'network error', code: '—', message: e.message }
  } finally {
    busy.unauth = false
  }
}

/** The AI Restock Copilot created / cancelled an order — reload the orders table. */
watch(() => agentRefresh.tick, () => loadOrders())

onMounted(async () => {
  await Promise.all([loadOrders(), loadProducts()])
})
</script>
