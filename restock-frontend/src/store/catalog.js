/**
 * Shared catalog / operations store.
 *
 * Every dashboard section used to live inside one long `DashboardView`. Navigation
 * is now real routes, so the data loading, derived analytics and the CRUD/payment
 * actions that the pages share live here. The store is a module-level singleton:
 * each route imports it and destructures only the bindings it needs, so no page
 * re-fetches or duplicates state.
 *
 * Data provenance is unchanged: merchant + products + orders come from the live
 * backend, supplier PROFILE data is clearly-labelled SAMPLE data, and the
 * inventory add/edit/delete overlay is a browser-only demo (`restock.inventoryDemo`).
 */
import { computed, reactive, ref, watch } from 'vue'
import { merchantApi, warehouseApi, procurementApi, probe, anon } from '../api'
import { session } from './session'
import { toast } from './toast'
import { agentRefresh } from './agentRefresh'
import { t, locale } from './i18n'
import { workspace, setNotifications, setSearchMatches } from './workspace'
import { settings } from './settings'
import {
  createPaymentIntent,
  PaymentError,
  PAYMENT_METHODS,
  paymentLedger,
  recordTransaction,
  downloadReceipt
} from './payments'
import imgSku1001 from '../assets/products/sku-1001-organic-roast-coffee-beans.jpg'
import imgSku1002 from '../assets/products/sku-1002-arabica-green-coffee-beans.jpg'
import imgSku1003 from '../assets/products/sku-1003-premium-tea-leaves.jpg'
import imgSku1004 from '../assets/products/sku-1004-bulk-refined-sugar.jpg'
import imgSku1005 from '../assets/products/sku-1005-palm-cooking-oil.jpg'
import imgSku1006 from '../assets/products/sku-1006-roasted-peanut-snack.jpg'
import imgSku1007 from '../assets/products/sku-1007-cocoa-powder.jpg'
import imgSku1008 from '../assets/products/sku-1008-matcha.jpg'
import imgSku1009 from '../assets/products/sku-1009-mint.jpg'

/* ------------------------------------------------------------------ state */
const merchant = ref(session.merchant)
const products = ref([])
const orders = ref([])
const warehousePort = ref(null)
const promoRate = ref(null)
const loading = ref(false)

const RANGES = ['7d', '30d', '3m', '1y']
const range = ref('7d')

/** Low-stock thresholds (units), driven by the Settings preference. */
const lowStockThreshold = computed(() => settings.lowStockThreshold)
const criticalThreshold = computed(() => Math.min(20, settings.lowStockThreshold))

const imgFailed = reactive({})

const activeProduct = ref(null)
const quantity = ref(1)
const submitting = ref(false)
const restockResult = ref(null)
const restockKey = ref(null)

const batch = ref([])
const batchSubmitting = ref(false)

/* ------------------------------------------------------------ payments state */
const restockMethod = ref('')
const restockMessage = ref(null)
const batchMethod = ref('')
const batchMessage = ref(null)
const billingMethod = ref('')
const topupAmount = ref(500)
const TOPUP_AMOUNTS = [100, 500, 1000, 5000]

const storeProfileOpen = ref(false)

function openStoreProfile() {
  storeProfileOpen.value = true
}

/* ------------------------------------------------------- images (fallback) */
/** Real bundled catalogue photography keyed by SKU (no generated placeholders). */
const PRODUCT_IMAGES = {
  'SKU-1001': imgSku1001,
  'SKU-1002': imgSku1002,
  'SKU-1003': imgSku1003,
  'SKU-1004': imgSku1004,
  'SKU-1005': imgSku1005,
  'SKU-1006': imgSku1006,
  'SKU-1007': imgSku1007,
  'SKU-1008': imgSku1008,
  'SKU-1009': imgSku1009,
  // Extended Qingdao Harbor Mart range — each SKU reuses real commercial
  // photography from the closest product category.
  'SKU-1010': imgSku1002,
  'SKU-1011': imgSku1003,
  'SKU-1012': imgSku1004,
  'SKU-1013': imgSku1005,
  'SKU-1014': imgSku1006,
  'SKU-1015': imgSku1007,
  'SKU-1016': imgSku1004,
  'SKU-1017': imgSku1008,
  'SKU-1018': imgSku1005,
  'SKU-1019': imgSku1009,
  'SKU-1020': imgSku1001
}

/** Static neutral fallback for any SKU without a bundled photo. */
const PRODUCT_PLACEHOLDER = '/images/product-placeholder.jpg'

function productImage(p) {
  const sku = String(p.skuCode || '').toUpperCase()
  return PRODUCT_IMAGES[sku] || PRODUCT_PLACEHOLDER
}

function markImgFailed(id) {
  imgFailed[id] = true
}

/* ------------------------------------------------------------- derived data */
const storeName = computed(
  () => merchant.value?.storeName || merchant.value?.username || t('nav.brand')
)

/** Whether the merchant account is enabled (status 1); unknown is treated as active. */
const merchantActive = computed(
  () => merchant.value?.status === undefined || Number(merchant.value.status) === 1
)

const alerts = computed(() =>
  products.value
    .filter((p) => Number(p.availableStock) <= lowStockThreshold.value)
    .sort((a, b) => Number(a.availableStock) - Number(b.availableStock))
)

const maxStock = computed(() =>
  Math.max(1, ...products.value.map((p) => Number(p.availableStock) || 0))
)

const inStockCount = computed(() => products.value.length - alerts.value.length)

function isLow(p) {
  return Number(p.availableStock) <= lowStockThreshold.value
}
function isCritical(p) {
  return Number(p.availableStock) <= criticalThreshold.value
}
function stockPercent(p) {
  return Math.round((Number(p.availableStock) / maxStock.value) * 100)
}

