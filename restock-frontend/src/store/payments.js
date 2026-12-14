/**
 * Payment methods + live provider intent wiring.
 *
 * Five methods are offered: Alipay, WeChat Pay, Visa Card, PayPal and UnionPay.
 * Every method is settled through the real backend (`/api/payment/**`); provider
 * credentials live server-side and are never shipped to the browser. Nothing is
 * ever "simulated": when a provider is not configured the backend returns a
 * `402` that we surface as a `CREDENTIALS_REQUIRED` error listing the exact
 * missing configuration keys, and a payment is only reported as successful when
 * the provider actually confirms it (`status === 'PAID'`).
 */
import { reactive } from 'vue'
import { paymentApi } from '../api'

/**
 * The selectable payment methods. `kind` selects the checkout UI:
 *  - `qrcode`   render a scannable QR from the provider `codeUrl`
 *  - `card`     collect card details inline
 *  - `redirect` hand off to the provider's hosted page
 */
export const PAYMENT_METHODS = [
  { id: 'alipay', labelKey: 'payment.method.alipay', kind: 'qrcode' },
  { id: 'wechat', labelKey: 'payment.method.wechat', kind: 'qrcode' },
  { id: 'visa', labelKey: 'payment.method.visa', kind: 'card' },
  { id: 'paypal', labelKey: 'payment.method.paypal', kind: 'redirect' },
  { id: 'unionpay', labelKey: 'payment.method.unionpay', kind: 'redirect' }
]

/**
 * Merchant QR images served from `restock-frontend/public/qr/`.
 * Drop a real `alipay-qr.png` / `wechat-qr.png` there to replace the fallback
 * graphic — the checkout shows the image with `object-fit: contain` in the frame.
 */
export const STATIC_QR = {
  alipay: '/qr/alipay-qr.png',
  wechat: '/qr/wechat-qr.png'
}

/** Path to a merchant QR image for a QR method, or null when none is defined. */
export function staticQrPath(id) {
  return STATIC_QR[id] || null
}

/**
 * Service fee applied to a top-up. Kept at 0 so nothing hidden is charged to the
 * merchant; surfaced explicitly in the checkout summary.
 */
export const SERVICE_FEE_RATE = 0

/** Fee amount (2dp) for a given top-up amount. */
export function serviceFee(amount) {
  return Math.round(Number(amount || 0) * SERVICE_FEE_RATE * 100) / 100
}

/** Total payable (amount + fee), 2dp. */
export function totalPayable(amount) {
  return Math.round((Number(amount || 0) + serviceFee(amount)) * 100) / 100
}

/** Structured error carrying the failure `code` and any provider detail. */
export class PaymentError extends Error {
  constructor(code, message, extra = {}) {
    super(message)
    this.name = 'PaymentError'
    this.code = code
    Object.assign(this, extra)
  }
}

/** Look up a payment method by id (or null). */
export function getPaymentMethod(id) {
  return PAYMENT_METHODS.find((m) => m.id === id) || null
}

/**
 * Live provider configuration, loaded from the backend so the browser reflects
 * exactly what the server can settle through (secrets never leave the server).
 */
export const providerState = reactive({
  loaded: false,
  loading: false,
  error: null,
  /** provider id -> { id, displayName, kind, configured, missing[] } */
  items: {}
})

/** Load (or refresh) provider configuration status from the backend. */
export async function loadProviderStatus(force = false) {
  if (providerState.loading || (providerState.loaded && !force)) return providerState.items
  providerState.loading = true
  providerState.error = null
  try {
    const list = await paymentApi.providers()
    const items = {}
    ;(list || []).forEach((p) => {
      items[p.id] = {
        id: p.id,
        displayName: p.displayName,
        kind: p.kind,
        configured: !!p.configured,
        missing: p.missing || []
      }
    })
    providerState.items = items
    providerState.loaded = true
  } catch (e) {
    providerState.error = e?.message || 'Unable to load provider configuration'
  } finally {
    providerState.loading = false
  }
  return providerState.items
}

/** Whether a method is fully configured, plus the missing keys when it is not. */
export function paymentMethodStatus(id) {
  return providerState.items[id] || { configured: false, missing: [] }
}

function toPaymentError(e, methodId) {
  const status = e?.response?.status
  const message = e?.response?.data?.msg || e?.message || 'Payment failed'
  if (status === 402) return new PaymentError('CREDENTIALS_REQUIRED', message, { methodId })
  if (status === 502) return new PaymentError('PROVIDER_ERROR', message, { methodId })
  if (status === 400 || status === 404) return new PaymentError('VALIDATION', message, { methodId })
  if (!e?.response) return new PaymentError('NETWORK', `Could not reach the payment service: ${message}`, { methodId })
  return new PaymentError('PROVIDER_ERROR', message, { methodId, status })
}

/**
 * Open a real payment intent for the chosen method.
 *
 * Resolves with the provider/gateway response (intent status `PENDING` /
 * `PAID` / `FAILED`). Rejects with a {@link PaymentError} when the method is
 * unknown, the provider is unconfigured (`CREDENTIALS_REQUIRED`), the request is
 * invalid (`VALIDATION`), the provider rejects it (`PROVIDER_ERROR`) or the
 * service is unreachable (`NETWORK`). It never resolves with a fabricated
 * "paid" status.
 */
export async function createPaymentIntent({ methodId, amount, currency = 'USD', reference, merchantId, card }) {
  const method = getPaymentMethod(methodId)
  if (!method) {
    throw new PaymentError('METHOD_UNKNOWN', `Unknown payment method: ${methodId}`, { methodId })
  }
  try {
    return await paymentApi.createIntent({
      merchantId,
      provider: methodId,
      amount,
      currency,
      reference: reference || null,
      card: card || null
    })
  } catch (e) {
    throw toPaymentError(e, methodId)
  }
}