const totalRevenue = computed(() =>
  round2(
    orders.value.reduce(
      (sum, o) => sum + (o.orderStatus === 'CANCELLED' ? 0 : Number(o.totalAmount) || 0),
      0
    )
  )
)

const pendingRestock = computed(
  () => orders.value.filter((o) => o.orderStatus === 'APPROVED').length
)

/** All orders, newest first. */
const sortedOrders = computed(() =>
  orders.value
    .slice()
    .sort((a, b) => (parseDate(b.createdAt) || 0) - (parseDate(a.createdAt) || 0))
)
const recentOrders = computed(() => sortedOrders.value.slice(0, 8))

/* --------------------------------------------------- dashboard analytics */
/** Distinct wholesale buyers seen across the live order book. */
const totalCustomers = computed(() => {
  const set = new Set()
  for (const o of orders.value) {
    const name = o.merchant?.storeName || o.merchant?.username
    if (name) set.add(String(name))
  }
  return set.size
})

/** Best-selling products, aggregated from the live order book. */
const soldBySku = computed(() => {
  const map = new Map()
  for (const o of orders.value) {
    if (o.orderStatus === 'CANCELLED') continue
    const p = o.product || {}
    const key = String(p.skuCode || p.productName || o.orderNo)
    const entry = map.get(key) || {
      key,
      sku: p.skuCode || '—',
      name: p.productName || '—',
      units: 0,
      revenue: 0,
      image: productImage({ skuCode: p.skuCode, productName: p.productName })
    }
    entry.units += Number(o.quantity) || 0
    entry.revenue = round2(entry.revenue + (Number(o.totalAmount) || 0))
    map.set(key, entry)
  }
  return Array.from(map.values()).sort((a, b) => b.units - a.units || b.revenue - a.revenue)
})

const topSelling = computed(() => soldBySku.value.slice(0, 5))

/* ------------------------------------------------- reports & analytics */
/** Best-selling products (top 6 by units). */
const bestSellers = computed(() => soldBySku.value.slice(0, 6))
const maxBestUnits = computed(() => Math.max(1, ...bestSellers.value.map((r) => r.units)))

/** Per-product sell-through: units sold / (units sold + remaining stock). */
const inventoryPerf = computed(() => {
  const soldMap = new Map(soldBySku.value.map((r) => [r.key, r.units]))
  return products.value
    .map((p) => {
      const sold = soldMap.get(String(p.skuCode || p.productName || p.id)) || 0
      const stock = Number(p.availableStock) || 0
      const total = sold + stock
      const pct = total > 0 ? Math.round((sold / total) * 100) : 0
      const tone = pct >= 66 ? 'ok' : pct >= 33 ? 'gold' : 'danger'
      return { id: p.id, name: p.productName || p.skuCode || '—', sold, stock, pct, tone }
    })
    .sort((a, b) => b.pct - a.pct || b.sold - a.sold)
    .slice(0, 6)
})

/** Restock units + revenue per bucket for the active range. */
const restockSeries = computed(() => {
  const buckets = buildBuckets(range.value)
  const data = buckets.map((b) => ({ label: b.label, qty: 0, revenue: 0 }))
  for (const o of orders.value) {
    if (o.orderStatus === 'CANCELLED') continue
    const ts = parseDate(o.createdAt)
    if (ts === null) continue
    const idx = buckets.findIndex((b) => ts >= b.from && ts <= b.to)
    if (idx === -1) continue
    data[idx].qty += Number(o.quantity) || 0
    data[idx].revenue = round2(data[idx].revenue + (Number(o.totalAmount) || 0))
  }
  return data
})
const maxRestockQty = computed(() => Math.max(1, ...restockSeries.value.map((d) => d.qty)))

/** Bar height/width as a percentage of the max value (min 2% so it stays visible). */
function barPct(v, max) {
  const pct = max > 0 ? ((Number(v) || 0) / max) * 100 : 0
  return Math.max(2, Math.round(pct)) + '%'
}

/** Combined activity feed: recent orders (newest first) then live stock alerts. */
const recentActivity = computed(() => {
  const items = []
  for (const o of sortedOrders.value.slice(0, 6)) {
    items.push({
      tone: 'order',
      ts: parseDate(o.createdAt) || 0,
      time: formatTime(o.createdAt),
      text: t('activity.order', o.orderNo, o.product?.productName || o.merchant?.storeName || '—')
    })
  }
  for (const p of alerts.value.slice(0, 4)) {
    items.push({
      tone: isCritical(p) ? 'danger' : 'warn',
      ts: 0,
      time: '',
      text: isCritical(p)
        ? t('activity.stockCritical', p.productName, p.availableStock)
        : t('activity.stockLow', p.productName, p.availableStock)
    })
  }
  return items.sort((a, b) => b.ts - a.ts).slice(0, 8)
})

/* ------------------------------------------------------------- global search */
const searchQuery = computed(() => (workspace.search || '').trim().toLowerCase())
const searchActive = computed(() => searchQuery.value.length > 0)

function productMatches(p, q) {
  return (
    String(p.productName || '').toLowerCase().includes(q) ||
    String(p.skuCode || '').toLowerCase().includes(q)
  )
}
function orderMatches(o, q) {
  return (
    String(o.orderNo || '').toLowerCase().includes(q) ||
    String(o.merchant?.storeName || '').toLowerCase().includes(q) ||
    String(o.merchant?.username || '').toLowerCase().includes(q) ||
    String(o.product?.productName || '').toLowerCase().includes(q) ||
    String(o.product?.skuCode || '').toLowerCase().includes(q)
  )
}

/** Catalog rows matching the search (product name or SKU). */
const filteredProducts = computed(() => {
  const q = searchQuery.value
  if (!q) return products.value
  return products.value.filter((p) => productMatches(p, q))
})

/** Orders matching the search (order id / customer / item). */
const matchedOrders = computed(() => {
  const q = searchQuery.value
  if (!q) return []
  return sortedOrders.value.filter((o) => orderMatches(o, q))
})

/** The rows the Recent Orders table shows for the current query. */
const visibleOrders = computed(() =>
  (searchActive.value ? matchedOrders.value : recentOrders.value).slice(0, 8)
)

/* ------------------------------------------------- suppliers & customers */
/**
 * There is no supplier entity in the backend, so supplier PROFILE data
 * (contact / lead time / rating) is clearly-labelled SAMPLE data. Each supplier
 * maps onto one warehouse node and lists the live catalog SKUs that node serves.
 */
const suppliers = computed(() => {
  const list = [
    { id: 'sup-a', name: 'Harbor Wholesale Depot A', node: 'A', port: 8081, contact: '+86 532 8800 8081', leadDays: 2, rating: 4.8, products: [] },
    { id: 'sup-b', name: 'Harbor Wholesale Depot B', node: 'B', port: 8082, contact: '+86 532 8800 8082', leadDays: 3, rating: 4.6, products: [] }
  ]
  for (const p of products.value) {
    const port = Number(p.servedByPort)
    const s = list.find((x) => x.port === port) || list[0]
    s.products.push(p)
  }
  return list
})

/** Wholesale buyers aggregated from the LIVE order book (the platform's customers). */
const customers = computed(() => {
  const map = new Map()
  for (const o of orders.value) {
    const m = o.merchant || {}
    const key = String(m.id ?? m.storeName ?? m.username ?? o.orderNo)
    const entry = map.get(key) || {
      key,
      storeName: m.storeName || m.username || '—',
      username: m.username || '—',
      tier: m.tier || '—',
      orders: 0,
      spend: 0,
      lastOrder: null,
      orderList: []
    }
    if (o.orderStatus !== 'CANCELLED') {
      entry.orders += 1
      entry.spend = round2(entry.spend + (Number(o.totalAmount) || 0))
    }
    const ts = parseDate(o.createdAt)
    if (ts && (!entry.lastOrder || ts > entry.lastOrder)) entry.lastOrder = ts
    entry.orderList.push(o)
    map.set(key, entry)
  }
  return Array.from(map.values())
    .map((c) => {
      c.avgOrder = c.orders ? round2(c.spend / c.orders) : 0
      c.orderList = c.orderList
        .slice()
        .sort((a, b) => (parseDate(b.createdAt) || 0) - (parseDate(a.createdAt) || 0))
        .slice(0, 5)
      return c
    })
    .sort((a, b) => b.spend - a.spend)
})

function buyerInitials(c) {
  const name = c.storeName || c.username || '?'
  return name.split(/\s+/).map((w) => w[0]).join('').slice(0, 2).toUpperCase()
}
function lastOrderLabel(c) {
  return c.lastOrder ? formatTime(new Date(c.lastOrder).toISOString()) : '—'
}

/* ----------------------------------------------------- inventory (local demo) */
/**
 * The warehouse endpoints are read-only, so add / edit / delete here are a
 * clearly-labelled LOCAL DEMO overlay persisted in this browser only. It never
 * writes to the backend and never changes the live stock the services return.
 */
const INV_KEY = 'restock.inventoryDemo'
const INV_FILTERS = [
  { id: 'all', labelKey: 'inv.filterAll' },
  { id: 'in', labelKey: 'inv.filterIn' },
  { id: 'low', labelKey: 'inv.filterLow' },
  { id: 'out', labelKey: 'inv.filterOut' }
]

const invQuery = ref('')
const invFilter = ref('all')
const invCategory = ref('')

function loadInvOverlay() {
  try {
    const raw = JSON.parse(localStorage.getItem(INV_KEY) || '{}')
    return { edits: raw.edits || {}, added: raw.added || [], removed: raw.removed || [] }
  } catch (e) {
    return { edits: {}, added: [], removed: [] }
  }
}
const invOverlay = ref(loadInvOverlay())

function persistInv() {
  try {
    localStorage.setItem(INV_KEY, JSON.stringify(invOverlay.value))
  } catch (e) {
    /* storage unavailable — the demo simply won't persist */
  }
}

const CATEGORY_HINTS = [
  { cat: 'Coffee', kw: ['coffee', 'arabica', 'roast', 'espresso'] },
  { cat: 'Tea', kw: ['tea', 'matcha', 'mint'] },
  { cat: 'Sugar', kw: ['sugar'] },
  { cat: 'Cooking Oil', kw: ['oil'] },
  { cat: 'Snacks', kw: ['peanut', 'snack', 'cocoa', 'nut'] }
]
function seedCategory(p) {
  const hay = `${p.productName || ''} ${p.skuCode || ''}`.toLowerCase()
  const hit = CATEGORY_HINTS.find((c) => c.kw.some((k) => hay.includes(k)))
  return hit ? hit.cat : 'Other'
}
/** Demo purchase-cost basis shown until an editor sets an explicit value. */
function seedCost(p) {
  return round2((Number(p.wholesalePrice) || 0) * 0.62)
}
function invCost(p) {
  return p.cost != null && p.cost !== '' ? Number(p.cost) : seedCost(p)
}

/** Live warehouse products merged with the local demo overlay. */
const inventory = computed(() => {
  const removed = new Set(invOverlay.value.removed)
  const base = products.value
    .filter((p) => !removed.has(p.id))
    .map((p) => {
      const patch = invOverlay.value.edits[p.id] || {}
      return { ...p, category: seedCategory(p), cost: seedCost(p), ...patch }
    })
  const added = invOverlay.value.added.map((p) => ({ ...p, _local: true }))
  return [...base, ...added]
})

function stockState(p) {
  const s = Number(p.availableStock) || 0
  if (s <= 0) return 'out'
  if (s <= lowStockThreshold.value) return 'low'
  return 'in'
}
/** 'in' -> 'In' so `inv.status` + cap maps to inv.statusIn/statusLow/statusOut. */
function stateCap(p) {
  const s = stockState(p)
  return s.charAt(0).toUpperCase() + s.slice(1)
}