/** Fetch the current status of an intent (poll QR / redirect settlement). */
export async function getPaymentIntent(intentNo) {
  return paymentApi.getIntent(intentNo)
}

/** Confirm an intent from a provider callback (signature verified server-side). */
export async function confirmPaymentIntent(intentNo, rawBody, signature) {
  return paymentApi.confirm(intentNo, rawBody, signature)
}

/* =========================================================
   Local top-up transaction ledger (browser-only)
   =========================================================
   The backend does not expose a payment-history endpoint, so settled top-ups
   are recorded here, in this browser, for the transaction history + receipts.
   Rows captured in sandbox/demo mode are flagged `demo: true` so they are never
   confused with a live, verified charge. */
export const LEDGER_KEY = 'restock.paymentLedger'

/** Newest-first list of recorded top-up transactions. */
export const paymentLedger = reactive({ items: [] })

function persistLedger() {
  try {
    localStorage.setItem(LEDGER_KEY, JSON.stringify(paymentLedger.items))
  } catch (e) {
    /* storage unavailable (private mode) — keep the in-memory copy */
  }
}

function loadLedger() {
  try {
    const raw = localStorage.getItem(LEDGER_KEY)
    const list = raw ? JSON.parse(raw) : []
    if (Array.isArray(list)) paymentLedger.items = list
  } catch (e) {
    paymentLedger.items = []
  }
}

/** Record a settled top-up (deduped by transaction id). Returns the stored row. */
export function recordTransaction(tx) {
  const row = {
    intentNo: tx.intentNo,
    provider: tx.provider,
    amount: Number(tx.amount) || 0,
    currency: tx.currency || 'USD',
    fee: Number(tx.fee) || 0,
    total: Number(tx.total) || Number(tx.amount) || 0,
    status: tx.status || 'PAID',
    reference: tx.reference || '',
    demo: !!tx.demo,
    createdAt: tx.createdAt || new Date().toISOString()
  }
  const idx = paymentLedger.items.findIndex((t) => t.intentNo && t.intentNo === row.intentNo)
  if (idx !== -1) paymentLedger.items.splice(idx, 1, { ...paymentLedger.items[idx], ...row })
  else paymentLedger.items.unshift(row)
  paymentLedger.items = paymentLedger.items.slice(0, 50)
  persistLedger()
  return row
}

/** Clear the local transaction history. */
export function clearLedger() {
  paymentLedger.items = []
  persistLedger()
}

loadLedger()

/* =========================================================
   Receipts
   ========================================================= */

function rcpMoney(v) {
  const n = Number(v) || 0
  return '$' + n.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function rcpTime(v) {
  if (!v) return '—'
  return String(v).replace('T', ' ').slice(0, 19)
}

/** Build a self-contained, printable HTML receipt for a transaction. */
export function receiptHtml(tx) {
  const rows = [
    ['Transaction ID', tx.intentNo || '—'],
    ['Date', rcpTime(tx.createdAt)],
    ['Payment method', tx.provider || '—'],
    ['Reference', tx.reference || '—'],
    ['Amount', rcpMoney(tx.amount)],
    ['Service fee', rcpMoney(tx.fee)],
    ['Total paid', rcpMoney(tx.total)]
  ]
    .map(
      ([k, v]) =>
        `<tr><td style="padding:8px 0;color:#75442D">${k}</td><td style="padding:8px 0;text-align:right;font-weight:700;color:#321B16">${v}</td></tr>`
    )
    .join('')
  const badge = tx.demo
    ? '<span style="display:inline-block;padding:3px 10px;border-radius:999px;background:#FDF1E0;color:#8A5A12;font-size:12px;font-weight:800">SANDBOX / DEMO</span>'
    : '<span style="display:inline-block;padding:3px 10px;border-radius:999px;background:#EEF2EA;color:#40542F;font-size:12px;font-weight:800">PAID</span>'
  return `<!doctype html><html lang="en"><head><meta charset="utf-8"/><title>Receipt ${tx.intentNo || ''}</title></head>
<body style="margin:0;background:#F7EDE0;font-family:Inter,Arial,sans-serif;color:#321B16">
<div style="max-width:520px;margin:32px auto;background:#fff;border:1px solid #EADFCF;border-radius:18px;overflow:hidden">
  <div style="background:linear-gradient(135deg,#44261F,#321B16);color:#F7EDE0;padding:22px 26px">
    <div style="font-size:12px;letter-spacing:2px;text-transform:uppercase;font-weight:800;color:#D9A15C">Qingdao Harbor Mart</div>
    <div style="font-size:22px;font-weight:800;margin-top:6px">Payment Receipt</div>
  </div>
  <div style="padding:22px 26px">
    <div style="margin-bottom:14px">${badge}</div>
    <table style="width:100%;border-collapse:collapse;font-size:14px">${rows}</table>
  </div>
  <div style="padding:14px 26px 22px;color:#78716C;font-size:12px;line-height:1.6;border-top:1px solid #EADFCF">
    Generated by the Restock Cloud console.${tx.demo ? ' This is a sandbox/demo record — no live payment was processed and the merchant balance was not changed.' : ''}
  </div>
</div>
</body></html>`
}

/** Download the HTML receipt for a transaction. */
export function downloadReceipt(tx) {
  try {
    const blob = new Blob([receiptHtml(tx)], { type: 'text/html;charset=utf-8' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `qingdao-harbor-mart-receipt-${tx.intentNo || Date.now()}.html`
    document.body.appendChild(a)
    a.click()
    a.remove()
    setTimeout(() => URL.revokeObjectURL(url), 2000)
    return true
  } catch (e) {
    return false
  }
}