const inventoryCategories = computed(() => {
  const set = new Set()
  for (const p of inventory.value) if (p.category) set.add(p.category)
  return Array.from(set).sort()
})

const invStatusCounts = computed(() => {
  const counts = { in: 0, low: 0, out: 0 }
  for (const p of inventory.value) counts[stockState(p)] += 1
  return counts
})

/** Inventory rows after the toolbar search + status + category filters. */
const inventoryList = computed(() => {
  const q = (invQuery.value || '').trim().toLowerCase()
  const g = searchQuery.value
  return inventory.value.filter((p) => {
    if (invFilter.value !== 'all' && stockState(p) !== invFilter.value) return false
    if (invCategory.value && p.category !== invCategory.value) return false
    const hay = `${p.productName || ''} ${p.skuCode || ''}`.toLowerCase()
    if (q && !hay.includes(q)) return false
    if (g && !hay.includes(g)) return false
    return true
  })
})

/* --------------------------------------------------------- product editor */
function emptyProductForm() {
  return { productName: '', skuCode: '', category: '', cost: '', wholesalePrice: '', availableStock: '' }
}
const productEditor = reactive({ open: false, id: null, error: false, form: emptyProductForm() })

function openProductEditor(p) {
  productEditor.error = false
  if (p) {
    productEditor.id = p.id
    productEditor.form = {
      productName: p.productName || '',
      skuCode: p.skuCode || '',
      category: p.category || '',
      cost: p.cost ?? '',
      wholesalePrice: p.wholesalePrice ?? '',
      availableStock: p.availableStock ?? ''
    }
  } else {
    productEditor.id = null
    productEditor.form = emptyProductForm()
  }
  productEditor.open = true
}

function closeProductEditor() {
  productEditor.open = false
  productEditor.error = false
}

function saveProduct() {
  const f = productEditor.form
  const name = String(f.productName || '').trim()
  const sku = String(f.skuCode || '').trim()
  const price = Number(f.wholesalePrice)
  const stock = Number(f.availableStock)
  if (!name || !sku || !Number.isFinite(price) || price < 0 || !Number.isFinite(stock) || stock < 0) {
    productEditor.error = true
    return
  }
  const record = {
    productName: name,
    skuCode: sku,
    category: String(f.category || '').trim() || 'Other',
    cost: f.cost === '' || f.cost === null ? seedCost({ wholesalePrice: price }) : round2(Number(f.cost)),
    wholesalePrice: round2(price),
    availableStock: Math.round(stock),
    minOrderQty: 1
  }
  if (productEditor.id != null) {
    if (String(productEditor.id).startsWith('L-')) {
      invOverlay.value.added = invOverlay.value.added.map((p) =>
        p.id === productEditor.id ? { ...p, ...record } : p
      )
    } else {
      invOverlay.value.edits = { ...invOverlay.value.edits, [productEditor.id]: record }
    }
  } else {
    invOverlay.value.added = [...invOverlay.value.added, { id: 'L-' + Date.now(), ...record }]
  }
  persistInv()
  toast.success(t('inv.saved', name))
  closeProductEditor()
}

function deleteProduct(p) {
  if (!window.confirm(t('inv.confirmDelete', p.productName))) return
  if (String(p.id).startsWith('L-')) {
    invOverlay.value.added = invOverlay.value.added.filter((x) => x.id !== p.id)
  } else {
    invOverlay.value.removed = Array.from(new Set([...invOverlay.value.removed, p.id]))
    const next = { ...invOverlay.value.edits }
    delete next[p.id]
    invOverlay.value.edits = next
  }
  persistInv()
  toast.info(t('inv.deleted', p.productName))
}

/* ------------------------------------------------------------- telemetry */
const telemetry = reactive({
  jwt: { text: t('dash.telemetry.checking'), tone: 'muted' },
  lb: { text: t('dash.telemetry.checking'), tone: 'muted' },
  sentinel: { text: t('dash.telemetry.checking'), tone: 'muted' },
  nacos: { text: t('dash.telemetry.checking'), tone: 'muted' }
})

async function loadTelemetry() {
  // Gateway JWT: a token-less call must come back 401.
  try {
    const res = await anon.get('/api/warehouse/lb/port')
    if (res.status === 401) {
      telemetry.jwt = { text: t('dash.telemetry.denied'), tone: 'ok' }
    } else {
      telemetry.jwt = { text: `HTTP ${res.status}`, tone: 'warn' }
    }
  } catch (e) {
    telemetry.jwt = { text: t('dash.telemetry.down'), tone: 'danger' }
  }

  // LoadBalancer port + Sentinel degradation probe.
  try {
    const data = await warehouseApi.lbPort()
    telemetry.lb = { text: `:${data.servedByPort ?? '—'}`, tone: 'ok' }
    // The LoadBalancer only resolves the warehouse through Nacos discovery,
    // so a successful port hand-off means the registry node is reachable.
    telemetry.nacos = { text: t('dash.telemetry.nacosUp'), tone: 'ok' }
  } catch (e) {
    telemetry.lb = { text: t('dash.telemetry.down'), tone: 'danger' }
    telemetry.nacos = { text: t('dash.telemetry.down'), tone: 'danger' }
  }
  try {
    const res = await probe.get('/api/procurement/degrade/test', { params: { fail: false } })
    const code = res.data?.code ?? res.status
    telemetry.sentinel =
      code === 200 ? { text: t('dash.telemetry.ok'), tone: 'ok' } : { text: `HTTP ${code}`, tone: 'warn' }
  } catch (e) {
    telemetry.sentinel = { text: t('dash.telemetry.degraded'), tone: 'danger' }
  }
}

/* ------------------------------------------------------- membership tiers */
const plans = [
  { key: 'silver', tier: 'SILVER', nameKey: 'plans.silver.name', perkKey: 'plans.silver.perk', benefitKey: 'plans.benefitSilver', discount: 0.95, offPct: 5, credit: 2000 },
  { key: 'gold', tier: 'GOLD', nameKey: 'plans.gold.name', perkKey: 'plans.gold.perk', benefitKey: 'plans.benefitGold', discount: 0.9, offPct: 10, credit: 8000 },
  { key: 'platinum', tier: 'UNLIMITED PRO', nameKey: 'plans.platinum.name', perkKey: 'plans.platinum.perk', benefitKey: 'plans.benefitPlatinum', discount: 0.82, offPct: 18, credit: 25000 }
]

const switchingTier = ref(false)

const activeTier = computed(() => (merchant.value?.tier || 'SILVER').toUpperCase())

const activeTierKey = computed(() => {
  if (activeTier.value === 'UNLIMITED PRO') return 'platinum'
  return activeTier.value === 'GOLD' ? 'gold' : 'silver'
})

const activeTierLabel = computed(() => {
  const plan = plans.find((p) => p.key === activeTierKey.value)
  return plan ? t(plan.nameKey) : activeTier.value
})

const tierDiscount = computed(() => {
  const plan = plans.find((p) => p.key === activeTierKey.value)
  return plan ? plan.discount : 0.95
})

const promoFactor = computed(() => {
  const r = Number(promoRate.value)
  return r && !Number.isNaN(r) ? r : 1
})

async function selectTier(plan) {
  const id = session.merchant?.id
  if (!id || plan.tier === activeTier.value) return
  switchingTier.value = true
  try {
    const data = await merchantApi.updateTier(id, plan.tier)
    merchant.value = data
    session.setMerchant(data)
    toast.success(t('plans.switched', t(plan.nameKey)))
  } catch (e) {
    /* handled globally */
  } finally {
    switchingTier.value = false
  }
}

/* --------------------------------------------------------------- helpers */
function round2(n) {
  return Math.round((Number(n) + Number.EPSILON) * 100) / 100
}

function money(value) {
  if (value === null || value === undefined || value === '') return '—'
  const n = Number(value)
  if (Number.isNaN(n)) return String(value)
  return '$' + n.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function compactMoney(v) {
  const n = Number(v) || 0
  if (n >= 1000) return '$' + (n / 1000).toFixed(n >= 10000 ? 0 : 1) + 'k'
  return '$' + Math.round(n)
}

function formatTime(value) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 16)
}

function newIdempotencyKey() {
  const c = window.crypto
  if (c && typeof c.randomUUID === 'function') return c.randomUUID()
  return 'rk-' + Date.now().toString(36) + '-' + Math.random().toString(36).slice(2, 10)
}

function startOfDay(d) {
  const x = new Date(d)
  x.setHours(0, 0, 0, 0)
  return x
}
function endOfDay(d) {
  const x = new Date(d)
  x.setHours(23, 59, 59, 999)
  return x
}
function addDays(d, n) {
  const x = new Date(d)
  x.setDate(x.getDate() + n)
  return x
}
function parseDate(value) {
  if (!value) return null
  const ts = Date.parse(String(value).replace(' ', 'T'))
  return Number.isNaN(ts) ? null : ts
}
function labelDay(d) {
  try {
    return new Intl.DateTimeFormat(locale.value, { month: 'short', day: 'numeric' }).format(d)
  } catch (e) {
    return `${d.getMonth() + 1}/${d.getDate()}`
  }
}
function labelMonth(d) {
  try {
    return new Intl.DateTimeFormat(locale.value, { month: 'short' }).format(d)
  } catch (e) {
    return String(d.getMonth() + 1)
  }
}

/* ------------------------------------------------------------ sales series */
function buildBuckets(rng) {
  const now = new Date()
  const buckets = []
  if (rng === '7d' || rng === '30d') {
    const days = rng === '7d' ? 7 : 30
    for (let i = days - 1; i >= 0; i--) {
      const d = addDays(now, -i)
      buckets.push({ from: startOfDay(d).getTime(), to: endOfDay(d).getTime(), label: labelDay(d) })
    }
  } else if (rng === '3m') {
    for (let i = 11; i >= 0; i--) {
      const start = startOfDay(addDays(now, -(i * 7 + 6)))
      const end = endOfDay(addDays(now, -i * 7))
      buckets.push({ from: start.getTime(), to: end.getTime(), label: labelDay(start) })
    }
  } else {
    for (let i = 11; i >= 0; i--) {
      const d = new Date(now.getFullYear(), now.getMonth() - i, 1)
      const end = new Date(d.getFullYear(), d.getMonth() + 1, 0, 23, 59, 59, 999)
      buckets.push({ from: d.getTime(), to: end.getTime(), label: labelMonth(d) })
    }
  }
  return buckets
}

const series = computed(() => {
  const buckets = buildBuckets(range.value)
  const data = buckets.map((b) => ({ label: b.label, revenue: 0, orders: 0 }))
  for (const o of orders.value) {
    const ts = parseDate(o.createdAt)
    if (ts === null) continue
    const idx = buckets.findIndex((b) => ts >= b.from && ts <= b.to)
    if (idx === -1) continue
    data[idx].orders += 1
    if (o.orderStatus !== 'CANCELLED') data[idx].revenue += Number(o.totalAmount) || 0
  }
  data.forEach((d) => {
    d.revenue = round2(d.revenue)
  })
  return data
})

const chart = computed(() => {
  const list = series.value
  const n = list.length
  const W = 720
  const H = 240
  const PAD_L = 64
  const PAD_R = 20
  const PAD_T = 18
  const PAD_B = 34
  const plotW = W - PAD_L - PAD_R
  const plotH = H - PAD_T - PAD_B
  const base = PAD_T + plotH
  const maxRev = Math.max(1, ...list.map((p) => p.revenue))
  const maxOrd = Math.max(1, ...list.map((p) => p.orders))
  const xAt = (i) => (n <= 1 ? PAD_L + plotW / 2 : PAD_L + (i / (n - 1)) * plotW)
  const yRev = (v) => base - (v / maxRev) * plotH
  const yOrd = (v) => base - (v / maxOrd) * plotH
  const pts = list.map((p, i) => ({ ...p, x: xAt(i), yRev: yRev(p.revenue), yOrd: yOrd(p.orders) }))
  const line = (key) => pts.map((p, i) => `${i === 0 ? 'M' : 'L'}${p.x.toFixed(1)},${p[key].toFixed(1)}`).join(' ')
  const revLine = line('yRev')
  const ordLine = line('yOrd')
  const area = n ? `${revLine} L${pts[n - 1].x.toFixed(1)},${base} L${pts[0].x.toFixed(1)},${base} Z` : ''
  const ticks = [0, 0.25, 0.5, 0.75, 1].map((f) => ({ y: base - f * plotH, label: compactMoney(maxRev * f) }))
  const step = Math.max(1, Math.ceil(n / 6))
  const xLabels = pts
    .filter((_, i) => i % step === 0 || i === n - 1)
    .map((p) => ({ x: p.x, label: p.label }))
  const hasData = list.some((p) => p.revenue > 0 || p.orders > 0)
  return { W, H, PAD_L, PAD_R, PAD_T, PAD_B, base, maxRev, maxOrd, pts, revLine, ordLine, area, ticks, xLabels, hasData }
})

/* --------------------------------------------------------- KPI percentage */
function windowTotals(rng) {
  const span = rng === '7d' ? 7 : rng === '30d' ? 30 : rng === '3m' ? 90 : 365
  const dayMs = 86400000
  const now = Date.now()
  const curStart = now - span * dayMs
  const prevStart = now - 2 * span * dayMs
  let curOrd = 0
  let prevOrd = 0
  let curRev = 0
  let prevRev = 0
  for (const o of orders.value) {
    const ts = parseDate(o.createdAt)
    if (ts === null) continue
    const amt = o.orderStatus === 'CANCELLED' ? 0 : Number(o.totalAmount) || 0
    if (ts >= curStart) {
      curOrd++
      curRev += amt
    } else if (ts >= prevStart) {
      prevOrd++
      prevRev += amt
    }
  }
  return { curOrd, prevOrd, curRev: round2(curRev), prevRev: round2(prevRev) }
}

function deltaPct(cur, prev) {
  if (prev === 0) return cur === 0 ? null : 100
  return ((cur - prev) / prev) * 100
}

function fmtDelta(v) {
  if (v === null || v === undefined) return null
  const up = v >= 0
  return { text: (up ? '▲ ' : '▼ ') + Math.abs(v).toFixed(1) + '%', up }
}

const kpiDeltas = computed(() => {
  const w = windowTotals(range.value)
  return { orders: deltaPct(w.curOrd, w.prevOrd), revenue: deltaPct(w.curRev, w.prevRev) }
})
const deltaOrders = computed(() => fmtDelta(kpiDeltas.value.orders))
const deltaRevenue = computed(() => fmtDelta(kpiDeltas.value.revenue))

const promoOff = computed(() => {
  const rate = Number(promoRate.value)
  if (!rate || Number.isNaN(rate)) return '—'
  return t('dash.promoOff', ((1 - rate) * 100).toFixed(1))
})

/* ---------------------------------------------------------- order helpers */
function statusKey(status) {
  switch (status) {
    case 'DISPATCHED':
      return 'completed'
    case 'APPROVED':
      return 'processing'
    case 'CANCELLED':
      return 'cancelled'
    default:
      return 'pending'
  }
}
function statusTone(status) {
  switch (status) {
    case 'DISPATCHED':
      return 'ok'
    case 'APPROVED':
      return 'info'
    case 'CANCELLED':
      return 'danger'
    default:
      return 'muted'
  }
}
function rowClass(o) {
  if (o.orderStatus === 'CANCELLED') return 'row--critical'
  return ''
}

/* --------------------------------------------------------- quick restock */
const estimatedUnitPrice = computed(() => {
  const p = activeProduct.value
  if (!p) return 0
  const rate = Number(p.promoRate ?? promoFactor.value) || 1
  return round2(Number(p.wholesalePrice) * tierDiscount.value * rate)
})

function openRestock(product) {
  activeProduct.value = product
  quantity.value = product.minOrderQty || 1
  restockResult.value = null
  restockMessage.value = null
  restockKey.value = newIdempotencyKey()
}

function closeRestock() {
  activeProduct.value = null
  restockResult.value = null
  restockMessage.value = null
}

/** A changed payload is a new logical request, so it gets a fresh key. */
watch(quantity, () => {
  if (activeProduct.value) restockKey.value = newIdempotencyKey()
})

async function submitRestock() {
  const p = activeProduct.value
  const merchantId = session.merchant?.id
  if (!p || !merchantId) return
  if (!quantity.value || quantity.value <= 0) {
    toast.warn(t('dash.qtyInvalid'))
    return
  }
  submitting.value = true
  restockMessage.value = null
  try {
    const result = await procurementApi.restock(
      { merchantId, productId: p.id, quantity: quantity.value },
      restockKey.value
    )
    restockResult.value = result
    if (result.duplicate) {
      toast.info(t('dash.duplicateToast', result.orderNo))
    } else {
      toast.success(t('dash.orderCreatedToast', result.orderNo))
    }
    await Promise.all([loadMerchant(), loadProducts(), loadOrders()])
    await attemptPayment(restockMethod.value, result.totalAmount, result.orderNo, (m) => {
      restockMessage.value = m
    })
  } catch (e) {
    /* handled globally (400 validation / 429 throttle / 503 degrade) */
  } finally {
    submitting.value = false
  }
}

/* ---------------------------------------------------------- batch restock */
function addToBatch(p) {
  if (batch.value.some((b) => b.id === p.id)) {
    toast.info(t('dash.batch.added', p.productName))
    return
  }
  batch.value.push({
    id: p.id,
    skuCode: p.skuCode,
    productName: p.productName,
    quantity: p.minOrderQty || 1,
    wholesalePrice: Number(p.wholesalePrice) || 0,
    promoRate: Number(p.promoRate ?? promoFactor.value) || 1
  })
  toast.success(t('dash.batch.added', p.productName))
}

function removeFromBatch(id) {
  batch.value = batch.value.filter((b) => b.id !== id)
}

function clearBatch() {
  batch.value = []
}

function bumpQty(item, delta) {
  const next = (Number(item.quantity) || 1) + delta
  item.quantity = Math.max(1, next)
}

function batchLine(item) {
  return round2(item.wholesalePrice * (Number(item.quantity) || 0) * tierDiscount.value * item.promoRate)
}

const batchSubtotal = computed(() =>
  round2(batch.value.reduce((sum, i) => sum + i.wholesalePrice * (Number(i.quantity) || 0), 0))
)
const batchTierTotal = computed(() => round2(batchSubtotal.value * tierDiscount.value))
const batchTotal = computed(() => round2(batch.value.reduce((sum, i) => sum + batchLine(i), 0)))

async function submitBatch() {
  const merchantId = session.merchant?.id
  if (!merchantId || !batch.value.length) return
  batchSubmitting.value = true
  batchMessage.value = null
  const amount = batchTotal.value
  let lastOrderNo = null
  let created = 0
  let failed = 0
  for (const item of batch.value) {
    try {
      const result = await procurementApi.restock(
        { merchantId, productId: item.id, quantity: Number(item.quantity) || 1 },
        newIdempotencyKey()
      )
      lastOrderNo = result?.orderNo || lastOrderNo
      created++
    } catch (e) {
      failed++
    }
  }
  batchSubmitting.value = false
  toast.success(t('dash.batch.created', created, failed))
  batch.value = []
  await Promise.all([loadMerchant(), loadProducts(), loadOrders()])
  if (created > 0) {
    await attemptPayment(batchMethod.value, amount, lastOrderNo, (m) => {
      batchMessage.value = m
    })
  }
}

/* ------------------------------------------------------------- payments */
/** Resolve a payment method id to its localized label. */
function paymentMethodName(id) {
  const m = PAYMENT_METHODS.find((x) => x.id === id)
  return m ? t(m.labelKey) : id
}

/**
 * Submit a real payment intent for the chosen method and report the true
 * outcome. A method with missing credentials raises a clear "credentials
 * required" notice listing the env vars; a configured provider's real response
 * or error is surfaced verbatim. Success is never fabricated.
 */
async function attemptPayment(methodId, amount, reference, setMessage) {
  if (!methodId) {
    setMessage({ tone: 'muted', text: t('payment.none') })
    return null
  }
  try {
    const res = await createPaymentIntent({
      methodId,
      amount,
      currency: 'USD',
      reference,
      merchantId: session.merchant?.id
    })
    const ref = (res && (res.providerRef || res.id || res.orderId || res.intentId)) || reference || '—'
    const text = t('payment.intentCreated', paymentMethodName(methodId), ref)
    setMessage({ tone: 'ok', text })
    toast.success(text)
    return res
  } catch (e) {
    if (e instanceof PaymentError && e.code === 'CREDENTIALS_REQUIRED') {
      const text = t('payment.credentialsRequiredMsg', paymentMethodName(methodId), e.missing.join(', '))
      setMessage({ tone: 'warn', text })
      toast.warn(text)
    } else {
      const text = t('payment.failed', paymentMethodName(methodId), e.message)
      setMessage({ tone: 'danger', text })
      toast.error(text)
    }
    return null
  }
}

/** Called after a top-up intent is confirmed PAID: record it and refresh the live balance. */
async function onTopupCompleted(res) {
  recordTransaction({
    intentNo: res?.intentNo || res?.providerRef || 'TOPUP-' + Date.now(),
    provider: billingMethod.value || res?.provider,
    amount: topupAmount.value,
    currency: 'USD',
    fee: 0,
    total: topupAmount.value,
    status: 'PAID',
    reference: res?.providerRef || '',
    demo: false,
    createdAt: new Date().toISOString()
  })
  await Promise.all([loadMerchant(), loadOrders()])
}

/** Sandbox/demo confirmation: record it as a clearly-labelled demo row (balance untouched). */
function onDemoCompleted(tx) {
  recordTransaction({ ...tx, demo: true })
}

/** Download the receipt for a ledger row. */
function onDownloadReceipt(row) {
  downloadReceipt(row)
}

/* ----------------------------------------------------------- quick access */
function addOrder() {
  if (products.value.length) {
    openRestock(products.value[0])
  } else {
    toast.warn(t('dash.catalog.empty'))
  }
}

/** Export the real orders as a CSV download. */
function downloadReport() {
  if (!orders.value.length) {
    toast.warn(t('quick.reportEmpty'))
    return
  }
  const header = ['orderNo', 'store', 'sku', 'product', 'quantity', 'totalAmount', 'orderStatus', 'createdAt']
  const rows = orders.value.map((o) => [
    o.orderNo,
    o.merchant?.storeName || o.merchant?.username || '',
    o.product?.skuCode || '',
    o.product?.productName || '',
    o.quantity,
    o.totalAmount,
    o.orderStatus,
    o.createdAt
  ])
  const csv = [header, ...rows]
    .map((r) => r.map((cell) => `"${String(cell ?? '').replace(/"/g, '""')}"`).join(','))
    .join('\n')
  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = 'qingdao-harbor-mart-orders.csv'
  a.click()
  URL.revokeObjectURL(url)
  toast.success(t('quick.reportReady', orders.value.length))
}

/** Export best-sellers + per-product inventory performance as a CSV download. */
function downloadAnalytics() {
  if (!products.value.length) {
    toast.warn(t('quick.reportEmpty'))
    return
  }
  const soldMap = new Map(soldBySku.value.map((r) => [r.key, r.units]))
  const rows = [[t('rep.product'), t('rep.sku'), t('rep.stock'), t('rep.sold'), t('rep.sellThrough')]]
  for (const p of products.value) {
    const sold = soldMap.get(String(p.skuCode || p.productName || p.id)) || 0
    const stock = Number(p.availableStock) || 0
    const total = sold + stock
    const pct = total > 0 ? Math.round((sold / total) * 100) : 0
    rows.push([p.productName || '', p.skuCode || '', stock, sold, pct + '%'])
  }
  const csv = rows
    .map((r) => r.map((cell) => `"${String(cell ?? '').replace(/"/g, '""')}"`).join(','))
    .join('\n')
  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = 'qingdao-harbor-mart-analytics.csv'
  a.click()
  URL.revokeObjectURL(url)
  toast.success(t('reports.exported', rows.length - 1))
}

/* --------------------------------------------------------------- loaders */
async function loadMerchant() {
  const id = session.merchant?.id
  if (!id) return
  try {
    const data = await merchantApi.getById(id)
    merchant.value = data
    session.setMerchant(data)
  } catch (e) {
    /* handled globally */
  }
}

async function loadWarehouse() {
  try {
    const data = await warehouseApi.lbPort()
    warehousePort.value = data.servedByPort
    promoRate.value = data.promoRate
  } catch (e) {
    /* handled globally */
  }
}

async function loadProducts() {
  try {
    products.value = (await warehouseApi.listProducts()) || []
  } catch (e) {
    /* handled globally */
  }
}

async function loadOrders() {
  try {
    orders.value = (await procurementApi.listOrders()) || []
  } catch (e) {
    /* handled globally */
  }
}

async function loadAll() {
  loading.value = true
  await Promise.all([loadMerchant(), loadWarehouse(), loadProducts(), loadOrders()])
  loading.value = false
  loadTelemetry()
}

/** Load once per signed-in merchant; a page change never re-fetches. */
let loadedForMerchant = null
async function ensureLoaded() {
  const id = session.merchant?.id ?? null
  if (loadedForMerchant === id) return
  loadedForMerchant = id
  await loadAll()
}

/* --------------------------------------------------------- global side-effects */
/** Feed the top header bell from the live low-stock alerts. */
watch(
  alerts,
  (list) => {
    setNotifications(
      list.map((p) => ({
        tone: isCritical(p) ? 'danger' : 'warn',
        section: 'inventory',
        text: `${p.productName} — ${t('alerts.remaining', p.availableStock)}`
      }))
    )
  },
  { immediate: true }
)

/** Keep the header match counter in sync with the live catalog/order search. */
watch(
  [filteredProducts, matchedOrders, searchActive],
  () => {
    setSearchMatches(searchActive.value ? filteredProducts.value.length + matchedOrders.value.length : 0)
  },
  { immediate: true }
)

/** The AI Restock Copilot executed a restock / cancel — reload everything. */
watch(() => agentRefresh.tick, () => loadAll())

const catalog = {
  // state
  merchant,
  products,
  orders,
  warehousePort,
  promoRate,
  loading,
  RANGES,
  range,
  lowStockThreshold,
  criticalThreshold,
  imgFailed,
  activeProduct,
  quantity,
  submitting,
  restockResult,
  batch,
  batchSubmitting,
  restockMethod,
  restockMessage,
  batchMethod,
  batchMessage,
  billingMethod,
  topupAmount,
  TOPUP_AMOUNTS,
  storeProfileOpen,
  switchingTier,
  invQuery,
  invFilter,
  invCategory,
  INV_FILTERS,
  productEditor,
  telemetry,
  plans,
  paymentLedger,
  // derived
  storeName,
  merchantActive,
  alerts,
  inStockCount,
  totalRevenue,
  pendingRestock,
  sortedOrders,
  recentOrders,
  totalCustomers,
  soldBySku,
  topSelling,
  bestSellers,
  maxBestUnits,
  inventoryPerf,
  restockSeries,
  maxRestockQty,
  recentActivity,
  searchQuery,
  searchActive,
  filteredProducts,
  matchedOrders,
  visibleOrders,
  suppliers,
  customers,
  inventory,
  inventoryCategories,
  invStatusCounts,
  inventoryList,
  activeTier,
  activeTierKey,
  activeTierLabel,
  tierDiscount,
  promoFactor,
  promoOff,
  series,
  chart,
  deltaOrders,
  deltaRevenue,
  estimatedUnitPrice,
  batchSubtotal,
  batchTierTotal,
  batchTotal,
  // functions
  productImage,
  markImgFailed,
  isLow,
  isCritical,
  stockPercent,
  barPct,
  productMatches,
  orderMatches,
  buyerInitials,
  lastOrderLabel,
  stockState,
  stateCap,
  invCost,
  openProductEditor,
  closeProductEditor,
  saveProduct,
  deleteProduct,
  openStoreProfile,
  loadTelemetry,
  selectTier,
  statusKey,
  statusTone,
  rowClass,
  openRestock,
  closeRestock,
  submitRestock,
  addToBatch,
  removeFromBatch,
  clearBatch,
  bumpQty,
  batchLine,
  submitBatch,
  paymentMethodName,
  attemptPayment,
  onTopupCompleted,
  onDemoCompleted,
  onDownloadReceipt,
  addOrder,
  downloadReport,
  downloadAnalytics,
  loadAll,
  ensureLoaded,
  round2,
  money,
  compactMoney,
  formatTime
}

export default catalog
